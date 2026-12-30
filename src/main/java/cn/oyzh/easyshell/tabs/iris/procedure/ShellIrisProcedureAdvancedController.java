package cn.oyzh.easyshell.tabs.iris.procedure;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import javafx.fxml.FXML;

/**
 * Iris 存储过程高级特性面板。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisProcedureAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private DBSecurityTypeComboBox securityType;

    @Override
    public void init(ShellRoutineTarget target, DBRoutine routine, boolean newData) {
        this.securityType.init(DBDialect.IRIS);
        if (newData) {
            this.securityType.selectFirst();
            return;
        }
        this.securityType.select(routine.getSecurityType());
    }

    @Override
    public void apply(DBRoutine routine) {
        routine.setSecurityType(this.securityType.getSelectedItem());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.securityType, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.securityType, listener);
    }
}
