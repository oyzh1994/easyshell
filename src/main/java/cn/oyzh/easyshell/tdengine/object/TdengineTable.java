package cn.oyzh.easyshell.tdengine.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.table.DBTable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * TDengine 表。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineTable extends DBObject implements DBTable, ObjectCopier<TdengineTable>, ObjectComparator<TdengineTable> {

    /**
     * 普通表
     */
    public static final String TYPE_NORMAL = "NORMAL_TABLE";

    /**
     * 子表
     */
    public static final String TYPE_CHILD = "CHILD_TABLE";

    /**
     * 超级表
     */
    public static final String TYPE_STABLE = "STABLE";

    @Override
    public DBDialect getDialect() {
        return DBDialect.TDENGINE;
    }

    public TdengineTable() {
        this.setType(TYPE_NORMAL);
    }

    public TdengineTable(String name) {
        this.setName(name);
        this.setType(TYPE_NORMAL);
    }

    /**
     * 获取表类型
     *
     * @return 表类型
     */
    public String getType() {
        String type = this.getDataString("type");
        return type == null ? TYPE_NORMAL : type;
    }

    public void setType(String type) {
        this.putData("type", type);
    }

    /**
     * 是否超级表
     *
     * @return 是否超级表
     */
    public boolean isStable() {
        return TYPE_STABLE.equalsIgnoreCase(this.getType());
    }

    /**
     * 是否子表
     *
     * @return 是否子表
     */
    public boolean isChild() {
        return TYPE_CHILD.equalsIgnoreCase(this.getType());
    }

    /**
     * 是否普通表
     *
     * @return 是否普通表
     */
    public boolean isNormal() {
        return !this.isStable() && !this.isChild();
    }

    /**
     * 获取所属超级表（仅子表）
     *
     * @return 超级表名
     */
    public String getStableName() {
        return this.getDataString("stableName");
    }

    public void setStableName(String stableName) {
        this.putData("stableName", stableName);
    }

    /**
     * 获取所属超级表的标签列元数据（新建子表时使用）
     *
     * @return 标签列列表
     */
    @SuppressWarnings("unchecked")
    public List<TdengineColumn> getTagColumns() {
        Object value = this.getData("tagColumns");
        return value instanceof List<?> ? (List<TdengineColumn>) value : null;
    }

    public void setTagColumns(List<TdengineColumn> tagColumns) {
        this.putData("tagColumns", tagColumns == null ? null : new ArrayList<>(tagColumns));
    }

    /**
     * 获取子表标签值（字段名 -> 值，空值表示 NULL）
     *
     * @return 标签值映射
     */
    @SuppressWarnings("unchecked")
    public Map<String, String> getTagValues() {
        Object value = this.getData("tagValues");
        return value instanceof Map<?, ?> ? (Map<String, String>) value : null;
    }

    public void setTagValues(Map<String, String> tagValues) {
        this.putData("tagValues", tagValues == null ? null : new LinkedHashMap<>(tagValues));
    }

    public Long getTotalRows() {
        return this.getDataLong("totalRows");
    }

    public void setTotalRows(Long totalRows) {
        this.putData("totalRows", totalRows);
    }

    @SuppressWarnings("unchecked")
    public DBColumns<TdengineColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<TdengineColumn>) columns : null;
    }

    public void setColumns(DBColumns<TdengineColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    public void setColumns(List<TdengineColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    public boolean hasPrimaryKey() {
        DBColumns<TdengineColumn> columns = this.getColumns();
        return columns != null && columns.hasPrimaryKey();
    }

    public boolean isColumnChanged() {
        DBColumns<TdengineColumn> columns = this.getColumns();
        if (columns != null) {
            for (TdengineColumn column : columns) {
                if (column.isDeleted() || column.isCreated() || column.isColumnChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void copy(TdengineTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        this.setStableName(table.getStableName());
        this.setTagColumns(table.getTagColumns());
        this.setTagValues(table.getTagValues());
        this.setTotalRows(table.getTotalRows());
        DBColumns<TdengineColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(TdengineTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition())
                && Objects.equals(table.getType(), this.getType())
                && Objects.equals(table.getStableName(), this.getStableName());
    }
}
