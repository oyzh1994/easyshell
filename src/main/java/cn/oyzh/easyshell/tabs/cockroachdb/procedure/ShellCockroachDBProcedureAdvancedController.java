package cn.oyzh.easyshell.tabs.cockroachdb.procedure;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
// 【已取代】CockroachDB 不支持 PARALLEL_ENABLE 特征，复选框已从 FXML 移除。
// import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import javafx.fxml.FXML;

/**
 * CockroachDB 存储过程高级特性面板。
 *
 * <p>CockroachDB 的 CREATE PROCEDURE 不支持 PARALLEL_ENABLE 特征，特征控件已从界面移除；
 * 安全性 SECURITY DEFINER/INVOKER 真库支持，保留。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBProcedureAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private DBSecurityTypeComboBox securityType;

    // 【已取代】CockroachDB 不支持 PARALLEL_ENABLE 特征，复选框已从 FXML 移除。
    // @FXML
    // private FXCheckBox parallelEnable;

    @Override
    public void init(ShellRoutineTarget target, DBRoutine routine, boolean newData) {
        this.securityType.init(DBDialect.COCKROACHDB, false);
        if (newData) {
            this.securityType.selectFirst();
            return;
        }
        this.securityType.select(routine.getSecurityType());
        // 【已取代】特征控件已移除，不再回显 PARALLEL_ENABLE。
        // String characteristic = routine.getCharacteristic();
        // if (StringUtil.isNotBlank(characteristic) && characteristic.contains("PARALLEL_ENABLE")) {
        //     this.parallelEnable.selected(true);
        // }
    }

    @Override
    public void apply(DBRoutine routine) {
        // 【已取代】CockroachDB 过程不支持 PARALLEL_ENABLE，特征固定写入 null，避免旧值被带入 DDL。
        // routine.setCharacteristic(this.parallelEnable.isSelected() ? "PARALLEL_ENABLE" : null);
        routine.setCharacteristic(null);
        routine.setSecurityType(this.securityType.getSelectedItem());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.securityType, listener);
        // 【已取代】特征控件已移除。
        // DBStatusListenerManager.bindListener(this.parallelEnable, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.securityType, listener);
        // 【已取代】特征控件已移除。
        // DBStatusListenerManager.unbindListener(this.parallelEnable, listener);
    }
}
