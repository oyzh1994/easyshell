package cn.oyzh.easyshell.greatsql.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * GreatSQL存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class GreatsqlProcedure extends GreatsqlRoutine implements DBProcedure, ObjectCopier<GreatsqlProcedure> {

    @Override
    public void copy(GreatsqlProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
