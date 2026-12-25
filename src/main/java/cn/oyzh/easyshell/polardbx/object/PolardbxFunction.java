package cn.oyzh.easyshell.polardbx.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * PolarDB-X函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbxFunction extends PolardbxRoutine implements DBFunction, ObjectCopier<PolardbxFunction> {

    @Override
    public void copy(PolardbxFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
