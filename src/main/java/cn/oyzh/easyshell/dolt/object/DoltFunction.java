package cn.oyzh.easyshell.dolt.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * Dolt函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DoltFunction extends DoltRoutine implements DBFunction, ObjectCopier<DoltFunction> {

    @Override
    public void copy(DoltFunction function) {
       DBFunction.super.copyFunction(function);
    }

}
