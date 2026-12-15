package cn.oyzh.easyshell.h2.generator.procedure;

import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBProcedureAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;

/**
 * H2 修改过程 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2ProcedureAlertSqlGenerator extends DBProcedureAlertSqlGenerator {

    /**
     * 构造H2ProcedureAlertSqlGenerator实例
     */
    public H2ProcedureAlertSqlGenerator() {
        super(DBDialect.H2);
    }

    /**
     * 生成SQL片段
     *
     * @param param 修改过程参数
     */
    @Override
    protected void generateInner(DBProcedureAlertParam<?> param) {
        this.sqlList.addAll(H2RoutineSqlGenerator.alert(param == null ? null : (H2Routine) param.getProcedure()));
    }
}
