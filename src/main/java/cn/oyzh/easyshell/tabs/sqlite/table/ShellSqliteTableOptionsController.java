package cn.oyzh.easyshell.tabs.sqlite.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import javafx.fxml.FXML;

/**
 * SQLite 表选项面板。SQLite 原「表级约束」页签并入此处。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellSqliteTableOptionsController implements ShellDBTableOptions {

    @FXML
    private FXCheckBox withoutRowid;

    @FXML
    private FXCheckBox strict;

    @FXML
    private FXTextArea constraints;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        if (table instanceof SQLiteTable sqlite) {
            this.withoutRowid.setSelected(sqlite.isWithoutRowid());
            this.strict.setSelected(sqlite.isStrict());
            this.constraints.text(StringUtil.blankToDefault(sqlite.getConstraints(), ""));
        }
    }

    @Override
    public void apply(DBTable table) {
        if (table instanceof SQLiteTable sqlite) {
            sqlite.setWithoutRowid(this.withoutRowid.isSelected());
            sqlite.setStrict(this.strict.isSelected());
            sqlite.setConstraints(this.constraints.getTextTrim());
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.withoutRowid, listener);
        DBStatusListenerManager.bindListener(this.strict, listener);
        DBStatusListenerManager.bindListener(this.constraints, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.withoutRowid, listener);
        DBStatusListenerManager.unbindListener(this.strict, listener);
        DBStatusListenerManager.unbindListener(this.constraints, listener);
    }
}
