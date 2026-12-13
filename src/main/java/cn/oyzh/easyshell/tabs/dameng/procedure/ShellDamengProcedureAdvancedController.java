package cn.oyzh.easyshell.tabs.dameng.procedure;

// 【已取代】特征回显逻辑随 PARALLEL_ENABLE 控件一起停用，见下方 init 注释。
// import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
// 【已取代】达梦 DM8 的 CREATE PROCEDURE 不接受 PARALLEL_ENABLE 子句（真库实测任何
// 参数形式/顺序均报「PARALLEL_ENABLE 附近语法分析出错」），特征复选框已从 FXML 移除。
// import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import javafx.fxml.FXML;

/**
 * Dameng 存储过程高级特性面板。
 *
 * <p>达梦 DM8 的 CREATE PROCEDURE 不接受 PARALLEL_ENABLE 特征（真库实测：无论参数形式、
 * 是否带 AUTHID、何种顺序，均在 PARALLEL_ENABLE 处报「语法分析出错」），原特征复选框
 * 已停用。安全性 AUTHID 真库支持，保留。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDamengProcedureAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private DBSecurityTypeComboBox securityType;

    // 【已取代】PARALLEL_ENABLE 特征控件已从 FXML 移除。
    // @FXML
    // private FXCheckBox parallelEnable;

    @Override
    public void init(ShellRoutineTarget target, DBRoutineSchema routine, boolean newData) {
        this.securityType.init(DBDialect.DAMENG);
        if (newData) {
            this.securityType.selectFirst();
            return;
        }
        this.securityType.select(routine.getSecurityType());
        // 【已取代】特征控件已移除，不再回显 PARALLEL_ENABLE。
        // String characteristic = routine.getCharacteristic();
        // if (StringUtil.isNotBlank(characteristic) && characteristic.contains("PARALLEL_ENABLE")) {
        //     this.parallelEnable.setSelected(true);
        // }
    }

    @Override
    public void apply(DBRoutineSchema routine) {
        // 【已取代】达梦过程不支持任何高级特征，固定写入 null，避免旧值被带入 DDL。
        // routine.setCharacteristic(this.parallelEnable.isSelected() ? "PARALLEL_ENABLE" : null);
        routine.setCharacteristic(null);
        routine.setSecurityType(this.securityType.getSelectedItem());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.securityType, listener);
        // 【已取代】特征控件已移除，不再绑定监听器。
        // DBStatusListenerManager.bindListener(this.parallelEnable, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.securityType, listener);
        // 【已取代】特征控件已移除，不再解绑监听器。
        // DBStatusListenerManager.unbindListener(this.parallelEnable, listener);
    }
}
