package cn.oyzh.easyshell.hsqldb.generator.procedure;

import cn.oyzh.easyshell.hsqldb.generator.routine.HsqldbRoutineSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;

/**
 * Hsqldb 修改过程 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbProcedureAlertSqlGenerator extends DBProcedureAlertSqlGenerator {

    /**
     * 构造HsqldbProcedureAlertSqlGenerator实例
     */
    public HsqldbProcedureAlertSqlGenerator() {
        super(DBDialect.HSQLDB);
    }

    @Override
    protected void generateInner(DBProcedureAlertParam<?> param) {
        this.sqlList.addAll(HsqldbRoutineSqlGenerator.alert(param == null ? null : (HsqldbRoutine) param.getProcedure()));
    }
}
