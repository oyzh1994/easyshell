package cn.oyzh.easyshell.trino.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.object.DBObject;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Trino 记录。
 * <p>
 * Trino 默认（非 ACID 事务表）不支持行级 UPDATE/DELETE，记录页按 append-only 处理：
 * 已存在的记录只读，新增记录可编辑并通过 {@code INSERT INTO ... VALUES} 写入。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class TrinoRecord extends DBObject implements DBRecord, ObjectCopier<TrinoRecord> {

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
    private HashMap<String, TrinoRecordProperty> properties = new HashMap<>();

    /**
     * 构造TrinoRecord实例
     *
     * @param columns 字段列表
     */
    public TrinoRecord(List<DBColumn> columns) {
        this(new DBColumns<>(columns), false);
    }

    /**
     * 构造TrinoRecord实例
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public TrinoRecord(DBColumns<DBColumn> columns, boolean readonly) {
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
    public static TrinoRecord of(List<DBColumn> columns, Map<String, Object> record, boolean readonly) {
        TrinoRecord result = new TrinoRecord(DBColumns.of(columns), readonly);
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
    public TrinoRecordProperty putValue(String column, Object value) {
        DBColumn dbColumn = this.columns == null ? null : this.columns.column(column);
        if (dbColumn == null) {
            dbColumn = new DBColumnBase(DBDialect.TRINO);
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
    public TrinoRecordProperty putValue(DBColumn column, Object value) {
        TrinoRecordProperty property = this.properties.get(column.getName());
        if (property == null) {
            property = new TrinoRecordProperty(this, column, value, this.readonly);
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
        for (Map.Entry<String, TrinoRecordProperty> entry : this.properties.entrySet()) {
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
            TrinoRecordProperty property = this.properties.get(column.getName());
            if (property == null) {
                continue;
            }
            Object value = property.get();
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
        for (TrinoRecordProperty property : this.properties.values()) {
            if (property.isChanged()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void discard() {
        for (TrinoRecordProperty property : this.properties.values()) {
            property.discard();
        }
        super.clearStatus();
    }

    @Override
    public void clearStatus() {
        DBRecord.super.clearStatus();
        if (this.properties != null) {
            for (TrinoRecordProperty property : this.properties.values()) {
                property.lock();
            }
        }
        this.editable = false;
    }

    @Override
    public void copy(TrinoRecord record) {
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
        this.editable = editable && this.isCreated();
    }

    @Override
    public HashMap<String, TrinoRecordProperty> getProperties() {
        return this.properties;
    }

    @Override
    public void destroy() {
        if (this.properties != null) {
            this.columns = null;
            for (TrinoRecordProperty property : this.properties.values()) {
                property.destroy();
            }
            this.properties.clear();
            this.properties = null;
        }
    }
}
