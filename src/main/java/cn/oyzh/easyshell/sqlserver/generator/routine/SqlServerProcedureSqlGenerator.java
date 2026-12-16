package cn.oyzh.easyshell.sqlserver.generator.routine;

import cn.oyzh.easyshell.sqlserver.generator.procedure.SqlServerProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * 存储过程sql生成器
 *
 * @author oyzh
 * @since 2024/08/09
 */
public final class SqlServerProcedureSqlGenerator {

    private SqlServerProcedureSqlGenerator() {
    }

    /**
     * 生成单条SQL
     *
     * @param procedure 存储过程
     * @return SQL语句
     */
    public static String generateSqlSingle(SqlServerProcedure procedure) {
        DBProcedureCreateParam<SqlServerProcedure> param = new DBProcedureCreateParam<>(null, procedure.getSchema());
        param.setSchema(procedure.getSchema());
        param.setProcedure(procedure);
        return DBProcedureCreateSqlGenerator.generateSqlSingle(param, SqlServerProcedureCreateSqlGenerator.class);
    }
}
