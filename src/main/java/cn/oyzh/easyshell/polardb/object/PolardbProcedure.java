package cn.oyzh.easyshell.polardb.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * PolarDB存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbProcedure extends PolardbRoutine implements DBProcedure, ObjectCopier<PolardbProcedure> {

    @Override
    public void copy(PolardbProcedure procedure) {
     super.copyRoutine(procedure);
    }
}
