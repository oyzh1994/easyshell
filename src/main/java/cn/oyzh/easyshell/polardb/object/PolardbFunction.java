package cn.oyzh.easyshell.polardb.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * PolarDB函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PolardbFunction extends PolardbRoutine implements DBFunction, ObjectCopier<PolardbFunction> {

    @Override
    public void copy(PolardbFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
