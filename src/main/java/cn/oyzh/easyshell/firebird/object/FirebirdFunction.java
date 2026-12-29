package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.routine.DBFunction;

/**
 * 达梦函数
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdFunction extends FirebirdRoutine implements DBFunction, ObjectCopier<FirebirdFunction> {

    @Override
    public void copy(FirebirdFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
