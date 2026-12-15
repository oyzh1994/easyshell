package cn.oyzh.easyshell.mysql.generator.procedure;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mysql.object.MysqlProcedure;
import cn.oyzh.easyshell.mysql.object.MysqlRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * MySQL创建存储过程SQL生成器
 *
 * @author oyzh
 * @since 2026-08-28
 */
public class MysqlProcedureCreateSqlGenerator extends DBSqlGenerator {

    public MysqlProcedureCreateSqlGenerator( ) {
        super(DBDialect.MYSQL);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建存储过程参数
     */
    private void _generate(DBProcedureCreateParam<?> param) {
        String dbName = param.getDbName();
        MysqlProcedure procedure = (MysqlProcedure) param.getProcedure();
        this.sqlBuilder.append("CREATE ");
        // 定义者
        if (StringUtil.isNotBlank(procedure.getDefiner())) {
            this.sqlBuilder.append(" DEFINER = ")
                    .append(procedure.getDefiner());
        }
        this.sqlBuilder.append(" PROCEDURE ")
                .append(DBUtil.wrap(dbName, procedure.getName(), this.getDialect()));
        // 参数
        this.sqlBuilder.append(" (");
        List<MysqlRoutineParam> params = procedure.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (MysqlRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                this.sqlBuilder.append("\n")
                        .append(routineParam.getDefinition(true))
                        .append(",");
            }
        }
        StringUtil.deleteLast(this.sqlBuilder, ",");
        this.sqlBuilder.append("\n) ");
        // 注释
        if (StringUtil.isNotBlank(procedure.getComment())) {
            this.sqlBuilder.append(" \nCOMMENT ")
                    .append(DBUtil.wrapData(procedure.getComment(), this.getDialect()));
        }
        // 安全性
        if (StringUtil.isNotBlank(procedure.getSecurityType())) {
            this.sqlBuilder.append(" \nSQL SECURITY ")
                    .append(procedure.getSecurityType());
        }
        // 特征
        if (StringUtil.isNotBlank(procedure.getCharacteristic())) {
            this.sqlBuilder.append(" \n")
                    .append(procedure.getCharacteristic());
        }
        this.sqlBuilder.append(" \n")
                .append(procedure.getDefinition());
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建存储过程参数
     * @return SQL语句
     */
    public String generateSingle(DBProcedureCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建存储过程参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBProcedureCreateParam<?> param) {
        return new MysqlProcedureCreateSqlGenerator().generateSingle(param);
    }
}
