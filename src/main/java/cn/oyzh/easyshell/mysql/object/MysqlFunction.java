package cn.oyzh.easyshell.mysql.object;

import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.common.object.ObjectCopier;

/**
 * MySQL函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlFunction extends MysqlRoutine implements DBFunction, ObjectCopier<MysqlFunction> {

    @Override
    public void copy(MysqlFunction function) {
       DBFunction.super.copyFunction(function);
    }

}
