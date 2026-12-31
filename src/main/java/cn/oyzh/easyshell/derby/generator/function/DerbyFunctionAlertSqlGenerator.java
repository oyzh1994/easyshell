package cn.oyzh.easyshell.derby.generator.function;

import cn.oyzh.easyshell.derby.generator.routine.DerbyRoutineSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;

/**
 * Derby 修改函数 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class DerbyFunctionAlertSqlGenerator extends DBFunctionAlertSqlGenerator {

    /**
     * 构造DerbyFunctionAlertSqlGenerator实例
     */
    public DerbyFunctionAlertSqlGenerator() {
        super(DBDialect.DERBY);
    }

    @Override
    protected void generateInner(DBFunctionAlertParam<?> param) {
        this.sqlList.addAll(DerbyRoutineSqlGenerator.alert(param == null ? null : (DerbyRoutine) param.getFunction()));
    }
}
