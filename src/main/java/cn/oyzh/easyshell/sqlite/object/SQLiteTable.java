package cn.oyzh.easyshell.sqlite.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.object.DBObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * SQLite 表。
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBTable}，
 * 此类仅保留 SQLite 特有的类型、WITHOUT ROWID、STRICT、约束与字段集合。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteTable extends DBObject implements DBTable, ObjectCopier<SQLiteTable>, ObjectComparator<SQLiteTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLITE;
    }

    /**
     * 构造SQLiteTable实例
     */
    public SQLiteTable() {
        this.setDbName("main");
        this.setType("table");
    }

    /**
     * 构造SQLiteTable实例
     *
     * @param name 名称
     */
    public SQLiteTable(String name) {
        this.setName(name);
        this.setDbName("main");
        this.setType("table");
    }

    /**
     * 获取表类型。
     *
     * @return 表类型
     */
    public String getType() {
        return this.getDataString("type");
    }

    /**
     * 设置表类型。
     *
     * @param type 表类型
     */
    public void setType(String type) {
        this.putData("type", type);
    }

    /**
     * 是否 WITHOUT ROWID 表。
     *
     * @return 结果
     */
    public boolean isWithoutRowid() {
        return Boolean.TRUE.equals(this.getDataBoolean("withoutRowid"));
    }

    /**
     * 设置是否 WITHOUT ROWID 表。
     *
     * @param withoutRowid 是否 WITHOUT ROWID
     */
    public void setWithoutRowid(boolean withoutRowid) {
        this.putData("withoutRowid", withoutRowid);
    }

    /**
     * 是否 STRICT 表。
     *
     * @return 结果
     */
    public boolean isStrict() {
        return Boolean.TRUE.equals(this.getDataBoolean("strict"));
    }

    /**
     * 设置是否 STRICT 表。
     *
     * @param strict 是否 STRICT
     */
    public void setStrict(boolean strict) {
        this.putData("strict", strict);
    }

    /**
     * 获取约束定义。
     *
     * @return 约束定义
     */
    public String getConstraints() {
        return this.getDataString("constraints");
    }

    /**
     * 设置约束定义。
     *
     * @param constraints 约束定义
     */
    public void setConstraints(String constraints) {
        this.putData("constraints", constraints);
    }

    /**
     * 获取字段列表。
     *
     * @return 字段列表
     */
    public DBColumns<SQLiteColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<SQLiteColumn>) columns : null;
    }

    /**
     * 设置字段列表。
     *
     * @param columns 字段列表
     */
    public void setColumns(DBColumns<SQLiteColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    /**
     * 设置字段列表。
     *
     * @param columns 字段列表
     */
    public void setColumns(List<SQLiteColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    /**
     * 是否包含主键。
     *
     * @return 结果
     */
    public boolean hasPrimaryKey() {
        DBColumns<SQLiteColumn> columns = this.getColumns();
        return columns != null && columns.hasPrimaryKey();
    }

    /**
     * 是否包含自增字段。
     *
     * @return 结果
     */
    public boolean hasAutoIncrement() {
        DBColumns<SQLiteColumn> columns = this.getColumns();
        return columns != null && columns.hasAutoIncrement();
    }

    /**
     * 字段是否变更。
     *
     * @return 结果
     */
    public boolean isColumnChanged() {
        DBColumns<SQLiteColumn> columns = this.getColumns();
        if (columns != null) {
            for (SQLiteColumn column : columns) {
                if (column.isDeleted() || column.isCreated() || column.isColumnChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void copy(SQLiteTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        this.setWithoutRowid(table.isWithoutRowid());
        this.setStrict(table.isStrict());
        this.setConstraints(table.getConstraints());
        DBColumns<SQLiteColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(SQLiteTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition())
                && Objects.equals(table.getConstraints(), this.getConstraints())
                && table.isWithoutRowid() == this.isWithoutRowid()
                && table.isStrict() == this.isStrict();
    }
}
