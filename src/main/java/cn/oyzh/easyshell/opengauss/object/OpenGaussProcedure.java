package cn.oyzh.easyshell.opengauss.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * OpenGauss存储过程
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussProcedure extends OpenGaussRoutine implements DBProcedure, ObjectCopier<OpenGaussProcedure> {

    @Override
    public void copy(OpenGaussProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
