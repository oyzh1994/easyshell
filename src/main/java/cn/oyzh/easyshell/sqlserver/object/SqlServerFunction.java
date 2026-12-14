package cn.oyzh.easyshell.sqlserver.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.routine.DBFunction;

/**
 * SqlServer函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerFunction extends SqlServerRoutine implements DBFunction, ObjectCopier<SqlServerFunction> {

    @Override
    public void copy(SqlServerFunction function) {
        DBFunction.super.copyFunction(function);
    }
}
