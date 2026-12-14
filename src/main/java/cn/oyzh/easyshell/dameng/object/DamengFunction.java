package cn.oyzh.easyshell.dameng.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.routine.DBFunction;

/**
 * 达梦函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DamengFunction extends DamengRoutine implements DBFunction, ObjectCopier<DamengFunction> {

    @Override
    public void copy(DamengFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
