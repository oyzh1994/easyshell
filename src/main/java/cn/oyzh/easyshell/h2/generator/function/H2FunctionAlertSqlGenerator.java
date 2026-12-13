package cn.oyzh.easyshell.h2.generator.function;

import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;

import java.util.List;

/**
 * H2 修改函数 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2FunctionAlertSqlGenerator extends H2RoutineSqlGenerator {

    /**
     * 构造H2FunctionAlertSqlGenerator实例
     */
    public H2FunctionAlertSqlGenerator() {
        super();
    }

    /**
     * 生成SQL片段
     *
     * @param param 修改函数参数
     */
    private void _generate(DBFunctionAlertParam<?> param) {
        this.appendAlert(param == null ? null : (H2Routine) param.getFunction());
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改函数参数
     * @return SQL列表
     */
    public List<String> generate(DBFunctionAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改函数参数
     * @return SQL语句
     */
    public String generateSingle(DBFunctionAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改函数参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBFunctionAlertParam<?> param) {
        return new H2FunctionAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改函数参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBFunctionAlertParam<?> param) {
        return new H2FunctionAlertSqlGenerator().generateSingle(param);
    }
}
