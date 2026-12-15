package cn.oyzh.easyshell.postgresql.generator.routine;

import cn.oyzh.easyshell.postgresql.generator.function.PostgresqlFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.postgresql.object.PostgresqlFunction;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

/**
 * 函数sql生成器
 *
 * @author oyzh
 * @since 2024/08/09
 */
public final class PostgresqlFunctionSqlGenerator {

    private PostgresqlFunctionSqlGenerator() {
    }

    /**
     * 生成单条SQL
     *
     * @param function 函数
     * @return SQL语句
     */
    public static String generateSqlSingle(PostgresqlFunction function) {
        DBFunctionCreateParam<PostgresqlFunction> param = new DBFunctionCreateParam<>(null, function.getSchema());
        param.setSchema(function.getSchema());
        param.setFunction(function);
        return DBFunctionCreateSqlGenerator.generateSqlSingle(param, PostgresqlFunctionCreateSqlGenerator.class);
    }
}
