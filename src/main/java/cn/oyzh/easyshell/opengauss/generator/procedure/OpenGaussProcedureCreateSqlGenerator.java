package cn.oyzh.easyshell.opengauss.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.opengauss.object.OpenGaussProcedure;
import cn.oyzh.easyshell.opengauss.object.OpenGaussRoutineParam;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;
import java.util.Locale;

/**
 * OpenGauss创建存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussProcedureCreateSqlGenerator extends DBProcedureCreateSqlGenerator {
    public OpenGaussProcedureCreateSqlGenerator( ) {
        super(DBDialect.OPENGAUSS);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建存储过程参数
     */
    @Override
    protected void generateInner(DBProcedureCreateParam<?> param) {
        OpenGaussProcedure procedure = (OpenGaussProcedure) param.getProcedure();
        String definition = procedure.getDefinition();
        // 存储过程体已是完整的CREATE语句，原样返回
        if (StringUtil.isNotBlank(definition) && StringUtil.startWithIgnoreCase(definition.trim(), "CREATE ")) {
            this.sqlBuilder.append(definition.trim());
            return;
        }
        String schema = StringUtil.isNotBlank(procedure.getSchema()) ? procedure.getSchema() : param.getSchema();
        this.sqlBuilder.append("CREATE PROCEDURE ");
        this.sqlBuilder.append(DBUtil.wrap(schema, procedure.getName(), this.getDialect()));
        // 参数
        this.sqlBuilder.append(" (");
        List<OpenGaussRoutineParam> params = procedure.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (OpenGaussRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                this.sqlBuilder.append("\n")
                        .append(this.parameterDefinition(routineParam))
                        .append(",");
            }
        }
        StringUtil.deleteLast(this.sqlBuilder, ",");
        this.sqlBuilder.append("\n) ");
        // 安全类型
        if (StringUtil.isNotBlank(procedure.getSecurityType())) {
            String securityType = procedure.getSecurityType().trim().toUpperCase(Locale.ROOT);
            if (securityType.contains("DEFINER")) {
                this.sqlBuilder.append("\nSECURITY DEFINER");
            } else if (securityType.contains("INVOKER") || securityType.contains("CURRENT_USER")) {
                this.sqlBuilder.append("\nSECURITY INVOKER");
            }
        }
        // OpenGauss 5.x 存储过程使用原生PL/SQL体，不支持LANGUAGE plpgsql + $$包裹，且没有RETURNS
        String body = definition == null ? "" : definition.trim();
        if (StringUtil.isNotBlank(body) && !body.endsWith(";")) {
            body += ";";
        }
        this.sqlBuilder.append("\nAS\n").append(body);
    }

    /**
     * 获取参数定义，OpenGauss要求参数模式位于参数名之前
     *
     * @param param 参数
     * @return 参数定义
     */
    private String parameterDefinition(OpenGaussRoutineParam param) {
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
    private String typeDefinition(OpenGaussRoutineParam param) {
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
}
