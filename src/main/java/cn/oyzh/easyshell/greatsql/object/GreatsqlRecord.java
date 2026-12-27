package cn.oyzh.easyshell.greatsql.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordProperty;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * GreatSQL记录
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class GreatsqlRecord extends DBObject implements DBRecord, ObjectCopier<GreatsqlRecord> {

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
    private DBColumns<GreatsqlColumn> columns;

    /**
     * 构造记录
     *
     * @param columns 字段列表
     */
    public GreatsqlRecord(DBColumns<GreatsqlColumn> columns) {
        this(columns, false);
    }

    /**
     * 构造记录
     *
     * @param columns 字段列表
     */
    public GreatsqlRecord(List<GreatsqlColumn> columns) {
        this(new DBColumns<>(columns), false);
    }

    /**
     * 构造记录
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public GreatsqlRecord(List<GreatsqlColumn> columns, boolean readonly) {
        this(new DBColumns<>(columns), readonly);
    }

    /**
     * 构造记录
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public GreatsqlRecord(DBColumns<GreatsqlColumn> columns, boolean readonly) {
        this.columns = columns;
        this.readonly = readonly;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public DBColumns<GreatsqlColumn> getColumns() {
        return columns;
    }

    /**
     * 记录属性集合
     */
    private HashMap<String, GreatsqlRecordProperty> properties = new HashMap<>();

    /**
     * 添加数据
     *
     * @param column 字段名
     * @param value  值
     * @return 数据属性
     */
    public GreatsqlRecordProperty putValue(String column, Object value) {
        GreatsqlRecordProperty property = (GreatsqlRecordProperty) this.getProperty(column);
        if (property == null) {
            GreatsqlColumn dbColumn = this.columns == null ? null : this.columns.column(column);
            property = putValue(dbColumn == null ? new GreatsqlColumn(column) : dbColumn, value);
        } else {
            property.setValue(value);
        }
        return property;
    }

    /**
     * 添加数据
     *
     * @param column 字段
     * @param value  值
     * @return 数据属性
     */
    public GreatsqlRecordProperty putValue(GreatsqlColumn column, Object value) {
        GreatsqlRecordProperty property = (GreatsqlRecordProperty) this.getProperty(column.getName());
        if (property == null) {
            property = new GreatsqlRecordProperty(this, column, value, this.readonly || column.isGenerated());
            property.changedProperty().addListener((observable, oldValue, newValue) -> this.updateStatus());
            this.properties.put(column.getName(), property);
        } else {
            property.setValue(value);
        }
        return property;
    }

    /**
     * 更新数据
     *
     * @param rowData 新数据
     */
    public void update(Map<String, Object> rowData) {
        if (rowData != null) {
            for (Map.Entry<String, Object> entry : rowData.entrySet()) {
                this.putValue(entry.getKey(), entry.getValue());
            }
        }
    }

    @Override
    public boolean isChanged() {
        if (super.isChanged()) {
            return true;
        }
        for (GreatsqlRecordProperty property : this.properties.values()) {
            if (property.isChanged()) {
                return true;
            }
        }
        return false;
    }

//    @Override
//    public void clearStatus() {
//        try {
//            for (GreatsqlRecordProperty property : this.properties.values()) {
//                property.updateOriginal();
//                property.setChanged(false);
//            }
//        } finally {
//            super.clearStatus();
//        }
//    }

    @Override
    public void discard() throws Exception {
        for (GreatsqlRecordProperty property : this.properties.values()) {
            property.discard();
        }
        super.clearStatus();
    }

    @Override
    public void copy(GreatsqlRecord record) {
        if (record != null) {
            for (String column : record.columns()) {
                Object value = record.getValue(column);
                if (value != null) {
                    this.putValue(column, value);
                }
            }
        }
    }

    @Override
    public DBRecordData getRecordData() {
        DBRecordData recordData = new DBRecordData();
        for (GreatsqlColumn column : this.getColumns()) {
            GreatsqlRecordProperty property = (GreatsqlRecordProperty) this.getProperty(column.getName());
            if (property == null) {
                continue;
            }
            if (column.isGenerated()) {
                continue;
            }
            Object value = property.get();
            // 仅在未赋值时交给数据库生成；用户显式输入的主键值必须参与 INSERT。
            // 与 H2/SQLite/PostgreSQL 保持一致，不能在记录层静默丢弃显式值。
            if (value == null && (column.isAutoIncrement() || column.isDefaultValueSequence())) {
                continue;
            }
            //if (value == null) {
            //    continue;
            //}
            // 时间戳默认表达式由数据库生成，避免作为普通字符串写入。
            if (value != null && column.supportTimestamp() && StringUtil.equalsIgnoreCase(value.toString(), "CURRENT_TIMESTAMP")) {
                continue;
            }
            recordData.put(property.getColumn(), value);
        }
        return recordData;
    }

//    @Override
//    public DBRecordData getChangedRecordData() {
//        DBRecordData recordData = new DBRecordData();
//        for (GreatsqlColumn column : this.getColumns()) {
//            GreatsqlRecordProperty property = (GreatsqlRecordProperty) this.getProperty(column.getName());
//            if (property != null && !column.isGenerated() && property.isChanged()) {
//                recordData.put(property.getColumn(), property.get());
//            }
//        }
//        return recordData;
//    }

    /**
     * 转换为map集合
     *
     * @return map集合
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        for (Map.Entry<String, GreatsqlRecordProperty> value : this.properties.entrySet()) {
            map.put(value.getKey(), value.getValue().get());
        }
        return map;
    }

    @Override
    public boolean isEditable() {
        return editable;
    }

    @Override
    public void setEditable(boolean editable) {
        this.editable = editable;
    }

    @Override
    public HashMap<String, ? extends DBRecordProperty> getProperties() {
        return this.properties;
    }

    @Override
    public void destroy() {
        if (this.properties != null) {
            this.columns = null;
            for (GreatsqlRecordProperty property : this.properties.values()) {
                property.destroy();
            }
            this.properties.clear();
            this.properties = null;
        }
    }
}
