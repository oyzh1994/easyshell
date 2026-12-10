package cn.oyzh.easyshell.tabs.mysql.function;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.fx.db.ShellDBSecurityTypeComboBox;
import cn.oyzh.easyshell.fx.mysql.routine.ShellMysqlCharacteristicCombobox;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import javafx.fxml.FXML;

/**
 * Mysql 函数高级特性面板（函数设计页动态加载）。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellMysqlFunctionAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private ShellDBSecurityTypeComboBox securityType;

    @FXML
    private FXTextField definer;

    @FXML
    private ShellMysqlCharacteristicCombobox characteristic;

    @Override
    public void init(ShellRoutineTarget target, DBRoutineSchema routine, boolean newData) {
        this.securityType.init(DBDialect.MYSQL);
        if (newData) {
            this.definer.text("`root`@`%`");
            this.characteristic.select(cn.oyzh.easyshell.util.db.ShellRoutineCharacteristicUtil.CONTAINS_SQL);
            this.securityType.selectFirst();
            return;
        }
        this.definer.text(routine.getDefiner());
        this.characteristic.select(routine.getCharacteristic());
        this.securityType.select(routine.getSecurityType());
    }

    @Override
    public void apply(DBRoutineSchema routine) {
        routine.setDefiner(this.definer.getTextTrim());
        routine.setCharacteristic(this.characteristic.getSelectedItem());
        routine.setSecurityType(this.securityType.getSelectedItem());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.securityType, listener);
        DBStatusListenerManager.bindListener(this.definer, listener);
        DBStatusListenerManager.bindListener(this.characteristic, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.securityType, listener);
        DBStatusListenerManager.unbindListener(this.definer, listener);
        DBStatusListenerManager.unbindListener(this.characteristic, listener);
    }
}