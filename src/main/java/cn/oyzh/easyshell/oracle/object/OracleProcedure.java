package cn.oyzh.easyshell.oracle.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * Oracle存储过程
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleProcedure extends OracleRoutine implements DBProcedure, ObjectCopier<OracleProcedure> {

    @Override
    public void copy(OracleProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
