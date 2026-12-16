package cn.oyzh.easyshell.postgresql.generator.routine;

import cn.oyzh.easyshell.postgresql.generator.procedure.PostgresqlProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlProcedure;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * 存储过程sql生成器
 *
 * @author oyzh
 * @since 2024/08/09
 */
public final class PostgresqlProcedureSqlGenerator {

    private PostgresqlProcedureSqlGenerator() {
    }

    /**
     * 生成单条SQL
     *
     * @param procedure 存储过程
     * @return SQL语句
     */
    public static String generateSqlSingle(PostgresqlProcedure procedure) {
        DBProcedureCreateParam<PostgresqlProcedure> param = new DBProcedureCreateParam<>(null, procedure.getSchema());
        param.setSchema(procedure.getSchema());
        param.setProcedure(procedure);
        return DBProcedureCreateSqlGenerator.generateSqlSingle(param, PostgresqlProcedureCreateSqlGenerator.class);
    }
}
