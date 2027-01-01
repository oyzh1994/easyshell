package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * CockroachDB存储过程
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBProcedure extends CockroachDBRoutine implements DBProcedure, ObjectCopier<CockroachDBProcedure> {

    @Override
    public void copy(CockroachDBProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
