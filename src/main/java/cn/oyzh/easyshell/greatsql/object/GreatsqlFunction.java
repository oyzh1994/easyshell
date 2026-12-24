package cn.oyzh.easyshell.greatsql.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * GreatSQL函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class GreatsqlFunction extends GreatsqlRoutine implements DBFunction, ObjectCopier<GreatsqlFunction> {

    @Override
    public void copy(GreatsqlFunction function) {
       DBFunction.super.copyFunction(function);
    }

}
