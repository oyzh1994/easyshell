package cn.oyzh.easyshell.sqlserver.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * SqlServer存储过程
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class SqlServerProcedure extends SqlServerRoutine implements DBProcedure, ObjectCopier<SqlServerProcedure> {

    @Override
    public void copy(SqlServerProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
