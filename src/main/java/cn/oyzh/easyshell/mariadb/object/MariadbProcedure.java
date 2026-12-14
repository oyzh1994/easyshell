package cn.oyzh.easyshell.mariadb.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * MariaDB存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MariadbProcedure extends MariadbRoutine implements DBProcedure, ObjectCopier<MariadbProcedure> {

    @Override
    public void copy(MariadbProcedure procedure) {
     super.copyRoutine(procedure);
    }
}
