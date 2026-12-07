package cn.oyzh.easyshell.oracle.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.oracle.object.OracleRoutineSchema;

/**
 * Oracle存储过程
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleProcedure extends OracleRoutineSchema implements DBProcedure, ObjectCopier<OracleProcedure> {

    @Override
    public void copy(OracleProcedure procedure) {
        this.setParams(procedure.getParams());
//        this.setDefiner(procedure.getDefiner());
//        this.setComment(procedure.getComment());
        this.setDefinition(procedure.getDefinition());
        this.setSecurityType(procedure.getSecurityType());
        this.setCharacteristic(procedure.getCharacteristic());
    }
}
