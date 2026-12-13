package cn.oyzh.easyshell.h2.generator.function;

import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

/**
 * H2 创建函数 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2FunctionCreateSqlGenerator extends H2RoutineSqlGenerator {

    /**
     * 构造H2FunctionCreateSqlGenerator实例
     */
    public H2FunctionCreateSqlGenerator() {
        super();
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建函数参数
     */
    private void _generate(DBFunctionCreateParam<?> param) {
        this.appendCreate(param == null ? null : (H2Routine) param.getFunction());
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建函数参数
     * @return SQL语句
     */
    public String generateSingle(DBFunctionCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建函数参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBFunctionCreateParam<?> param) {
        return new H2FunctionCreateSqlGenerator().generateSingle(param);
    }
}
