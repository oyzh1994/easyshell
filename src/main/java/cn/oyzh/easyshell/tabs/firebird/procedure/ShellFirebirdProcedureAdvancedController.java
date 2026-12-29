package cn.oyzh.easyshell.tabs.firebird.procedure;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.routine.DBRoutine;

/**
 * Firebird 存储过程高级特性面板。
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdProcedureAdvancedController implements ShellDBRoutineAdvanced {

    @Override
    public void init(ShellRoutineTarget target, DBRoutine routine, boolean newData) {
    }

    @Override
    public void apply(DBRoutine routine) {
        routine.setCharacteristic(null);
        routine.setSecurityType(null);
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
    }
}