package cn.oyzh.easyshell.cockroachdb.generator.routine;

import cn.oyzh.easyshell.cockroachdb.generator.function.CockroachDBFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBFunction;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

/**
 * 函数sql生成器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class CockroachDBFunctionSqlGenerator {

    private CockroachDBFunctionSqlGenerator() {
    }

    /**
     * 生成单条SQL
     *
     * @param function 函数
     * @return SQL语句
     */
    public static String generateSqlSingle(CockroachDBFunction function) {
        DBFunctionCreateParam<CockroachDBFunction> param = new DBFunctionCreateParam<>(null, function.getSchema());
        param.setSchema(function.getSchema());
        param.setFunction(function);
        return DBFunctionCreateSqlGenerator.generateSqlSingle(param, CockroachDBFunctionCreateSqlGenerator.class);
    }
}
