package cn.oyzh.easyshell.oceanbase.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * OceanBase存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseProcedure extends OceanbaseRoutine implements DBProcedure, ObjectCopier<OceanbaseProcedure> {

    @Override
    public void copy(OceanbaseProcedure procedure) {
     super.copyRoutine(procedure);
    }
}
