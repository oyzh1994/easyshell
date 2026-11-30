package cn.oyzh.easyshell.sqlserver.record;


import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumns;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerDataUtil;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordProperty;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SqlServer记录
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerRecord extends DBObject implements DBRecord, ObjectCopier<SqlServerRecord> {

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
    private SqlServerColumns columns;

    /**
     * 构造记录
     *
     * @param columns 字段列表
     */
    public SqlServerRecord(SqlServerColumns columns) {
        this(columns, false);
    }

    /**
     * 构造记录
     *
     * @param columns 字段列表
     */
    public SqlServerRecord(List<SqlServerColumn> columns) {
        this(new SqlServerColumns(columns), false);
    }

    /**
     * 构造记录
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public SqlServerRecord(List<SqlServerColumn> columns, boolean readonly) {
        this(new SqlServerColumns(columns), readonly);
    }

    /**
     * 构造记录
     *
     * @param columns  字段列表
     * @param readonly 是否只读
     */
    public SqlServerRecord(SqlServerColumns columns, boolean readonly) {
        this.columns = columns;
        this.readonly = readonly;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public SqlServerColumns getColumns() {
        return columns;
    }

    /**
     * 记录属性集合
     */
    private HashMap<String, SqlServerRecordProperty> properties = new HashMap<>();

    /**
     * 添加数据
     *
     * @param column 字段名
     * @param value  值
     * @return 数据属性
     */
    public SqlServerRecordProperty putValue(String column, Object value) {
        SqlServerRecordProperty property = (SqlServerRecordProperty) this.getProperty(column);
        if (property == null) {
            property = this.putValue(new SqlServerColumn(column), value);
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
    public SqlServerRecordProperty putValue(SqlServerColumn column, Object value) {
        value = ShellSqlServerDataUtil.valueStandardization(column, value);
        SqlServerRecordProperty property = (SqlServerRecordProperty) this.getProperty(column.getName());
        if (property == null) {
            property = new SqlServerRecordProperty(this, column, value, this.readonly);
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
        for (SqlServerRecordProperty property : this.properties.values()) {
            if (property.isChanged()) {
                return true;
            }
        }
        return false;
    }

//    @Override
//    public void clearStatus() {
//        for (SqlServerRecordProperty property : this.properties.values()) {
//            property.setChanged(false);
//            property.updateOriginal();
//        }
//        super.clearStatus();
//    }

    @Override
    public void discard() throws Exception {
        for (SqlServerRecordProperty property : this.properties.values()) {
            property.discard();
        }
        super.clearStatus();
    }

    @Override
    public void copy(SqlServerRecord record) {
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
        for (SqlServerColumn column : this.getColumns()) {
            if (column.isGenerated()) {
                continue;
            }
            SqlServerRecordProperty property = (SqlServerRecordProperty) this.getProperty(column.getName());
            if (property == null) {
                continue;
            }
            // 仅忽略数据库生成的主键；用户手工输入的主键必须参与 INSERT。
            if (column.isAutoIncrement() || column.isDefaultValueSequence()) {
                continue;
            }
            Object value = property.get();
            //if (value == null) {
            //    continue;
            //}
            // TODO: 时间戳处理
            if (value != null && column.supportTimestamp()
                    && StringUtil.equalsAnyIgnoreCase(value.toString(), "CURRENT_TIMESTAMP()", "CURRENT_TIMESTAMP", "NOW()")) {
                continue;
            }
            recordData.put(property.getColumn(), value);
        }
        return recordData;
    }

    /**
     * 转换为map集合
     *
     * @return map集合
     */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        for (Map.Entry<String, SqlServerRecordProperty> value : this.properties.entrySet()) {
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
            for (SqlServerRecordProperty property : this.properties.values()) {
                property.destroy();
            }
            this.properties.clear();
            this.properties = null;
        }
    }
}
