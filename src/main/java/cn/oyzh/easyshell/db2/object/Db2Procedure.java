package cn.oyzh.easyshell.db2.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * Db2存储过程
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2Procedure extends Db2Routine implements DBProcedure, ObjectCopier<Db2Procedure> {

    @Override
    public void copy(Db2Procedure procedure) {
        super.copyRoutine(procedure);
    }
}
