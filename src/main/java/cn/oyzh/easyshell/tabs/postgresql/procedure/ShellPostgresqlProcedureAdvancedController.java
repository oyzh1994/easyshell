package cn.oyzh.easyshell.tabs.postgresql.procedure;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.fx.db.ShellDBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import javafx.fxml.FXML;

/**
 * Postgresql 存储过程高级特性面板。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellPostgresqlProcedureAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private ShellDBSecurityTypeComboBox securityType;

    @FXML
    private FXCheckBox parallelEnable;

    @Override
    public void init(ShellRoutineTarget target, DBRoutineSchema routine, boolean newData) {
        this.securityType.init(DBDialect.POSTGRESQL, false);
        if (newData) {
            this.securityType.selectFirst();
            return;
        }
        this.securityType.select(routine.getSecurityType());
        String characteristic = routine.getCharacteristic();
        if (StringUtil.isNotBlank(characteristic) && characteristic.contains("PARALLEL_ENABLE")) {
            this.parallelEnable.setSelected(true);
        }
    }

    @Override
    public void apply(DBRoutineSchema routine) {
        routine.setCharacteristic(this.parallelEnable.isSelected() ? "PARALLEL_ENABLE" : null);
        routine.setSecurityType(this.securityType.getSelectedItem());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.securityType, listener);
        DBStatusListenerManager.bindListener(this.parallelEnable, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.securityType, listener);
        DBStatusListenerManager.unbindListener(this.parallelEnable, listener);
    }
}