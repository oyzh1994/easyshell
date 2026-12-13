package cn.oyzh.easyshell.tabs.db2.function;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
// 【已取代】DB2 LUW 例程无 SQL SECURITY / AUTHID 子句，安全性控件已从 FXML 移除。
// import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
// 【已取代】安全性下拉框移除后不再需要方言入参。
// import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import javafx.fxml.FXML;

/**
 * Db2 函数高级特性面板（函数设计页动态加载）。
 *
 * <p>DB2 LUW 11.5.8 的 CREATE FUNCTION 不接受 AUTHID / SQL SECURITY 子句（真库实测报
 * SQLCODE=-104），SYSCAT.ROUTINES 也没有可写的安全属性列。原「安全性」下拉框选择后
 * 既无法写入 DDL，也无法从目录回读，必然回显丢失，故整段停用（与 DB2 视图设计页一致）。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDb2FunctionAdvancedController implements ShellDBRoutineAdvanced {

    // 【已取代】DB2 例程无 SQL SECURITY / AUTHID 子句，安全性控件已从 FXML 移除。
    // @FXML
    // private DBSecurityTypeComboBox securityType;

    @FXML
    private FXCheckBox parallelEnable;

    @FXML
    private FXCheckBox aggregate;

    @FXML
    private FXCheckBox pipelined;

    @FXML
    private FXCheckBox deterministic;

    @FXML
    private FXCheckBox resultCache;

    @Override
    public void init(ShellRoutineTarget target, DBRoutineSchema routine, boolean newData) {
        // 【已取代】安全性控件已移除，不再 init/select。
        // this.securityType.init(DBDialect.DB2);
        // if (newData) {
        //     this.securityType.selectFirst();
        //     return;
        // }
        // this.securityType.select(routine.getSecurityType());
        if (newData) {
            return;
        }
        String characteristic = routine.getCharacteristic();
        if (StringUtil.isNotBlank(characteristic)) {
            if (characteristic.replace("_", "").contains("PARALLELENABLE")) {
                this.parallelEnable.setSelected(true);
            }
            if (characteristic.contains("AGGREGATE")) {
                this.aggregate.setSelected(true);
            }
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
        if (this.aggregate.isSelected()) {
            c.append(",AGGREGATE");
        }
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
        // 【已取代】安全性控件已移除，不再写回 securityType。
        // routine.setSecurityType(this.securityType.getSelectedItem());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        // 【已取代】安全性控件已移除，不再绑定监听。
        // DBStatusListenerManager.bindListener(this.securityType, listener);
        DBStatusListenerManager.bindListener(this.parallelEnable, listener);
        DBStatusListenerManager.bindListener(this.aggregate, listener);
        DBStatusListenerManager.bindListener(this.pipelined, listener);
        DBStatusListenerManager.bindListener(this.deterministic, listener);
        DBStatusListenerManager.bindListener(this.resultCache, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        // 【已取代】安全性控件已移除，不再解绑监听。
        // DBStatusListenerManager.unbindListener(this.securityType, listener);
        DBStatusListenerManager.unbindListener(this.parallelEnable, listener);
        DBStatusListenerManager.unbindListener(this.aggregate, listener);
        DBStatusListenerManager.unbindListener(this.pipelined, listener);
        DBStatusListenerManager.unbindListener(this.deterministic, listener);
        DBStatusListenerManager.unbindListener(this.resultCache, listener);
    }
}
