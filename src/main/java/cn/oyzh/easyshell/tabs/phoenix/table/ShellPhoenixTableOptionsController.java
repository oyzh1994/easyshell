package cn.oyzh.easyshell.tabs.phoenix.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * Phoenix 表选项面板。
 * <p>
 * 维护 CREATE TABLE 尾部表选项：IMMUTABLE_ROWS、SALT_BUCKETS、DEFAULT_COLUMN_FAMILY、
 * DISABLE_WAL、UPDATE_CACHE_FREQUENCY。Phoenix 不支持表注释，由表设计页隐藏注释页签。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellPhoenixTableOptionsController implements ShellDBTableOptions {

    @FXML
    private FXTextField immutableRows;

    @FXML
    private FXTextField saltBuckets;

    @FXML
    private FXTextField defaultColumnFamily;

    @FXML
    private FXTextField disableWal;

    @FXML
    private FXTextField updateCacheFrequency;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        if (table instanceof PhoenixTable phoenixTable) {
            if (!newData && StringUtil.isNotBlank(phoenixTable.getDefinition())) {
                phoenixTable.loadTableOptions(phoenixTable.getDefinition());
            }
            this.immutableRows.text(StringUtil.blankToDefault(phoenixTable.getImmutableRows(), ""));
            this.saltBuckets.text(StringUtil.blankToDefault(phoenixTable.getSaltBuckets(), ""));
            this.defaultColumnFamily.text(StringUtil.blankToDefault(phoenixTable.getDefaultColumnFamily(), ""));
            this.disableWal.text(StringUtil.blankToDefault(phoenixTable.getDisableWal(), ""));
            this.updateCacheFrequency.text(StringUtil.blankToDefault(phoenixTable.getUpdateCacheFrequency(), ""));
        } else {
            this.immutableRows.text("");
            this.saltBuckets.text("");
            this.defaultColumnFamily.text("");
            this.disableWal.text("");
            this.updateCacheFrequency.text("");
        }
    }

    @Override
    public void apply(DBTable table) {
        if (!(table instanceof PhoenixTable phoenixTable)) {
            return;
        }
        String immutableValue = StringUtil.blankToDefault(this.immutableRows.getTextTrim(), null);
        if (!Objects.equals(immutableValue, phoenixTable.getImmutableRows())) {
            phoenixTable.setImmutableRows(immutableValue);
        }
        String saltValue = StringUtil.blankToDefault(this.saltBuckets.getTextTrim(), null);
        if (!Objects.equals(saltValue, phoenixTable.getSaltBuckets())) {
            phoenixTable.setSaltBuckets(saltValue);
        }
        String familyValue = StringUtil.blankToDefault(this.defaultColumnFamily.getTextTrim(), null);
        if (!Objects.equals(familyValue, phoenixTable.getDefaultColumnFamily())) {
            phoenixTable.setDefaultColumnFamily(familyValue);
        }
        String walValue = StringUtil.blankToDefault(this.disableWal.getTextTrim(), null);
        if (!Objects.equals(walValue, phoenixTable.getDisableWal())) {
            phoenixTable.setDisableWal(walValue);
        }
        String cacheValue = StringUtil.blankToDefault(this.updateCacheFrequency.getTextTrim(), null);
        if (!Objects.equals(cacheValue, phoenixTable.getUpdateCacheFrequency())) {
            phoenixTable.setUpdateCacheFrequency(cacheValue);
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.immutableRows, listener);
        DBStatusListenerManager.bindListener(this.saltBuckets, listener);
        DBStatusListenerManager.bindListener(this.defaultColumnFamily, listener);
        DBStatusListenerManager.bindListener(this.disableWal, listener);
        DBStatusListenerManager.bindListener(this.updateCacheFrequency, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.immutableRows, listener);
        DBStatusListenerManager.unbindListener(this.saltBuckets, listener);
        DBStatusListenerManager.unbindListener(this.defaultColumnFamily, listener);
        DBStatusListenerManager.unbindListener(this.disableWal, listener);
        DBStatusListenerManager.unbindListener(this.updateCacheFrequency, listener);
    }
}
