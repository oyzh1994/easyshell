package cn.oyzh.easyshell.tabs.h2.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import javafx.fxml.FXML;

/**
 * H2 表选项面板。H2 原「表级约束」页签并入此处。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellH2TableOptionsController implements ShellDBTableOptions {

    @FXML
    private FXTextArea constraints;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        String value = table instanceof H2Table h2 ? h2.getConstraints() : null;
        this.constraints.text(StringUtil.blankToDefault(value, ""));
    }

    @Override
    public void apply(DBTable table) {
        if (table instanceof H2Table h2) {
            h2.setConstraints(this.constraints.getTextTrim());
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.constraints, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.constraints, listener);
    }
}
