package cn.oyzh.easyshell.jdbc.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDefaultValueUtil;
import cn.oyzh.fx.db.column.DBColumn;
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
 * 通用 JDBC 记录。
 * <p>
 * 记录只承载“列 + 值 + 编辑状态”，不绑定任何具体数据库类型，
 * 字段元数据全部来自 JDBC {@code ResultSetMetaData}/{@code DatabaseMetaData}。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class JdbcRecord extends DBObject implements DBRecord, ObjectCopier<JdbcRecord> {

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
    private HashMap<String, JdbcRecordProperty> properties = new HashMap<>();

    /**
     * 构造JdbcRecord实例
     *
     * @param columns 字段列表
     */
    public JdbcRecord(List<DBColumn> columns) {
        this(new DBColumns<>(columns), false);
    }

    /**
     * 构造JdbcRecord实例
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public JdbcRecord(DBColumns<DBColumn> columns, boolean readonly) {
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
    public static JdbcRecord of(List<DBColumn> columns, Map<String, Object> record, boolean readonly) {
        JdbcRecord result = new JdbcRecord(DBColumns.of(columns), readonly);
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
    public JdbcRecordProperty putValue(String column, Object value) {
        DBColumn dbColumn = this.columns == null ? null : this.columns.column(column);
        if (dbColumn == null) {
            dbColumn = new JdbcColumn();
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
    public JdbcRecordProperty putValue(DBColumn column, Object value) {
        JdbcRecordProperty property = this.properties.get(column.getName());
        if (property == null) {
            property = new JdbcRecordProperty(this, column, value, this.readonly);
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
        for (Map.Entry<String, JdbcRecordProperty> entry : this.properties.entrySet()) {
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
            JdbcRecordProperty property = this.properties.get(column.getName());
            if (property == null) {
                continue;
            }
            Object value = property.get();
            if (value == null && (column.isAutoIncrement()
                    || ShellJdbcDefaultValueUtil.isNextval(column.getDefaultValue()))) {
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
        for (JdbcRecordProperty property : this.properties.values()) {
            if (property.isChanged()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void discard() {
        for (JdbcRecordProperty property : this.properties.values()) {
            property.discard();
        }
        super.clearStatus();
    }

    @Override
    public void copy(JdbcRecord record) {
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
    public HashMap<String, JdbcRecordProperty> getProperties() {
        return this.properties;
    }

    @Override
    public void destroy() {
        if (this.properties != null) {
            this.columns = null;
            for (JdbcRecordProperty property : this.properties.values()) {
                property.destroy();
            }
            this.properties.clear();
            this.properties = null;
        }
    }
}
