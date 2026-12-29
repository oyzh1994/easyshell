package cn.oyzh.easyshell.tabs.firebird.function;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import javafx.fxml.FXML;

/**
 * Firebird 函数高级特性面板（函数设计页动态加载）。
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdFunctionAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private FXCheckBox deterministic;

    @Override
    public void init(ShellRoutineTarget target, DBRoutine routine, boolean newData) {
        if (newData || routine == null) {
            return;
        }
        String characteristic = routine.getCharacteristic();
        this.deterministic.setSelected(StringUtil.isNotBlank(characteristic)
                && StringUtil.containsIgnoreCase(characteristic, "DETERMINISTIC"));
    }

    @Override
    public void apply(DBRoutine routine) {
        routine.setCharacteristic(this.deterministic.isSelected() ? "DETERMINISTIC" : null);
        routine.setSecurityType(null);
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.deterministic, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.deterministic, listener);
    }
}