package cn.oyzh.easyshell.tabs.cockroachdb.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.table.DBTableSpaceComboBox;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import javafx.fxml.FXML;

/**
 * CockroachDB 表选项面板。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBTableOptionsController implements ShellDBTableOptions {

    @FXML
    private DBTableSpaceComboBox tableSpace;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        this.tableSpace.init(target.client());
        this.tableSpace.select(table == null ? null : table.getTableSpace());
    }

    @Override
    public void apply(DBTable table) {
        String value = this.tableSpace.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(value, table.getTableSpace())) {
            table.setTableSpace(value);
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.tableSpace, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.tableSpace, listener);
    }
}
