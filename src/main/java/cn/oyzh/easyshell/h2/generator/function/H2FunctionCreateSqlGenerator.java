package cn.oyzh.easyshell.h2.generator.function;

import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

/**
 * H2 创建函数 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2FunctionCreateSqlGenerator extends DBFunctionCreateSqlGenerator {

    /**
     * 构造H2FunctionCreateSqlGenerator实例
     */
    public H2FunctionCreateSqlGenerator() {
        super(DBDialect.H2);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建函数参数
     */
    @Override
    protected void generateInner(DBFunctionCreateParam<?> param) {
        H2Routine routine = param == null ? null : (H2Routine) param.getFunction();
        this.sqlBuilder.append(H2RoutineSqlGenerator.createStatement(routine));
    }
}
