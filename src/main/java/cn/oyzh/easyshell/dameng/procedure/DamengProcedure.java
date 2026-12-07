package cn.oyzh.easyshell.dameng.procedure;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.dameng.routine.DamengRoutineSchema;

/**
 * 达梦存储过程
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class DamengProcedure extends DamengRoutineSchema implements DBProcedure, ObjectCopier<DamengProcedure> {

    @Override
    public void copy(DamengProcedure procedure) {
        this.setParams(procedure.getParams());
//        this.setDefiner(procedure.getDefiner());
//        this.setComment(procedure.getComment());
        this.setDefinition(procedure.getDefinition());
        this.setSecurityType(procedure.getSecurityType());
        this.setCharacteristic(procedure.getCharacteristic());
    }
}
