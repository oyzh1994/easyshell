package cn.oyzh.easyshell.postgresql.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.routine.DBFunction;

/**
 * PostgreSQL函数
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlFunction extends PostgresqlRoutine implements DBFunction, ObjectCopier<PostgresqlFunction> {

    @Override
    public void copy(PostgresqlFunction function) {
        DBFunction.super.copyFunction(function);
    }

}
