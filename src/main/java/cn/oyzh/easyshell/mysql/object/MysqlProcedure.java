package cn.oyzh.easyshell.mysql.object;

import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.common.object.ObjectCopier;

/**
 * MySQL存储过程
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlProcedure extends MysqlRoutine implements DBProcedure, ObjectCopier<MysqlProcedure> {

    @Override
    public void copy(MysqlProcedure procedure) {
        super.copyRoutine(procedure);
    }
}
