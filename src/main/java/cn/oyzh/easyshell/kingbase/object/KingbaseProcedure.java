package cn.oyzh.easyshell.kingbase.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * Kingbase存储过程
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class KingbaseProcedure extends KingbaseRoutine implements DBProcedure, ObjectCopier<KingbaseProcedure> {

    @Override
    public void copy(KingbaseProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
