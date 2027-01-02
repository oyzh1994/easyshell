package cn.oyzh.easyshell.trino.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.table.DBTable;

import java.util.ArrayList;
import java.util.Objects;

/**
 * Trino 表。
 * <p>
 * 表模型仅包含列定义及表注释；Trino 的 catalog 由连接器配置决定，表通过
 * {@code "catalog"."schema"."table"} 三段名定位，不提供外部表、存储格式、存储位置、分区列等 Hive 专属属性。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoTable extends DBObject implements DBTable, ObjectCopier<TrinoTable>, ObjectComparator<TrinoTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.TRINO;
    }

    /**
     * 构造 TrinoTable 实例
     */
    public TrinoTable() {
        this.setType("table");
    }

    /**
     * 构造 TrinoTable 实例
     *
     * @param name 名称
     */
    public TrinoTable(String name) {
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
     * 获取字段列表
     *
     * @return 字段列表
     */
    @SuppressWarnings("unchecked")
    public DBColumns<TrinoColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<TrinoColumn>) columns : null;
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(DBColumns<TrinoColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(ArrayList<TrinoColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    /**
     * 字段是否变更
     *
     * @return 结果
     */
    public boolean isColumnChanged() {
        DBColumns<TrinoColumn> columns = this.getColumns();
        if (columns != null) {
            for (TrinoColumn column : columns) {
                if (column.isDeleted() || column.isCreated() || column.isColumnChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void copy(TrinoTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        DBColumns<TrinoColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(TrinoTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition());
    }
}
