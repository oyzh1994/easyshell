package cn.oyzh.easyshell.opengauss.generator.routine;

import cn.oyzh.easyshell.opengauss.generator.function.OpenGaussFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.opengauss.object.OpenGaussFunction;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

/**
 * 函数sql生成器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public final class OpenGaussFunctionSqlGenerator {

    private OpenGaussFunctionSqlGenerator() {
    }

    /**
     * 生成单条SQL
     *
     * @param function 函数
     * @return SQL语句
     */
    public static String generateSqlSingle(OpenGaussFunction function) {
        DBFunctionCreateParam<OpenGaussFunction> param = new DBFunctionCreateParam<>(null, function.getSchema());
        param.setSchema(function.getSchema());
        param.setFunction(function);
        return DBFunctionCreateSqlGenerator.generateSqlSingle(param, OpenGaussFunctionCreateSqlGenerator.class);
    }
}
