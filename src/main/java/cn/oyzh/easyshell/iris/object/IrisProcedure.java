package cn.oyzh.easyshell.iris.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * Iris存储过程
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisProcedure extends IrisRoutine implements DBProcedure, ObjectCopier<IrisProcedure> {

    @Override
    public void copy(IrisProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
