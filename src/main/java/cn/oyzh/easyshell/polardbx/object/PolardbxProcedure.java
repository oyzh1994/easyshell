package cn.oyzh.easyshell.polardbx.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * PolarDB-X存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbxProcedure extends PolardbxRoutine implements DBProcedure, ObjectCopier<PolardbxProcedure> {

    @Override
    public void copy(PolardbxProcedure procedure) {
     super.copyRoutine(procedure);
    }
}
