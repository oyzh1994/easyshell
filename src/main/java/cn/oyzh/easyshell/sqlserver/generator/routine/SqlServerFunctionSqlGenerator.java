package cn.oyzh.easyshell.sqlserver.generator.routine;

import cn.oyzh.easyshell.sqlserver.generator.function.SqlServerFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

/**
 * 函数sql生成器
 *
 * @author oyzh
 * @since 2024/08/09
 */
public final class SqlServerFunctionSqlGenerator {

    private SqlServerFunctionSqlGenerator() {
    }

    /**
     * 生成单条SQL
     *
     * @param function 函数
     * @return SQL语句
     */
    public static String generateSqlSingle(SqlServerFunction function) {
        DBFunctionCreateParam<SqlServerFunction> param = new DBFunctionCreateParam<>(null, function.getSchema());
        param.setSchema(function.getSchema());
        param.setFunction(function);
        return DBFunctionCreateSqlGenerator.generateSqlSingle(param, SqlServerFunctionCreateSqlGenerator.class);
    }
}
