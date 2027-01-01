package cn.oyzh.easyshell.tabs.hive.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * Hive 表选项面板。
 * <p>
 * 维护 Hive 表级选项：外部表（EXTERNAL）、存储格式（STORED AS）、存储位置（LOCATION）与表属性（TBLPROPERTIES）。
 * 表注释由统一的注释页签维护，此处不重复提供输入。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveTableOptionsController implements ShellDBTableOptions {

    @FXML
    private FXCheckBox external;

    @FXML
    private FXTextField storedAs;

    @FXML
    private FXTextField storageLocation;

    @FXML
    private FXTextField tblProperties;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        this.external.editable(newData);
        if (table instanceof HiveTable hive && !newData) {
            this.external.selected(hive.isExternal());
            this.storedAs.text(StringUtil.blankToDefault(hive.getStoredAs(), ""));
            this.storageLocation.text(StringUtil.blankToDefault(hive.getLocation(), ""));
            this.tblProperties.text(StringUtil.blankToDefault(hive.getTblProperties(), ""));
        } else {
            this.external.selected(false);
            this.storedAs.text("TEXTFILE");
            this.storageLocation.text("");
            this.tblProperties.text("");
        }
    }

    @Override
    public void apply(DBTable table) {
        if (!(table instanceof HiveTable hive)) {
            return;
        }
        boolean externalValue = this.external.isSelected();
        if (externalValue != hive.isExternal()) {
            hive.setExternal(externalValue);
        }
        String storedAsValue = StringUtil.blankToDefault(this.storedAs.getTextTrim(), null);
        if (!Objects.equals(storedAsValue, hive.getStoredAs())) {
            hive.setStoredAs(storedAsValue);
        }
        String locationValue = StringUtil.blankToDefault(this.storageLocation.getTextTrim(), null);
        if (!Objects.equals(locationValue, hive.getLocation())) {
            hive.setLocation(locationValue);
        }
        String propertiesValue = StringUtil.blankToDefault(this.tblProperties.getTextTrim(), null);
        if (!Objects.equals(propertiesValue, hive.getTblProperties())) {
            hive.setTblProperties(propertiesValue);
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.external, listener);
        DBStatusListenerManager.bindListener(this.storedAs, listener);
        DBStatusListenerManager.bindListener(this.storageLocation, listener);
        DBStatusListenerManager.bindListener(this.tblProperties, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.external, listener);
        DBStatusListenerManager.unbindListener(this.storedAs, listener);
        DBStatusListenerManager.unbindListener(this.storageLocation, listener);
        DBStatusListenerManager.unbindListener(this.tblProperties, listener);
    }
}
