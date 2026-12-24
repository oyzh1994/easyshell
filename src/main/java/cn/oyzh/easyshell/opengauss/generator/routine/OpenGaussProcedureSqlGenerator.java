package cn.oyzh.easyshell.opengauss.generator.routine;

import cn.oyzh.easyshell.opengauss.generator.procedure.OpenGaussProcedureCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.object.OpenGaussProcedure;
import cn.oyzh.fx.db.generator.DBProcedureCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;

/**
 * 存储过程sql生成器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public final class OpenGaussProcedureSqlGenerator {

    private OpenGaussProcedureSqlGenerator() {
    }

    /**
     * 生成单条SQL
     *
     * @param procedure 存储过程
     * @return SQL语句
     */
    public static String generateSqlSingle(OpenGaussProcedure procedure) {
        DBProcedureCreateParam<OpenGaussProcedure> param = new DBProcedureCreateParam<>(null, procedure.getSchema());
        param.setSchema(procedure.getSchema());
        param.setProcedure(procedure);
        return DBProcedureCreateSqlGenerator.generateSqlSingle(param, OpenGaussProcedureCreateSqlGenerator.class);
    }
}
