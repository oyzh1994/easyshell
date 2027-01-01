package cn.oyzh.easyshell.tabs.cockroachdb.view;

import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.fx.db.ui.DBSecurityTypeComboBox;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.view.DBView;
import javafx.fxml.FXML;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;

/**
 * CockroachDB 视图高级特性面板（仅含「安全性」选项）
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBViewAdvancedController implements ShellDBViewAdvanced {

    /**
     * 安全性
     */
    @FXML
    private DBSecurityTypeComboBox securityType;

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
        DBStatusListenerManager.bindListener(this.securityType, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.securityType, listener);
    }
}
