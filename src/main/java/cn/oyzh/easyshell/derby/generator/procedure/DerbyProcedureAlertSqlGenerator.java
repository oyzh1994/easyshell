package cn.oyzh.easyshell.derby.generator.procedure;

import cn.oyzh.easyshell.derby.generator.routine.DerbyRoutineSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;

/**
 * Derby 修改过程 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class DerbyProcedureAlertSqlGenerator extends DBProcedureAlertSqlGenerator {

    /**
     * 构造DerbyProcedureAlertSqlGenerator实例
     */
    public DerbyProcedureAlertSqlGenerator() {
        super(DBDialect.DERBY);
    }

    @Override
    protected void generateInner(DBProcedureAlertParam<?> param) {
        this.sqlList.addAll(DerbyRoutineSqlGenerator.alert(param == null ? null : (DerbyRoutine) param.getProcedure()));
    }
}
