package cn.oyzh.easyshell.db2.procedure;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db2.routine.Db2RoutineSchema;

/**
 * Db2存储过程
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2Procedure extends Db2RoutineSchema implements DBProcedure, ObjectCopier<Db2Procedure> {

    @Override
    public void copy(Db2Procedure procedure) {
        this.setParams(procedure.getParams());
//        this.setDefiner(procedure.getDefiner());
//        this.setComment(procedure.getComment());
        this.setDefinition(procedure.getDefinition());
        this.setSecurityType(procedure.getSecurityType());
        this.setCharacteristic(procedure.getCharacteristic());
    }
}
