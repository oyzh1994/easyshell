package cn.oyzh.easyshell.tdsql.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * TDSQL函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TdsqlFunction extends TdsqlRoutine implements DBFunction, ObjectCopier<TdsqlFunction> {

    @Override
    public void copy(TdsqlFunction function) {
       DBFunction.super.copyFunction(function);
    }

}
