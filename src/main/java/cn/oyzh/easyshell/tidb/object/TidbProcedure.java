package cn.oyzh.easyshell.tidb.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * TiDB存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TidbProcedure extends TidbRoutine implements DBProcedure, ObjectCopier<TidbProcedure> {

    @Override
    public void copy(TidbProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
