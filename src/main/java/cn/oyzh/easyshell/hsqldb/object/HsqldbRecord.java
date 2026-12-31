package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordProperty;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hsqldb记录
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbRecord extends DBObject implements DBRecord, ObjectCopier<HsqldbRecord> {

    //public static final String NULL_PROMPT = "(Null)";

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
    private DBColumns<HsqldbColumn> columns;

    /**
     * 记录属性集合
     */
    private HashMap<String, HsqldbRecordProperty> properties = new HashMap<>();

    /**
     * 构造HsqldbRecord实例
     *
     * @param columns 参数
     */
    public HsqldbRecord(DBColumns<HsqldbColumn> columns) {
        this(columns, false);
    }

    /**
     * 构造HsqldbRecord实例
     *
     * @param columns 参数
     */
    public HsqldbRecord(List<HsqldbColumn> columns) {
        this(new DBColumns<>(columns), false);
    }

    /**
     * 构造HsqldbRecord实例
     *
     * @param columns 参数
     * @param readonly 参数
     */
    public HsqldbRecord(List<HsqldbColumn> columns, boolean readonly) {
        this(new DBColumns<>(columns), readonly);
    }

    /**
     * 构造HsqldbRecord实例
     *
     * @param columns 参数
     * @param readonly 参数
     */
    public HsqldbRecord(DBColumns<HsqldbColumn> columns, boolean readonly) {
        this.columns = columns;
        this.readonly = readonly;
    }

    /**
     * 构造记录对象
     *
     * @param columns 字段列表
     * @param record  记录数据
     * @return 记录对象
     */
    public static HsqldbRecord of(List<HsqldbColumn> columns, Map<String, Object> record) {
        return of(columns, record, false);
    }

    /**
     * 构造记录对象
     *
     * @param columns  字段列表
     * @param record   记录数据
     * @param readonly 是否只读
     * @return 记录对象
     */
    public static HsqldbRecord of(List<HsqldbColumn> columns, Map<String, Object> record, boolean readonly) {
        HsqldbRecord result = new HsqldbRecord(columns, readonly);
        for (HsqldbColumn column : columns) {
            Object value = record == null ? null : record.get(column.getName());
            result.putValue(column, value);
        }
        return result;
    }

    /**
     * 获取Columns
     *
     * @return 获取到的Columns
     */
    public DBColumns<HsqldbColumn> getColumns() {
        return this.columns;
    }

    /**
     * 放入值
     *
     * @param column 列
     * @param value 值
     * @return 处理结果
     */
    public HsqldbRecordProperty putValue(String column, Object value) {
        HsqldbColumn dbColumn = this.columns.column(column);
        if (dbColumn == null) {
            dbColumn = new HsqldbColumn(column);
        }
        return this.putValue(dbColumn, value);
    }

    /**
     * 放入值
     *
     * @param column 列
     * @param value 值
     * @return 处理结果
     */
    public HsqldbRecordProperty putValue(HsqldbColumn column, Object value) {
        HsqldbRecordProperty property = this.properties.get(column.getName());
        if (property == null) {
            property = new HsqldbRecordProperty(this, column, value, this.readonly);
            property.changedProperty().addListener((observable, oldValue, newValue) -> this.updateStatus());
            this.properties.put(column.getName(), property);
        } else {
            property.setValue(value);
        }
        return property;
    }

    /**
     * 设置值
     *
     * @param column 列
     * @param value 值
     */
    public void setValue(HsqldbColumn column, Object value) {
        this.putValue(column, value);
    }

    /**
     * 获取值
     *
     * @param column 列
     * @return 获取到的值
     */
    public Object getValue(HsqldbColumn column) {
        DBRecordProperty property = this.getProperty(column.getName());
        return property == null ? null : property.get();
    }

    /**
     * 判断是否包含值
     *
     * @param column 列
     * @return 是否满足条件
     */
    public boolean hasValue(HsqldbColumn column) {
        return this.properties.containsKey(column.getName());
    }

    /**
     * 判断是否为Null
     *
     * @param column 列
     * @return 是否满足条件
     */
    public boolean isNull(HsqldbColumn column) {
        return this.hasValue(column) && this.getValue(column) == null;
    }

    /**
     * 获取值列表
     *
     * @return 获取到的值列表
     */
    public Map<String, Object> getValues() {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Map.Entry<String, HsqldbRecordProperty> entry : this.properties.entrySet()) {
            values.put(entry.getKey(), entry.getValue().get());
        }
        return values;
    }

    /**
     * 获取原始值值列表
     *
     * @return 获取到的原始值值列表
     */
    public Map<String, Object> getOriginalValues() {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Map.Entry<String, HsqldbRecordProperty> entry : this.properties.entrySet()) {
            values.put(entry.getKey(), entry.getValue().getOriginal());
        }
        return values;
    }

    /**
     * 更新
     *
     * @param rowData 行数据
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
        for (HsqldbRecordProperty property : this.properties.values()) {
            if (property.isChanged()) {
                return true;
            }
        }
        return false;
    }

//    @Override
//    public void clearStatus() {
//        try {
//            for (HsqldbRecordProperty property : this.properties.values()) {
//                property.updateOriginal();
//                property.setChanged(false);
//            }
//        } finally {
//            super.clearStatus();
//        }
//    }

    @Override
    public void discard() {
        for (HsqldbRecordProperty property : this.properties.values()) {
            property.discard();
        }
        super.clearStatus();
    }

    @Override
    public void copy(HsqldbRecord record) {
        if (record != null) {
            for (String column : record.columns()) {
                this.putValue(column, record.getValue(column));
            }
        }
    }

    @Override
    public DBRecordData getRecordData() {
        DBRecordData recordData = new DBRecordData();
        for (HsqldbColumn column : this.columns) {
            if (column.isGenerated()) {
                continue;
            }
            HsqldbRecordProperty property = this.properties.get(column.getName());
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

    /**
     * 转换为映射
     *
     * @return 结果字符串
     */
    public Map<String, Object> toMap() {
        return this.getValues();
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
    public HashMap<String, HsqldbRecordProperty> getProperties() {
        return this.properties;
    }

    @Override
    public void destroy() {
        if (this.properties != null) {
            this.columns = null;
            for (HsqldbRecordProperty property : this.properties.values()) {
                property.destroy();
            }
            this.properties.clear();
            this.properties = null;
        }
    }
}
