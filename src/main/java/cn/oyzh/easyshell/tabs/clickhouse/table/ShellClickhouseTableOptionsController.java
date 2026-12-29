package cn.oyzh.easyshell.tabs.clickhouse.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * ClickHouse 表选项面板。
 * <p>
 * MergeTree 风格属性：ENGINE、ORDER BY、PARTITION BY、PRIMARY KEY、SAMPLE BY、TTL、SETTINGS。
 * 表注释由统一的注释页签维护，此处不重复提供输入。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseTableOptionsController implements ShellDBTableOptions {

    @FXML
    private FXTextField engine;

    @FXML
    private FXTextField orderBy;

    @FXML
    private FXTextField partitionBy;

    @FXML
    private FXTextField primaryKey;

    @FXML
    private FXTextField sampleBy;

    @FXML
    private FXTextField ttl;

    @FXML
    private FXTextField settings;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        // ENGINE、ORDER BY、PARTITION BY、PRIMARY KEY、SAMPLE BY 创建后不可在线修改，已有表只读展示
        this.engine.setEditable(newData);
        this.orderBy.setEditable(newData);
        this.partitionBy.setEditable(newData);
        this.primaryKey.setEditable(newData);
        this.sampleBy.setEditable(newData);
        if (table instanceof ClickhouseTable clickhouse && !newData) {
            this.engine.text(StringUtil.blankToDefault(clickhouse.getEngine(), "MergeTree"));
            this.orderBy.text(StringUtil.blankToDefault(clickhouse.getOrderBy(), ""));
            this.partitionBy.text(StringUtil.blankToDefault(clickhouse.getPartitionBy(), ""));
            this.primaryKey.text(StringUtil.blankToDefault(clickhouse.getPrimaryKeyExpression(), ""));
            this.sampleBy.text(StringUtil.blankToDefault(clickhouse.getSampleBy(), ""));
            this.ttl.text(StringUtil.blankToDefault(clickhouse.getTtl(), ""));
            this.settings.text(StringUtil.blankToDefault(clickhouse.getSettings(), ""));
        } else {
            this.engine.text("MergeTree");
            this.orderBy.text("");
            this.partitionBy.text("");
            this.primaryKey.text("");
            this.sampleBy.text("");
            this.ttl.text("");
            this.settings.text("");
        }
    }

    @Override
    public void apply(DBTable table) {
        if (!(table instanceof ClickhouseTable clickhouse)) {
            return;
        }
        String engineValue = StringUtil.blankToDefault(this.engine.getTextTrim(), "MergeTree");
        if (!Objects.equals(engineValue, clickhouse.getEngine())) {
            clickhouse.setEngine(engineValue);
        }
        String orderValue = StringUtil.blankToDefault(this.orderBy.getTextTrim(), null);
        if (!Objects.equals(orderValue, clickhouse.getOrderBy())) {
            clickhouse.setOrderBy(orderValue);
        }
        String partitionValue = StringUtil.blankToDefault(this.partitionBy.getTextTrim(), null);
        if (!Objects.equals(partitionValue, clickhouse.getPartitionBy())) {
            clickhouse.setPartitionBy(partitionValue);
        }
        String primaryValue = StringUtil.blankToDefault(this.primaryKey.getTextTrim(), null);
        if (!Objects.equals(primaryValue, clickhouse.getPrimaryKeyExpression())) {
            clickhouse.setPrimaryKeyExpression(primaryValue);
        }
        String sampleValue = StringUtil.blankToDefault(this.sampleBy.getTextTrim(), null);
        if (!Objects.equals(sampleValue, clickhouse.getSampleBy())) {
            clickhouse.setSampleBy(sampleValue);
        }
        String ttlValue = StringUtil.blankToDefault(this.ttl.getTextTrim(), null);
        if (!Objects.equals(ttlValue, clickhouse.getTtl())) {
            clickhouse.setTtl(ttlValue);
        }
        String settingsValue = StringUtil.blankToDefault(this.settings.getTextTrim(), null);
        if (!Objects.equals(settingsValue, clickhouse.getSettings())) {
            clickhouse.setSettings(settingsValue);
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.engine, listener);
        DBStatusListenerManager.bindListener(this.orderBy, listener);
        DBStatusListenerManager.bindListener(this.partitionBy, listener);
        DBStatusListenerManager.bindListener(this.primaryKey, listener);
        DBStatusListenerManager.bindListener(this.sampleBy, listener);
        DBStatusListenerManager.bindListener(this.ttl, listener);
        DBStatusListenerManager.bindListener(this.settings, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.engine, listener);
        DBStatusListenerManager.unbindListener(this.orderBy, listener);
        DBStatusListenerManager.unbindListener(this.partitionBy, listener);
        DBStatusListenerManager.unbindListener(this.primaryKey, listener);
        DBStatusListenerManager.unbindListener(this.sampleBy, listener);
        DBStatusListenerManager.unbindListener(this.ttl, listener);
        DBStatusListenerManager.unbindListener(this.settings, listener);
    }
}