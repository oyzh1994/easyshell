package cn.oyzh.easyshell.tabs.sqlserver.function;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.fx.db.ShellDBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import cn.oyzh.common.util.StringUtil;
import javafx.fxml.FXML;

/**
 * SqlServer 函数高级特性面板（函数设计页动态加载）。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellSqlServerFunctionAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private ShellDBSecurityTypeComboBox securityType;

    @Override
    public void init(ShellRoutineTarget target, DBRoutineSchema routine, boolean newData) {
        this.securityType.init(DBDialect.SQLSERVER);
        if (newData) {
            this.securityType.selectFirst();
            return;
        }
        this.securityType.select(routine.getSecurityType());
    }

    @Override
    public void apply(DBRoutineSchema routine) {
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