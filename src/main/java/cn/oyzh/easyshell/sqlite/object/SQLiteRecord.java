package cn.oyzh.easyshell.sqlite.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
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
 * SQLite记录
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteRecord extends DBObject implements DBRecord, ObjectCopier<SQLiteRecord> {

    public static final String NULL_PROMPT = "(Null)";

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
    private DBColumns<SQLiteColumn> columns;

    /**
     * 记录属性集合
     */
    private HashMap<String, SQLiteRecordProperty> properties = new HashMap<>();

    /**
     * 构造SQLiteRecord实例
     *
     * @param columns 参数
     */
    public SQLiteRecord(DBColumns<SQLiteColumn> columns) {
        this(columns, false);
    }

    /**
     * 构造SQLiteRecord实例
     *
     * @param columns 参数
     */
    public SQLiteRecord(List<SQLiteColumn> columns) {
        this(new DBColumns<>(columns), false);
    }

    /**
     * 构造SQLiteRecord实例
     *
     * @param columns 参数
     * @param readonly 参数
     */
    public SQLiteRecord(List<SQLiteColumn> columns, boolean readonly) {
        this(new DBColumns<>(columns), readonly);
    }

    /**
     * 构造SQLiteRecord实例
     *
     * @param columns 参数
     * @param readonly 参数
     */
    public SQLiteRecord(DBColumns<SQLiteColumn> columns, boolean readonly) {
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
    public static SQLiteRecord of(List<SQLiteColumn> columns, Map<String, Object> record) {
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
    public static SQLiteRecord of(List<SQLiteColumn> columns, Map<String, Object> record, boolean readonly) {
        SQLiteRecord result = new SQLiteRecord(columns, readonly);
        for (SQLiteColumn column : columns) {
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
    public DBColumns<SQLiteColumn> getColumns() {
        return this.columns;
    }

    /**
     * 放入值
     *
     * @param column 列
     * @param value 值
     * @return 处理结果
     */
    public SQLiteRecordProperty putValue(String column, Object value) {
        SQLiteColumn dbColumn = this.columns.column(column);
        if (dbColumn == null) {
            dbColumn = new SQLiteColumn(column);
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
    public SQLiteRecordProperty putValue(SQLiteColumn column, Object value) {
        SQLiteRecordProperty property = this.properties.get(column.getName());
        if (property == null) {
            property = new SQLiteRecordProperty(this, column, value, this.readonly);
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
    public void setValue(SQLiteColumn column, Object value) {
        this.putValue(column, value);
    }

    /**
     * 获取值
     *
     * @param column 列
     * @return 获取到的值
     */
    public Object getValue(SQLiteColumn column) {
        DBRecordProperty property = this.getProperty(column.getName());
        return property == null ? null : property.get();
    }

    /**
     * 判断是否包含值
     *
     * @param column 列
     * @return 是否满足条件
     */
    public boolean hasValue(SQLiteColumn column) {
        return this.properties.containsKey(column.getName());
    }

    /**
     * 判断是否为Null
     *
     * @param column 列
     * @return 是否满足条件
     */
    public boolean isNull(SQLiteColumn column) {
        return this.hasValue(column) && this.getValue(column) == null;
    }

    /**
     * 获取值列表
     *
     * @return 获取到的值列表
     */
    public Map<String, Object> getValues() {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Map.Entry<String, SQLiteRecordProperty> entry : this.properties.entrySet()) {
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
        for (Map.Entry<String, SQLiteRecordProperty> entry : this.properties.entrySet()) {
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
        for (SQLiteRecordProperty property : this.properties.values()) {
            if (property.isChanged()) {
                return true;
            }
        }
        return false;
    }

//    @Override
//    public void clearStatus() {
//        try {
//            for (SQLiteRecordProperty property : this.properties.values()) {
//                property.updateOriginal();
//                property.setChanged(false);
//            }
//        } finally {
//            super.clearStatus();
//        }
//    }

    @Override
    public void discard() {
        for (SQLiteRecordProperty property : this.properties.values()) {
            property.discard();
        }
        super.clearStatus();
    }

    @Override
    public void copy(SQLiteRecord record) {
        if (record != null) {
            for (String column : record.columns()) {
                this.putValue(column, record.getValue(column));
            }
        }
    }

    @Override
    public DBRecordData getRecordData() {
        DBRecordData recordData = new DBRecordData();
        for (SQLiteColumn column : this.columns) {
            if (column.isGenerated()) {
                continue;
            }
            SQLiteRecordProperty property = this.properties.get(column.getName());
            if (property == null) {
                continue;
            }
            Object value = property.get();
            if (column.isAutoIncrement() && value == null) {
                continue;
            }
            // DEFAULT CURRENT_TIMESTAMP / DEFAULT (datetime('now')) 等表达式不能作为绑定参数写成字面量，
            // 省略该列交给 SQLite 按列默认值求值（与其它方言记录类的处理保持一致）。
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
    public HashMap<String, SQLiteRecordProperty> getProperties() {
        return this.properties;
    }

    @Override
    public void destroy() {
        if (this.properties != null) {
            this.columns = null;
            for (SQLiteRecordProperty property : this.properties.values()) {
                property.destroy();
            }
            this.properties.clear();
            this.properties = null;
        }
    }
}
