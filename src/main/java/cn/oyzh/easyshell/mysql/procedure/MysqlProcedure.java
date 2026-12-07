package cn.oyzh.easyshell.mysql.procedure;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.mysql.routine.MysqlRoutineSchema;

/**
 * MySQL存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlProcedure extends MysqlRoutineSchema implements DBProcedure, ObjectCopier<MysqlProcedure> {

    @Override
    public void copy(MysqlProcedure procedure) {
        this.setParams(procedure.getParams());
        this.setDefiner(procedure.getDefiner());
        this.setComment(procedure.getComment());
        this.setDefinition(procedure.getDefinition());
        this.setSecurityType(procedure.getSecurityType());
        this.setCharacteristic(procedure.getCharacteristic());
    }
}
