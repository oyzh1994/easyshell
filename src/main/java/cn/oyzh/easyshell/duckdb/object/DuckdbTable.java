package cn.oyzh.easyshell.duckdb.object;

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
 * DuckDB 表。
 * <p>
 * Duckdb 是单文件数据库，没有库/模式层级；表模型只保留字段集合与类型，
 * 供公共表设计页、树节点和对象复制使用。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbTable extends DBObject implements DBTable, ObjectCopier<DuckdbTable>, ObjectComparator<DuckdbTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DUCKDB;
    }

    /**
     * 构造 DuckdbTable 实例
     */
    public DuckdbTable() {
        this.setType("table");
    }

    /**
     * 构造 DuckdbTable 实例
     *
     * @param name 名称
     */
    public DuckdbTable(String name) {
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

    /**
     * 设置表类型
     *
     * @param type 表类型
     */
    public void setType(String type) {
        this.putData("type", type);
    }

    /**
     * 获取表说明
     * <p>
     * 对应 Duckdb 表属性中的 Description，通过 Jet 表属性持久化。
     *
     * @return 表说明
     */
    public String getDescription() {
        return this.getDataString("description");
    }

    /**
     * 设置表说明
     *
     * @param description 表说明
     */
    public void setDescription(String description) {
        this.putData("description", description);
    }

    /**
     * 表说明是否变更
     *
     * @return 结果
     */
    public boolean isDescriptionChanged() {
        return this.checkOriginalData("description", this.getDescription());
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    @SuppressWarnings("unchecked")
    public DBColumns<DuckdbColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<DuckdbColumn>) columns : null;
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(DBColumns<DuckdbColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(List<DuckdbColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    /**
     * 是否包含主键
     *
     * @return 结果
     */
    public boolean hasPrimaryKey() {
        DBColumns<DuckdbColumn> columns = this.getColumns();
        return columns != null && columns.hasPrimaryKey();
    }

    /**
     * 是否包含自增字段
     *
     * @return 结果
     */
    public boolean hasAutoIncrement() {
        DBColumns<DuckdbColumn> columns = this.getColumns();
        return columns != null && columns.hasAutoIncrement();
    }

    /**
     * 字段是否变更
     *
     * @return 结果
     */
    public boolean isColumnChanged() {
        DBColumns<DuckdbColumn> columns = this.getColumns();
        if (columns != null) {
            for (DuckdbColumn column : columns) {
                if (column.isDeleted() || column.isCreated() || column.isColumnChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void copy(DuckdbTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        this.setDescription(table.getDescription());
        DBColumns<DuckdbColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(DuckdbTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition())
                && Objects.equals(table.getDescription(), this.getDescription());
    }
}
