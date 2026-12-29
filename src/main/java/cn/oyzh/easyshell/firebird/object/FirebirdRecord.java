package cn.oyzh.easyshell.firebird.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordProperty;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 达梦记录
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdRecord extends DBObject implements DBRecord, ObjectCopier<FirebirdRecord> {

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
    private DBColumns<FirebirdColumn> columns;

    /**
     * 构造记录
     *
     * @param columns 字段列表
     */
    public FirebirdRecord(DBColumns<FirebirdColumn> columns) {
        this(columns, false);
    }

    /**
     * 构造记录
     *
     * @param columns 字段列表
     */
    public FirebirdRecord(List<FirebirdColumn> columns) {
        this(new DBColumns<>(columns), false);
    }

    /**
     * 构造记录
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public FirebirdRecord(List<FirebirdColumn> columns, boolean readonly) {
        this(new DBColumns<>(columns), readonly);
    }

    /**
     * 构造记录
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public FirebirdRecord(DBColumns<FirebirdColumn> columns, boolean readonly) {
        this.columns = columns;
        this.readonly = readonly;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public DBColumns<FirebirdColumn> getColumns() {
        return columns;
    }

    /**
     * 记录属性集合
     */
    private HashMap<String, FirebirdRecordProperty> properties = new HashMap<>();

    /**
     * 添加数据
     *
     * @param column 字段名
     * @param value  值
     * @return 数据属性
     */
    public FirebirdRecordProperty putValue(String column, Object value) {
        FirebirdRecordProperty property = (FirebirdRecordProperty) this.getProperty(column);
        if (property == null) {
            FirebirdColumn dbColumn = this.columns == null ? null : this.columns.column(column);
            property = this.putValue(dbColumn == null ? new FirebirdColumn(column) : dbColumn, value);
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
    public FirebirdRecordProperty putValue(FirebirdColumn column, Object value) {
        FirebirdRecordProperty property = (FirebirdRecordProperty) this.getProperty(column.getName());
        if (property == null) {
            property = new FirebirdRecordProperty(this, column, value,
                    this.readonly || column.isGenerated() || column.isAutoIncrement());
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
        for (FirebirdRecordProperty property : this.properties.values()) {
            if (property.isChanged()) {
                return true;
            }
        }
        return false;
    }

//    @Override
//    public void clearStatus() {
//        try {
//            for (FirebirdRecordProperty property : this.properties.values()) {
//                property.updateOriginal();
//                property.setChanged(false);
//            }
//        } finally {
//            super.clearStatus();
//        }
//    }

    @Override
    public void discard() throws Exception {
        for (FirebirdRecordProperty property : this.properties.values()) {
            property.discard();
        }
        super.clearStatus();
    }

    @Override
    public void copy(FirebirdRecord record) {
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
        for (FirebirdColumn column : this.getColumns()) {
            FirebirdRecordProperty property = (FirebirdRecordProperty) this.getProperty(column.getName());
            if (property == null) {
                continue;
            }
            if (column.isGenerated()) {
                continue;
            }
            Object value = property.get();
            // 仅在未赋值时交给数据库生成；显式输入的主键值必须参与 INSERT。
            if (value == null && (column.isAutoIncrement() || column.isDefaultValueSequence())) {
                continue;
            }
            //if (value == null) {
            //    continue;
            //}
            // 时间戳默认值由数据库生成：DATA_DEFAULT 可能回读为 CURRENT_TIMESTAMP（无括号）
            // 或 CURRENT_TIMESTAMP()（带括号），两种都不能当字面量写进 INSERT。
            if (value != null && column.supportTimestamp()
                    && StringUtil.equalsAnyIgnoreCase(value.toString(), "CURRENT_TIMESTAMP()", "CURRENT_TIMESTAMP")) {
                continue;
            }
            recordData.put(property.getColumn(), value);
        }
        return recordData;
    }

//    @Override
//    public DBRecordData getChangedRecordData() {
//        DBRecordData recordData = new DBRecordData();
//        for (FirebirdColumn column : this.getColumns()) {
//            FirebirdRecordProperty property = (FirebirdRecordProperty) this.getProperty(column.getName());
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
        for (Map.Entry<String, FirebirdRecordProperty> value : this.properties.entrySet()) {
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
            for (FirebirdRecordProperty property : this.properties.values()) {
                property.destroy();
            }
            this.properties.clear();
            this.properties = null;
        }
    }
}
