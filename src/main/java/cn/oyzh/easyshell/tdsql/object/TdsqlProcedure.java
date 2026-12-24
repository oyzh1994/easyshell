package cn.oyzh.easyshell.tdsql.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * TDSQL存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TdsqlProcedure extends TdsqlRoutine implements DBProcedure, ObjectCopier<TdsqlProcedure> {

    @Override
    public void copy(TdsqlProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
