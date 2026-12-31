package cn.oyzh.easyshell.questdb.object;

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
 * QuestDB 表。
 * <p>
 * 除列定义外，表模型还携带 QuestDB 的时序属性：指定时间戳列（designated timestamp）、
 * 分区方式（partitionBy）、WAL 开关、去重（DEDUP UPSERT KEYS）与 TTL，这些属性在建表时落到
 * {@code CREATE TABLE ... TIMESTAMP(ts) PARTITION BY ... WAL ...} 子句中。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbTable extends DBObject implements DBTable, ObjectCopier<QuestdbTable>, ObjectComparator<QuestdbTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.QUESTDB;
    }

    /**
     * 构造 QuestdbTable 实例
     */
    public QuestdbTable() {
        this.setType("table");
    }

    /**
     * 构造 QuestdbTable 实例
     *
     * @param name 名称
     */
    public QuestdbTable(String name) {
        this.setName(name);
        this.setType("table");
    }

    /**
     * 获取表类型（T 普通表 / V 视图）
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
     * 获取指定时间戳列
     *
     * @return 列名，未指定返回 null
     */
    public String getDesignatedTimestamp() {
        return this.getDataString("designatedTimestamp");
    }

    /**
     * 设置指定时间戳列
     *
     * @param designatedTimestamp 列名
     */
    public void setDesignatedTimestamp(String designatedTimestamp) {
        this.putData("designatedTimestamp", designatedTimestamp);
    }

    /**
     * 获取分区方式（NONE/HOUR/DAY/WEEK/MONTH/YEAR）
     *
     * @return 分区方式
     */
    public String getPartitionBy() {
        return this.getDataString("partitionBy");
    }

    /**
     * 设置分区方式
     *
     * @param partitionBy 分区方式
     */
    public void setPartitionBy(String partitionBy) {
        this.putData("partitionBy", partitionBy);
    }

    /**
     * 是否启用 WAL
     *
     * @return 结果
     */
    public boolean isWalEnabled() {
        return Boolean.TRUE.equals(this.getData("walEnabled"));
    }

    /**
     * 设置是否启用 WAL
     *
     * @param walEnabled 结果
     */
    public void setWalEnabled(boolean walEnabled) {
        this.putData("walEnabled", walEnabled);
    }

    /**
     * 是否启用去重
     *
     * @return 结果
     */
    public boolean isDedup() {
        return Boolean.TRUE.equals(this.getData("dedup"));
    }

    /**
     * 设置是否启用去重
     *
     * @param dedup 结果
     */
    public void setDedup(boolean dedup) {
        this.putData("dedup", dedup);
    }

    /**
     * 获取 TTL 值
     *
     * @return TTL 值
     */
    public Long getTtlValue() {
        Object value = this.getData("ttlValue");
        return value instanceof Number number ? number.longValue() : null;
    }

    /**
     * 设置 TTL 值
     *
     * @param ttlValue TTL 值
     */
    public void setTtlValue(Long ttlValue) {
        this.putData("ttlValue", ttlValue);
    }

    /**
     * 获取 TTL 单位（HOUR/DAY/WEEK/MONTH/YEAR）
     *
     * @return TTL 单位
     */
    public String getTtlUnit() {
        return this.getDataString("ttlUnit");
    }

    /**
     * 设置 TTL 单位
     *
     * @param ttlUnit TTL 单位
     */
    public void setTtlUnit(String ttlUnit) {
        this.putData("ttlUnit", ttlUnit);
    }

    /**
     * 获取行数
     *
     * @return 行数
     */
    public Long getRowCount() {
        Object value = this.getData("rowCount");
        return value instanceof Number number ? number.longValue() : null;
    }

    /**
     * 设置行数
     *
     * @param rowCount 行数
     */
    public void setRowCount(Long rowCount) {
        this.putData("rowCount", rowCount);
    }

    /**
     * 是否物化视图
     *
     * @return 结果
     */
    public boolean isMatView() {
        return Boolean.TRUE.equals(this.getData("matView"));
    }

    /**
     * 设置是否物化视图
     *
     * @param matView 结果
     */
    public void setMatView(boolean matView) {
        this.putData("matView", matView);
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    @SuppressWarnings("unchecked")
    public DBColumns<QuestdbColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<QuestdbColumn>) columns : null;
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(DBColumns<QuestdbColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(List<QuestdbColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    /**
     * 字段是否变更
     *
     * @return 结果
     */
    public boolean isColumnChanged() {
        DBColumns<QuestdbColumn> columns = this.getColumns();
        if (columns != null) {
            for (QuestdbColumn column : columns) {
                if (column.isDeleted() || column.isCreated() || column.isColumnChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void copy(QuestdbTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        this.setDesignatedTimestamp(table.getDesignatedTimestamp());
        this.setPartitionBy(table.getPartitionBy());
        this.setWalEnabled(table.isWalEnabled());
        this.setDedup(table.isDedup());
        this.setTtlValue(table.getTtlValue());
        this.setTtlUnit(table.getTtlUnit());
        this.setRowCount(table.getRowCount());
        this.setMatView(table.isMatView());
        DBColumns<QuestdbColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(QuestdbTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition())
                && Objects.equals(table.getDesignatedTimestamp(), this.getDesignatedTimestamp())
                && Objects.equals(table.getPartitionBy(), this.getPartitionBy())
                && table.isWalEnabled() == this.isWalEnabled();
    }
}
