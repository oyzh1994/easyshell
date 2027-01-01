package cn.oyzh.easyshell.tabs.cockroachdb.function;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import javafx.fxml.FXML;

import java.util.List;
import java.util.Locale;

/**
 * CockroachDB 函数高级特性面板（函数设计页动态加载）。
 *
 * <p>CockroachDB 的 CREATE FUNCTION 仅支持 SECURITY INVOKER/DEFINER、易变性
 * （VOLATILE/STABLE/IMMUTABLE）与 STRICT；不支持 PARALLEL SAFE、AGGREGATE、
 * PIPELINED、DETERMINISTIC、RESULT_CACHE 等子句（真库 v25.4 实测报语法错误或未实现）。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBFunctionAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private DBSecurityTypeComboBox securityType;

    @FXML
    private FXComboBox<String> volatility;

    @FXML
    private FXCheckBox strict;

    // 【已取代】以下复选框对应的子句均不被 CockroachDB 支持，已从 FXML 移除，改用 volatility + strict。
    // @FXML
    // private FXCheckBox parallelEnable;

    // @FXML
    // private FXCheckBox aggregate;

    // @FXML
    // private FXCheckBox pipelined;

    // @FXML
    // private FXCheckBox deterministic;

    // @FXML
    // private FXCheckBox resultCache;

    @Override
    public void init(ShellRoutineTarget target, DBRoutine routine, boolean newData) {
        this.securityType.init(DBDialect.COCKROACHDB, false);
        this.volatility.clearItems();
        this.volatility.addItems(List.of("VOLATILE", "STABLE", "IMMUTABLE"));
        if (newData) {
            this.securityType.selectFirst();
            this.volatility.select("VOLATILE");
            this.strict.selected(false);
            return;
        }
        this.securityType.select(routine.getSecurityType());
        String characteristic = routine.getCharacteristic();
        // 【已取代】原逻辑直接回显不支持的 PARALLEL_ENABLE/AGGREGATE/PIPELINED/DETERMINISTIC/RESULT_CACHE。
        // if (StringUtil.isNotBlank(characteristic)) {
        //     if (characteristic.replace("_", "").contains("PARALLELENABLE")) {
        //         this.parallelEnable.selected(true);
        //     }
        //     if (characteristic.contains("AGGREGATE")) {
        //         this.aggregate.selected(true);
        //     }
        //     if (characteristic.contains("PIPELINED")) {
        //         this.pipelined.selected(true);
        //     }
        //     if (characteristic.contains("DETERMINISTIC")) {
        //         this.deterministic.selected(true);
        //     }
        //     if (characteristic.replace("_", "").contains("RESULTCACHE")) {
        //         this.resultCache.selected(true);
        //     }
        // }
        if (StringUtil.isBlank(characteristic)) {
            this.volatility.select("VOLATILE");
            this.strict.selected(false);
            return;
        }
        String upper = characteristic.toUpperCase(Locale.ROOT);
        if (upper.contains("IMMUTABLE") || upper.contains("DETERMINISTIC")) {
            this.volatility.select("IMMUTABLE");
        } else if (upper.contains("STABLE")) {
            this.volatility.select("STABLE");
        } else {
            this.volatility.select("VOLATILE");
        }
        this.strict.selected(upper.contains("STRICT"));
    }

    @Override
    public void apply(DBRoutine routine) {
        // 【已取代】原逻辑把不支持的复选框值拼入特征，PARALLEL_ENABLE 会生成 CRDB 无法解析的 PARALLEL SAFE。
        // StringBuilder c = new StringBuilder();
        // if (this.parallelEnable.isSelected()) {
        //     c.append(",PARALLEL_ENABLE");
        // }
        // if (this.aggregate.isSelected()) {
        //     c.append(",AGGREGATE");
        // }
        // if (this.pipelined.isSelected()) {
        //     c.append(",PIPELINED");
        // }
        // if (this.deterministic.isSelected()) {
        //     c.append(",DETERMINISTIC");
        // }
        // if (this.resultCache.isSelected()) {
        //     c.append(",RESULT_CACHE");
        // }
        // if (!c.isEmpty()) {
        //     routine.setCharacteristic(c.substring(1));
        // } else {
        //     routine.setCharacteristic(null);
        // }
        StringBuilder c = new StringBuilder();
        String volatility = this.volatility.getSelectedItem();
        if (StringUtil.isNotBlank(volatility)) {
            c.append(volatility);
        }
        if (this.strict.isSelected()) {
            if (!c.isEmpty()) {
                c.append(",");
            }
            c.append("STRICT");
        }
        routine.setCharacteristic(c.isEmpty() ? null : c.toString());
        routine.setSecurityType(this.securityType.getSelectedItem());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.securityType, listener);
        DBStatusListenerManager.bindListener(this.volatility, listener);
        DBStatusListenerManager.bindListener(this.strict, listener);
        // 【已取代】不支持的复选框已移除。
        // DBStatusListenerManager.bindListener(this.parallelEnable, listener);
        // DBStatusListenerManager.bindListener(this.aggregate, listener);
        // DBStatusListenerManager.bindListener(this.pipelined, listener);
        // DBStatusListenerManager.bindListener(this.deterministic, listener);
        // DBStatusListenerManager.bindListener(this.resultCache, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.securityType, listener);
        DBStatusListenerManager.unbindListener(this.volatility, listener);
        DBStatusListenerManager.unbindListener(this.strict, listener);
        // 【已取代】不支持的复选框已移除。
        // DBStatusListenerManager.unbindListener(this.parallelEnable, listener);
        // DBStatusListenerManager.unbindListener(this.aggregate, listener);
        // DBStatusListenerManager.unbindListener(this.pipelined, listener);
        // DBStatusListenerManager.unbindListener(this.deterministic, listener);
        // DBStatusListenerManager.unbindListener(this.resultCache, listener);
    }
}
