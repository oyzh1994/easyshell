package cn.oyzh.easyshell.dolt.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * Dolt存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DoltProcedure extends DoltRoutine implements DBProcedure, ObjectCopier<DoltProcedure> {

    @Override
    public void copy(DoltProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
