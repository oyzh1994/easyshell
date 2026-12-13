package cn.oyzh.easyshell.tabs.oracle.function;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import javafx.fxml.FXML;

/**
 * Oracle 函数高级特性面板（函数设计页动态加载）。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellOracleFunctionAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private DBSecurityTypeComboBox securityType;

    @FXML
    private FXCheckBox parallelEnable;

    // Oracle 普通函数不支持 AGGREGATE，页面已停用该复选框（旧代码保留说明）
    // @FXML
    // private FXCheckBox aggregate;

    @FXML
    private FXCheckBox pipelined;

    @FXML
    private FXCheckBox deterministic;

    @FXML
    private FXCheckBox resultCache;

    @Override
    public void init(ShellRoutineTarget target, DBRoutineSchema routine, boolean newData) {
        this.securityType.init(DBDialect.ORACLE);
        if (newData) {
            this.securityType.selectFirst();
            return;
        }
        this.securityType.select(routine.getSecurityType());
        String characteristic = routine.getCharacteristic();
        if (StringUtil.isNotBlank(characteristic)) {
            if (characteristic.replace("_", "").contains("PARALLELENABLE")) {
                this.parallelEnable.setSelected(true);
            }
            // AGGREGATE 不是普通函数的合法特征，生成器/保存归一化均剔除，页面不再展示
//            if (characteristic.contains("AGGREGATE")) {
//                this.aggregate.setSelected(true);
//            }
            if (characteristic.contains("PIPELINED")) {
                this.pipelined.setSelected(true);
            }
            if (characteristic.contains("DETERMINISTIC")) {
                this.deterministic.setSelected(true);
            }
            if (characteristic.replace("_", "").contains("RESULTCACHE")) {
                this.resultCache.setSelected(true);
            }
        }
    }

    @Override
    public void apply(DBRoutineSchema routine) {
        StringBuilder c = new StringBuilder();
        if (this.parallelEnable.isSelected()) {
            c.append(",PARALLEL_ENABLE");
        }
        // AGGREGATE 不是普通函数的合法特征，生成器/保存归一化均剔除，页面不再展示
//        if (this.aggregate.isSelected()) {
//            c.append(",AGGREGATE");
//        }
        if (this.pipelined.isSelected()) {
            c.append(",PIPELINED");
        }
        if (this.deterministic.isSelected()) {
            c.append(",DETERMINISTIC");
        }
        if (this.resultCache.isSelected()) {
            c.append(",RESULT_CACHE");
        }
        if (!c.isEmpty()) {
            routine.setCharacteristic(c.substring(1));
        } else {
            routine.setCharacteristic(null);
        }
        routine.setSecurityType(this.securityType.getSelectedItem());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.securityType, listener);
        DBStatusListenerManager.bindListener(this.parallelEnable, listener);
        // DBStatusListenerManager.bindListener(this.aggregate, listener);
        DBStatusListenerManager.bindListener(this.pipelined, listener);
        DBStatusListenerManager.bindListener(this.deterministic, listener);
        DBStatusListenerManager.bindListener(this.resultCache, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.securityType, listener);
        DBStatusListenerManager.unbindListener(this.parallelEnable, listener);
        // DBStatusListenerManager.unbindListener(this.aggregate, listener);
        DBStatusListenerManager.unbindListener(this.pipelined, listener);
        DBStatusListenerManager.unbindListener(this.deterministic, listener);
        DBStatusListenerManager.unbindListener(this.resultCache, listener);
    }
}