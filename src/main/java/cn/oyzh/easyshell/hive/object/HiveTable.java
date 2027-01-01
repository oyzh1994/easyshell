package cn.oyzh.easyshell.hive.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.table.DBTable;

import java.util.ArrayList;
import java.util.Objects;

/**
 * Hive 表。
 * <p>
 * 除列定义外，表模型携带 Hive 建表属性：是否外部表（EXTERNAL）、存储格式（STORED AS）、
 * 存储位置（LOCATION）与表属性（TBLPROPERTIES）；分区列由字段的 partition 标记表达，
 * 建表时落到 {@code PARTITIONED BY (...)} 子句。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveTable extends DBObject implements DBTable, ObjectCopier<HiveTable>, ObjectComparator<HiveTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.HIVE;
    }

    /**
     * 构造 HiveTable 实例
     */
    public HiveTable() {
        this.setType("table");
    }

    /**
     * 构造 HiveTable 实例
     *
     * @param name 名称
     */
    public HiveTable(String name) {
        this.setName(name);
        this.setType("table");
    }

    /**
     * 获取表类型（固定为 table）
     *
     * @return 表类型
     */
    public String getType() {
        return this.getDataString("type");
    }

    /**
     * 设置表类型
     *
     * @param type 表类型
     */
    public void setType(String type) {
        this.putData("type", type);
    }

    /**
     * 是否外部表
     *
     * @return 结果
     */
    public boolean isExternal() {
        return Boolean.TRUE.equals(this.getData("external"));
    }

    /**
     * 设置是否外部表
     *
     * @param external 结果
     */
    public void setExternal(boolean external) {
        this.putData("external", external);
    }

    /**
     * 获取存储格式（TEXTFILE/ORC/PARQUET/AVRO/JSONFILE/SEQUENCEFILE/RCFILE）
     *
     * @return 存储格式
     */
    public String getStoredAs() {
        return this.getDataString("storedAs");
    }

    /**
     * 设置存储格式
     *
     * @param storedAs 存储格式
     */
    public void setStoredAs(String storedAs) {
        this.putData("storedAs", storedAs);
    }

    /**
     * 获取存储位置
     *
     * @return 存储位置
     */
    public String getLocation() {
        return this.getDataString("location");
    }

    /**
     * 设置存储位置
     *
     * @param location 存储位置
     */
    public void setLocation(String location) {
        this.putData("location", location);
    }

    /**
     * 获取表属性文本（每行 key=value）
     *
     * @return 表属性文本
     */
    public String getTblProperties() {
        return this.getDataString("tblProperties");
    }

    /**
     * 设置表属性文本（每行 key=value）
     *
     * @param tblProperties 表属性文本
     */
    public void setTblProperties(String tblProperties) {
        this.putData("tblProperties", tblProperties);
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    @SuppressWarnings("unchecked")
    public DBColumns<HiveColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<HiveColumn>) columns : null;
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(DBColumns<HiveColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(ArrayList<HiveColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    /**
     * 字段是否变更
     *
     * @return 结果
     */
    public boolean isColumnChanged() {
        DBColumns<HiveColumn> columns = this.getColumns();
        if (columns != null) {
            for (HiveColumn column : columns) {
                if (column.isDeleted() || column.isCreated() || column.isColumnChanged()
                        || column.isPartitionChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void copy(HiveTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        this.setExternal(table.isExternal());
        this.setStoredAs(table.getStoredAs());
        this.setLocation(table.getLocation());
        this.setTblProperties(table.getTblProperties());
        DBColumns<HiveColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(HiveTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition())
                && Objects.equals(table.isExternal(), this.isExternal())
                && Objects.equals(table.getStoredAs(), this.getStoredAs())
                && Objects.equals(table.getLocation(), this.getLocation())
                && Objects.equals(table.getTblProperties(), this.getTblProperties());
    }
}
