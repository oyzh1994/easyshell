package cn.oyzh.easyshell.cockroachdb.generator.routine;

import cn.oyzh.easyshell.cockroachdb.generator.procedure.CockroachDBProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBProcedure;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * 存储过程sql生成器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class CockroachDBProcedureSqlGenerator {

    private CockroachDBProcedureSqlGenerator() {
    }

    /**
     * 生成单条SQL
     *
     * @param procedure 存储过程
     * @return SQL语句
     */
    public static String generateSqlSingle(CockroachDBProcedure procedure) {
        DBProcedureCreateParam<CockroachDBProcedure> param = new DBProcedureCreateParam<>(null, procedure.getSchema());
        param.setSchema(procedure.getSchema());
        param.setProcedure(procedure);
        return DBProcedureCreateSqlGenerator.generateSqlSingle(param, CockroachDBProcedureCreateSqlGenerator.class);
    }
}
