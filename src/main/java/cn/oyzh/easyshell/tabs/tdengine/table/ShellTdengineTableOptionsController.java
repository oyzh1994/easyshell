package cn.oyzh.easyshell.tabs.tdengine.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * TDengine 表选项面板。
 * <p>
 * 新建表时可选择普通表或超级表；已有表只读展示表类型与所属超级表，TDengine 不支持表重命名。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineTableOptionsController implements ShellDBTableOptions {

    @FXML
    private FXComboBox<String> tableType;

    @FXML
    private FXTextField stableName;

    /**
     * 是否新建表
     */
    private boolean newData;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        this.newData = newData;
        String normalText = I18nResourceBundle.i18nString("shell.tdengine.normalTable");
        String stableText = I18nResourceBundle.i18nString("shell.tdengine.stable");
        this.tableType.getItems().setAll(normalText, stableText);
        this.stableName.setEditable(false);
        if (table instanceof TdengineTable tdengine) {
            if (!newData) {
                this.tableType.setDisable(true);
                this.tableType.setValue(tdengine.isStable() ? stableText : normalText);
                this.stableName.setText(StringUtil.blankToDefault(tdengine.getStableName(), ""));
            } else {
                this.tableType.setDisable(false);
                this.tableType.setValue(tdengine.isStable() ? stableText : normalText);
                this.stableName.clear();
            }
        } else {
            this.tableType.setDisable(false);
            this.tableType.setValue(normalText);
            this.stableName.clear();
        }
        this.tableType.setPromptText(null);
    }

    @Override
    public void apply(DBTable table) {
        if (!(table instanceof TdengineTable tdengine)) {
            return;
        }
        if (!this.newData && tdengine.isChild()) {
            return;
        }
        String stableText = I18nResourceBundle.i18nString("shell.tdengine.stable");
        boolean stable = Objects.equals(this.tableType.getValue(), stableText);
        String type = stable ? TdengineTable.TYPE_STABLE : TdengineTable.TYPE_NORMAL;
        if (!Objects.equals(type, tdengine.getType())) {
            tdengine.setType(type);
            tdengine.setChanged(true);
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.tableType, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.tableType, listener);
    }
}
