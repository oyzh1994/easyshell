package cn.oyzh.easyshell.mariadb.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * MariaDB函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MariadbFunction extends MariadbRoutine implements DBFunction, ObjectCopier<MariadbFunction> {

    @Override
    public void copy(MariadbFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
