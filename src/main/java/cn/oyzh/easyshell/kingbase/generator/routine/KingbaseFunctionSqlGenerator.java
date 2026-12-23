package cn.oyzh.easyshell.kingbase.generator.routine;

import cn.oyzh.easyshell.kingbase.generator.function.KingbaseFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.kingbase.object.KingbaseFunction;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

/**
 * 函数sql生成器
 *
 * @author oyzh
 * @since 2024/08/09
 */
public final class KingbaseFunctionSqlGenerator {

    private KingbaseFunctionSqlGenerator() {
    }

    /**
     * 生成单条SQL
     *
     * @param function 函数
     * @return SQL语句
     */
    public static String generateSqlSingle(KingbaseFunction function) {
        DBFunctionCreateParam<KingbaseFunction> param = new DBFunctionCreateParam<>(null, function.getSchema());
        param.setSchema(function.getSchema());
        param.setFunction(function);
        return DBFunctionCreateSqlGenerator.generateSqlSingle(param, KingbaseFunctionCreateSqlGenerator.class);
    }
}
