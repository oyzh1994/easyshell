package cn.oyzh.easyshell.tabs.firebird.view;

import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.view.DBView;

/**
 * Firebird 视图高级特性面板。
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdViewAdvancedController implements ShellDBViewAdvanced {

    @Override
    public void init(ShellViewTarget<?> target, DBView view, boolean newData) {
    }

    @Override
    public void apply(DBView view) {
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
    }
}