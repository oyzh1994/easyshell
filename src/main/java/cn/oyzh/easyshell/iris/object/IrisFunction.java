package cn.oyzh.easyshell.iris.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.routine.DBFunction;

/**
 * Iris函数
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisFunction extends IrisRoutine implements DBFunction, ObjectCopier<IrisFunction> {

    @Override
    public void copy(IrisFunction function) {
        DBFunction.super.copyFunction(function);
    }
}
