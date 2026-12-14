package cn.oyzh.easyshell.postgresql.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * PostgreSQL存储过程
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class PostgresqlProcedure extends PostgresqlRoutine implements DBProcedure, ObjectCopier<PostgresqlProcedure> {

    @Override
    public void copy(PostgresqlProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
