package cn.oyzh.easyshell.clickhouse.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.table.DBTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * ClickHouse 表。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseTable extends DBObject implements DBTable, ObjectCopier<ClickhouseTable>, ObjectComparator<ClickhouseTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.CLICKHOUSE;
    }

    public ClickhouseTable() {
        this.setType("table");
    }

    public ClickhouseTable(String name) {
        this.setName(name);
        this.setType("table");
    }

    /**
     * 获取表类型
     *
     * @return 表类型
     */
    public String getType() {
        return this.getDataString("type");
    }

    public void setType(String type) {
        this.putData("type", type);
    }

    public String getEngine() {
        return this.getDataString("engine");
    }

    public void setEngine(String engine) {
        this.putData("engine", engine);
    }

    public String getOrderBy() {
        return this.getDataString("orderBy");
    }

    public void setOrderBy(String orderBy) {
        this.putData("orderBy", orderBy);
    }

    public String getPartitionBy() {
        return this.getDataString("partitionBy");
    }

    public void setPartitionBy(String partitionBy) {
        this.putData("partitionBy", partitionBy);
    }

    public String getPrimaryKeyExpression() {
        return this.getDataString("primaryKeyExpression");
    }

    public void setPrimaryKeyExpression(String primaryKeyExpression) {
        this.putData("primaryKeyExpression", primaryKeyExpression);
    }

    public String getSampleBy() {
        return this.getDataString("sampleBy");
    }

    public void setSampleBy(String sampleBy) {
        this.putData("sampleBy", sampleBy);
    }

    public String getTtl() {
        return this.getDataString("ttl");
    }

    public void setTtl(String ttl) {
        this.putData("ttl", ttl);
    }

    public String getSettings() {
        return this.getDataString("settings");
    }

    public void setSettings(String settings) {
        this.putData("settings", settings);
    }

    public Long getTotalRows() {
        return this.getDataLong("totalRows");
    }

    public void setTotalRows(Long totalRows) {
        this.putData("totalRows", totalRows);
    }

    @SuppressWarnings("unchecked")
    public DBColumns<ClickhouseColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<ClickhouseColumn>) columns : null;
    }

    public void setColumns(DBColumns<ClickhouseColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    public void setColumns(List<ClickhouseColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    public boolean hasPrimaryKey() {
        DBColumns<ClickhouseColumn> columns = this.getColumns();
        return columns != null && columns.hasPrimaryKey();
    }

    public boolean isColumnChanged() {
        DBColumns<ClickhouseColumn> columns = this.getColumns();
        if (columns != null) {
            for (ClickhouseColumn column : columns) {
                if (column.isDeleted() || column.isCreated() || column.isColumnChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void copy(ClickhouseTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        this.setEngine(table.getEngine());
        this.setOrderBy(table.getOrderBy());
        this.setPartitionBy(table.getPartitionBy());
        this.setPrimaryKeyExpression(table.getPrimaryKeyExpression());
        this.setSampleBy(table.getSampleBy());
        this.setTtl(table.getTtl());
        this.setSettings(table.getSettings());
        this.setTotalRows(table.getTotalRows());
        DBColumns<ClickhouseColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(ClickhouseTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition())
                && Objects.equals(table.getEngine(), this.getEngine());
    }
}