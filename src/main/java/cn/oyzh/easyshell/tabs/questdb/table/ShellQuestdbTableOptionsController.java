package cn.oyzh.easyshell.tabs.questdb.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.questdb.generator.QuestdbDdlUtil;
import cn.oyzh.easyshell.questdb.object.QuestdbTable;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * QuestDB 表选项面板。
 * <p>
 * 对应建表语句尾部的时序子句：指定时间戳列、分区方式、TTL、WAL 与 DEDUP UPSERT KEYS。
 * 指定时间戳列、分区方式与去重属于建表期属性，在线修改由客户端明确拒绝；WAL 开关经 SET TYPE 在线切换。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbTableOptionsController implements ShellDBTableOptions {

    @FXML
    private FXTextField designatedTimestamp;

    @FXML
    private FXComboBox<String> partitionBy;

    @FXML
    private FXTextField ttlValue;

    @FXML
    private FXComboBox<String> ttlUnit;

    @FXML
    private FXCheckBox walEnabled;

    @FXML
    private FXCheckBox dedup;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        this.partitionBy.setItem(QuestdbDdlUtil.PARTITION_BY);
        this.ttlUnit.setItem(QuestdbDdlUtil.TTL_UNITS);
        if (table instanceof QuestdbTable questdbTable) {
            this.designatedTimestamp.text(StringUtil.blankToDefault(questdbTable.getDesignatedTimestamp(), ""));
            this.partitionBy.setValue(QuestdbDdlUtil.normalizePartitionBy(questdbTable.getPartitionBy()));
            Long ttl = questdbTable.getTtlValue();
            this.ttlValue.text(ttl == null || ttl <= 0 ? "" : String.valueOf(ttl));
            String ttlUnit = StringUtil.isBlank(questdbTable.getTtlUnit()) ? null
                    : QuestdbDdlUtil.normalizeTtlUnit(questdbTable.getTtlUnit());
            this.ttlUnit.setValue(ttlUnit == null ? "" : ttlUnit);
            this.walEnabled.setSelected(questdbTable.isWalEnabled());
            this.dedup.setSelected(questdbTable.isDedup());
        }
    }

    @Override
    public void apply(DBTable table) {
        if (table instanceof QuestdbTable questdbTable) {
            String designated = StringUtil.blankToDefault(this.designatedTimestamp.getTextTrim(), null);
            if (!Objects.equals(designated, questdbTable.getDesignatedTimestamp())) {
                questdbTable.setDesignatedTimestamp(designated);
            }
            String partition = this.partitionBy.getValue();
            if (StringUtil.isNotBlank(partition)
                    && !StringUtil.equalsIgnoreCase(partition, questdbTable.getPartitionBy())) {
                questdbTable.setPartitionBy(partition);
            }
            String ttlText = this.ttlValue.getTextTrim();
            Long ttl = null;
            if (StringUtil.isNotBlank(ttlText)) {
                try {
                    ttl = Long.parseLong(ttlText);
                } catch (NumberFormatException ignored) {
                    ttl = null;
                }
            }
            if (!Objects.equals(ttl, questdbTable.getTtlValue())) {
                questdbTable.setTtlValue(ttl);
            }
            String unit = this.ttlUnit.getValue();
            if (StringUtil.isNotBlank(unit) && !StringUtil.equalsIgnoreCase(unit, questdbTable.getTtlUnit())) {
                questdbTable.setTtlUnit(unit);
            }
            if (this.walEnabled.isSelected() != questdbTable.isWalEnabled()) {
                questdbTable.setWalEnabled(this.walEnabled.isSelected());
            }
            if (this.dedup.isSelected() != questdbTable.isDedup()) {
                questdbTable.setDedup(this.dedup.isSelected());
            }
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.designatedTimestamp, listener);
        DBStatusListenerManager.bindListener(this.partitionBy, listener);
        DBStatusListenerManager.bindListener(this.ttlValue, listener);
        DBStatusListenerManager.bindListener(this.ttlUnit, listener);
        DBStatusListenerManager.bindListener(this.walEnabled, listener);
        DBStatusListenerManager.bindListener(this.dedup, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.designatedTimestamp, listener);
        DBStatusListenerManager.unbindListener(this.partitionBy, listener);
        DBStatusListenerManager.unbindListener(this.ttlValue, listener);
        DBStatusListenerManager.unbindListener(this.ttlUnit, listener);
        DBStatusListenerManager.unbindListener(this.walEnabled, listener);
        DBStatusListenerManager.unbindListener(this.dedup, listener);
    }
}
