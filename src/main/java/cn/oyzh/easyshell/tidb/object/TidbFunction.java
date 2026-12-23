package cn.oyzh.easyshell.tidb.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * TiDB函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TidbFunction extends TidbRoutine implements DBFunction, ObjectCopier<TidbFunction> {

    @Override
    public void copy(TidbFunction function) {
       DBFunction.super.copyFunction(function);
    }

}
