package cn.oyzh.easyshell.postgresql.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.postgresql.object.PostgresqlProcedure;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRoutineParam;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * PostgreSQL修改存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class PostgresqlProcedureAlertSqlGenerator extends DBSqlGenerator {
    public PostgresqlProcedureAlertSqlGenerator( ) {
        super(DBDialect.POSTGRESQL);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改存储过程参数
     */
    private void _generate(DBProcedureAlertParam<?> param) {
        PostgresqlProcedure procedure = (PostgresqlProcedure) param.getProcedure();
        String schema = StringUtil.isNotBlank(procedure.getSchema()) ? procedure.getSchema() : param.getSchema();
        String fullName = DBUtil.wrap(schema, procedure.getName(), this.getDialect());
        String definition = procedure.getDefinition();

        // PostgreSQL删除后重建，必须带参数签名，否则同名重载会报 not unique 或误删其他重载
        this.sqlList.add(this.dropProcedureSql(schema, procedure));

        // 存储过程体已是完整的CREATE语句，原样返回
        if (StringUtil.isNotBlank(definition) && StringUtil.startWithIgnoreCase(definition.trim(), "CREATE ")) {
            this.sqlList.add(definition.trim());
            return;
        }

        StringBuilder builder = new StringBuilder();
        builder.append("CREATE PROCEDURE ").append(fullName);
        // 参数
        builder.append(" (");
        List<PostgresqlRoutineParam> params = procedure.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (PostgresqlRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                builder.append("\n")
                        .append(this.parameterDefinition(routineParam))
                        .append(",");
            }
        }
        StringUtil.deleteLast(builder, ",");
        builder.append("\n) ");
        // 语言
        builder.append("\nLANGUAGE plpgsql");
        // 安全类型
        if (StringUtil.isNotBlank(procedure.getSecurityType())) {
            String securityType = procedure.getSecurityType().trim().toUpperCase(Locale.ROOT);
            if (securityType.contains("DEFINER")) {
                builder.append("\nSECURITY DEFINER");
            } else if (securityType.contains("INVOKER") || securityType.contains("CURRENT_USER")) {
                builder.append("\nSECURITY INVOKER");
            }
        }
        // 存储过程体，PostgreSQL存储过程没有RETURNS
        builder.append("\nAS $$\n")
                .append(definition == null ? "" : definition.trim())
                .append("\n$$;");
        this.sqlList.add(builder.toString());
    }

    /**
     * 生成删除旧过程签名的SQL。优先使用目录回读的原始签名，
     * 保证同名重载下只删除目标过程。
     *
     * @param schema    模式
     * @param procedure 过程
     * @return SQL
     */
    private String dropProcedureSql(String schema, PostgresqlProcedure procedure) {
        String originalSignature = procedure.getOriginalSignature();
        String fullName = DBUtil.wrap(schema, procedure.getName(), this.getDialect());
        if (StringUtil.isNotBlank(originalSignature)) {
            return "DROP PROCEDURE IF EXISTS " + fullName + "(" + originalSignature + ");";
        }
        List<String> args = new ArrayList<>();
        List<PostgresqlRoutineParam> params = procedure.getParams();
        if (params != null) {
            for (PostgresqlRoutineParam param : params) {
                if (param.isDeleted() || param.isCreated()) {
                    continue;
                }
                String mode = param.getMode();
                String upper = StringUtil.isBlank(mode) ? "IN" : mode.trim().toUpperCase(Locale.ROOT);
                // OUT 参数不参与 PostgreSQL 过程身份
                if (upper.contains("OUT") && !upper.contains("IN")) {
                    continue;
                }
                String type = param.getType();
                if (StringUtil.isBlank(type)) {
                    continue;
                }
                int index = type.indexOf('(');
                if (index > 0) {
                    type = type.substring(0, index).trim();
                }
                args.add(upper.contains("VARIADIC") ? "VARIADIC " + type : type);
            }
        }
        return "DROP PROCEDURE IF EXISTS " + fullName + "(" + String.join(", ", args) + ");";
    }

    /**
     * 获取参数定义，PostgreSQL要求参数模式位于参数名之前
     *
     * @param param 参数
     * @return 参数定义
     */
    private String parameterDefinition(PostgresqlRoutineParam param) {
        StringBuilder builder = new StringBuilder();
        String mode = param.getMode();
        if (StringUtil.isNotBlank(mode)) {
            String upper = mode.trim().toUpperCase(Locale.ROOT);
            if (upper.contains("IN") && upper.contains("OUT")) {
                builder.append("INOUT ");
            } else if (upper.contains("OUT")) {
                builder.append("OUT ");
            } else if (upper.contains("IN")) {
                builder.append("IN ");
            }
        }
        if (StringUtil.isNotBlank(param.getName())) {
            builder.append(DBUtil.wrap(param.getName(), this.getDialect())).append(" ");
        }
        builder.append(this.typeDefinition(param));
        return builder.toString().trim();
    }

    /**
     * 获取类型定义（类型、长度、小数位、值）
     *
     * @param param 参数
     * @return 类型定义
     */
    private String typeDefinition(PostgresqlRoutineParam param) {
        String type = param.getType();
        if (StringUtil.isBlank(type)) {
            return "";
        }
        StringBuilder builder = new StringBuilder(type);
        if (DBColumnFieldManager.supportSize(this.getDialect(), type) && param.getSize() != null) {
            builder.append("(").append(param.getSize());
            if (DBColumnFieldManager.supportDigits(this.getDialect(), type) && param.getDigits() != null) {
                builder.append(",").append(param.getDigits());
            }
            builder.append(")");
        } else if (DBColumnFieldManager.supportValue(this.getDialect(), type) && param.getValue() != null) {
            builder.append("(").append(param.getValue()).append(")");
        }
        return builder.toString();
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改存储过程参数
     * @return SQL列表
     */
    public List<String> generate(DBProcedureAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改存储过程参数
     * @return SQL语句
     */
    public String generateSingle(DBProcedureAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改存储过程参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBProcedureAlertParam<?> param) {
        return new PostgresqlProcedureAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改存储过程参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBProcedureAlertParam<?> param) {
        return new PostgresqlProcedureAlertSqlGenerator().generateSingle(param);
    }
}
