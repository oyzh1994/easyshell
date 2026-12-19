package cn.oyzh.easyshell.tabs.access.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.object.AccessTable;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * Access 表选项面板。
 * <p>
 * Access/Jet 表级属性只有「说明（Description）」适合编辑并持久化：它保存在表属性 Description 中，
 * 不会影响 UCanAccess 的数据写入；ValidationRule 等 DDL 类型属性经实测会导致 UCanAccess 后续写行失败，
 * 且 UCanAccess 本身不校验，故不开放。CHECK 约束已确认不落库，检查页签隐藏。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessTableOptionsController implements ShellDBTableOptions {

    @FXML
    private FXTextArea description;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        String value = table instanceof AccessTable accessTable ? accessTable.getDescription() : null;
        this.description.text(StringUtil.blankToDefault(value, ""));
    }

    @Override
    public void apply(DBTable table) {
        if (table instanceof AccessTable accessTable) {
            String value = StringUtil.blankToDefault(this.description.getTextTrim(), null);
            if (!Objects.equals(value, accessTable.getDescription())) {
                accessTable.setDescription(value);
            }
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.description, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.description, listener);
    }
}
