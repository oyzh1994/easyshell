package cn.oyzh.easyshell.tabs.dameng.view;

import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import javafx.fxml.FXML;

/**
 * 达梦视图高级特性面板（只读模式）
 * <p>
 * 达梦不支持 Oracle 的 BEQUEATH 子句，因此只保留 WITH READ ONLY 对应的只读选项。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellDamengViewAdvancedController implements ShellDBViewAdvanced {

    /**
     * 只读模式
     */
    @FXML
    private FXCheckBox readonly;

    @Override
    public void init(ShellViewTarget<?> target, DBView view, boolean newData) {
        if (newData || view == null) {
            return;
        }
        this.readonly.setSelected(!view.isUpdatable());
    }

    @Override
    public void apply(DBView view) {
        view.setUpdatable(!this.readonly.isSelected());
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.readonly, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.readonly, listener);
    }
}
