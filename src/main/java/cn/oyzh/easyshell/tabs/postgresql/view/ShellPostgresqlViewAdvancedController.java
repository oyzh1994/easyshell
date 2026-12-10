package cn.oyzh.easyshell.tabs.postgresql.view;

import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.easyshell.fx.db.ShellDBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.view.DBView;
import javafx.fxml.FXML;

/**
 * PostgreSQL 视图高级特性面板（仅含「安全性」选项）
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class ShellPostgresqlViewAdvancedController implements ShellDBViewAdvanced {

    /**
     * 安全性
     */
    @FXML
    private ShellDBSecurityTypeComboBox securityType;

    @Override
    public void init(ShellViewTarget<?> target, DBView view, boolean newData) {
        this.securityType.init(target.getDialect());
        if (newData) {
            return;
        }
        this.securityType.select(view.getSecurityType());
    }

    @Override
    public void apply(DBView view) {
        view.setSecurityType(this.securityType.getSelectedItem());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        cn.oyzh.fx.db.listener.DBStatusListenerManager.bindListener(this.securityType, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        cn.oyzh.fx.db.listener.DBStatusListenerManager.unbindListener(this.securityType, listener);
    }
}
