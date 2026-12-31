package cn.oyzh.easyshell.questdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnBase;

import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * QuestDB 记录。
 * <p>
 * 记录只承载“列 + 值 + 编辑状态”，由 QuestDB 原生客户端读写。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbRecord extends DBObject implements DBRecord, ObjectCopier<QuestdbRecord> {

    /**
     * 是否只读
     */
    private final boolean readonly;

    /**
     * 是否可编辑
     */
    private boolean editable;

    /**
     * 字段列表
     */
    private DBColumns<DBColumn> columns;

    /**
     * 记录属性集合
     */
    private HashMap<String, QuestdbRecordProperty> properties = new HashMap<>();

    /**
     * 构造QuestdbRecord实例
     *
     * @param columns 字段列表
     */
    public QuestdbRecord(List<DBColumn> columns) {
        this(new DBColumns<>(columns), false);
    }

    /**
     * 构造QuestdbRecord实例
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public QuestdbRecord(DBColumns<DBColumn> columns, boolean readonly) {
        this.columns = columns;
        this.readonly = readonly;
    }

    /**
     * 构造记录对象
     *
     * @param columns  字段列表
     * @param record   记录数据
     * @param readonly 是否只读
     * @return 记录对象
     */
    public static QuestdbRecord of(List<DBColumn> columns, Map<String, Object> record, boolean readonly) {
        QuestdbRecord result = new QuestdbRecord(DBColumns.of(columns), readonly);
        for (DBColumn column : columns) {
            Object value = record == null ? null : record.get(column.getName());
            result.putValue(column, value);
        }
        return result;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public DBColumns<DBColumn> getColumns() {
        return this.columns;
    }

    /**
     * 放入值
     *
     * @param column 列
     * @param value  值
     * @return 记录属性
     */
    public QuestdbRecordProperty putValue(String column, Object value) {
        DBColumn dbColumn = this.columns == null ? null : this.columns.column(column);
        if (dbColumn == null) {
            dbColumn = new DBColumnBase(DBDialect.QUESTDB);
            dbColumn.setName(column);
        }
        return this.putValue(dbColumn, value);
    }

    /**
     * 放入值
     *
     * @param column 列
     * @param value  值
     * @return 记录属性
     */
    public QuestdbRecordProperty putValue(DBColumn column, Object value) {
        // 指定时间戳列不能为 NULL，新增记录未填该列时默认使用当前时间
        if (value == null && column instanceof QuestdbColumn questdbColumn && questdbColumn.isDesignated()) {
            value = new Date();
        }
        QuestdbRecordProperty property = this.properties.get(column.getName());
        if (property == null) {
            property = new QuestdbRecordProperty(this, column, value, this.readonly);
            property.changedProperty().addListener((observable, oldValue, newValue) -> this.setChanged(true));
            this.properties.put(column.getName(), property);
        } else {
            property.setValue(value);
        }
        return property;
    }

    /**
     * 获取值列表
     *
     * @return 值列表
     */
    public Map<String, Object> getValues() {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Map.Entry<String, QuestdbRecordProperty> entry : this.properties.entrySet()) {
            values.put(entry.getKey(), entry.getValue().get());
        }
        return values;
    }

    @Override
    public DBRecordData getRecordData() {
        DBRecordData recordData = new DBRecordData();
        for (DBColumn column : this.columns) {
            if (column.isGenerated()) {
                continue;
            }
            QuestdbRecordProperty property = this.properties.get(column.getName());
            if (property == null) {
                continue;
            }
            Object value = property.get();
            if (column.isAutoIncrement() && value == null) {
                continue;
            }
            if (ShellRecordUtil.isUnresolvedDefaultExpression(column, value)) {
                continue;
            }
            recordData.put(column, value);
        }
        return recordData;
    }

    @Override
    public boolean isChanged() {
        if (super.isChanged()) {
            return true;
        }
        for (QuestdbRecordProperty property : this.properties.values()) {
            if (property.isChanged()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void discard() {
        for (QuestdbRecordProperty property : this.properties.values()) {
            property.discard();
        }
        super.clearStatus();
    }

    @Override
    public void copy(QuestdbRecord record) {
        if (record != null) {
            for (String column : record.columns()) {
                this.putValue(column, record.getValue(column));
            }
        }
    }

    @Override
    public boolean isEditable() {
        return this.editable;
    }

    @Override
    public void setEditable(boolean editable) {
        this.editable = editable;
    }

    @Override
    public HashMap<String, QuestdbRecordProperty> getProperties() {
        return this.properties;
    }

    @Override
    public void destroy() {
        if (this.properties != null) {
            this.columns = null;
            for (QuestdbRecordProperty property : this.properties.values()) {
                property.destroy();
            }
            this.properties.clear();
            this.properties = null;
        }
    }
}
