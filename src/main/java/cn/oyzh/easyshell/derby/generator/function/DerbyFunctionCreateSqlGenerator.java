package cn.oyzh.easyshell.derby.generator.function;

import cn.oyzh.easyshell.derby.generator.routine.DerbyRoutineSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;

/**
 * Derby 创建函数 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class DerbyFunctionCreateSqlGenerator extends DBFunctionCreateSqlGenerator {

    /**
     * 构造DerbyFunctionCreateSqlGenerator实例
     */
    public DerbyFunctionCreateSqlGenerator() {
        super(DBDialect.DERBY);
    }

    @Override
    protected void generateInner(DBFunctionCreateParam<?> param) {
        DerbyRoutine routine = param == null ? null : (DerbyRoutine) param.getFunction();
        this.sqlBuilder.append(DerbyRoutineSqlGenerator.createStatement(routine));
    }
}
