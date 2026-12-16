package cn.oyzh.easyshell.h2.generator.function;

import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;

/**
 * H2 修改函数 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2FunctionAlertSqlGenerator extends DBFunctionAlertSqlGenerator {

    /**
     * 构造H2FunctionAlertSqlGenerator实例
     */
    public H2FunctionAlertSqlGenerator() {
        super(DBDialect.H2);
    }

    /**
     * 生成SQL片段
     *
     * @param param 修改函数参数
     */
    @Override
    protected void generateInner(DBFunctionAlertParam<?> param) {
        this.sqlList.addAll(H2RoutineSqlGenerator.alert(param == null ? null : (H2Routine) param.getFunction()));
    }
}
