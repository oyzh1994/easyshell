package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.table.DBTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * CrateDB 表。
 * <p>
 * 单库多模式结构，表属于某个模式；除字段集合外还保留 CrateDB 表选项
 * （CLUSTERED BY、PARTITIONED BY、分片数、副本数与列策略），这些选项内联在 CREATE TABLE 尾部子句中。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBTable extends DBObject implements DBTable, ObjectCopier<CrateDBTable>, ObjectComparator<CrateDBTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.CRATEDB;
    }

    /**
     * 构造 CrateDBTable 实例
     */
    public CrateDBTable() {
        this.setType("table");
    }

    /**
     * 构造 CrateDBTable 实例
     *
     * @param name 名称
     */
    public CrateDBTable(String name) {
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
     * 获取分片键（CLUSTERED BY 括号内原文）
     *
     * @return 分片键
     */
    public String getClusteredBy() {
        return this.getDataString("clusteredBy");
    }

    /**
     * 设置分片键
     *
     * @param clusteredBy 分片键
     */
    public void setClusteredBy(String clusteredBy) {
        this.putData("clusteredBy", clusteredBy);
    }

    /**
     * 获取分片数
     *
     * @return 分片数
     */
    public String getNumberOfShards() {
        return this.getDataString("numberOfShards");
    }

    /**
     * 设置分片数
     *
     * @param numberOfShards 分片数
     */
    public void setNumberOfShards(String numberOfShards) {
        this.putData("numberOfShards", numberOfShards);
    }

    /**
     * 获取分区键（PARTITIONED BY 括号内原文）
     *
     * @return 分区键
     */
    public String getPartitionedBy() {
        return this.getDataString("partitionedBy");
    }

    /**
     * 设置分区键
     *
     * @param partitionedBy 分区键
     */
    public void setPartitionedBy(String partitionedBy) {
        this.putData("partitionedBy", partitionedBy);
    }

    /**
     * 获取列策略
     *
     * @return 列策略
     */
    public String getColumnPolicy() {
        return this.getDataString("columnPolicy");
    }

    /**
     * 设置列策略
     *
     * @param columnPolicy 列策略
     */
    public void setColumnPolicy(String columnPolicy) {
        this.putData("columnPolicy", columnPolicy);
    }

    /**
     * 获取副本数
     *
     * @return 副本数
     */
    public String getNumberOfReplicas() {
        return this.getDataString("numberOfReplicas");
    }

    /**
     * 设置副本数
     *
     * @param numberOfReplicas 副本数
     */
    public void setNumberOfReplicas(String numberOfReplicas) {
        this.putData("numberOfReplicas", numberOfReplicas);
    }

    /**
     * 从建表语句加载表选项
     *
     * @param ddl 建表语句
     */
    public void loadTableOptions(String ddl) {
        CrateDBDdlUtil.TableOptions options = CrateDBDdlUtil.parseTableOptions(ddl);
        this.setClusteredBy(options.clusteredBy());
        this.setNumberOfShards(options.shards());
        this.setPartitionedBy(options.partitionedBy());
        this.setColumnPolicy(options.columnPolicy());
        this.setNumberOfReplicas(options.numberOfReplicas());
        this.originalData().put("clusteredBy", this.getClusteredBy());
        this.originalData().put("numberOfShards", this.getNumberOfShards());
        this.originalData().put("partitionedBy", this.getPartitionedBy());
        this.originalData().put("columnPolicy", this.getColumnPolicy());
        this.originalData().put("numberOfReplicas", this.getNumberOfReplicas());
    }

    /**
     * 构造表选项尾部子句
     *
     * @return 尾部子句，无选项时返回空字符串
     */
    public String tableOptionsTail() {
        return CrateDBDdlUtil.tableOptionsTail(this.getClusteredBy(), this.getNumberOfShards(),
                this.getPartitionedBy(), this.getColumnPolicy(), this.getNumberOfReplicas());
    }

    /**
     * 表选项是否变更
     *
     * @return 结果
     */
    public boolean isTableOptionsChanged() {
        return this.isOptionChanged("clusteredBy") || this.isOptionChanged("numberOfShards")
                || this.isOptionChanged("partitionedBy") || this.isOptionChanged("columnPolicy")
                || this.isOptionChanged("numberOfReplicas");
    }

    /**
     * 判断指定表选项是否变更
     *
     * @param key 选项键
     * @return 结果
     */
    private boolean isOptionChanged(String key) {
        Object current = this.currentData().get(key);
        Object original = this.originalData().get(key);
        return !Objects.equals(StringUtil.blankToDefault(current == null ? null : current.toString(), null),
                StringUtil.blankToDefault(original == null ? null : original.toString(), null));
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    @SuppressWarnings("unchecked")
    public DBColumns<CrateDBColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<CrateDBColumn>) columns : null;
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(DBColumns<CrateDBColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(List<CrateDBColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    /**
     * 是否包含主键
     *
     * @return 结果
     */
    public boolean hasPrimaryKey() {
        DBColumns<CrateDBColumn> columns = this.getColumns();
        return columns != null && columns.hasPrimaryKey();
    }

    /**
     * 是否包含自增字段
     *
     * @return 结果
     */
    public boolean hasAutoIncrement() {
        DBColumns<CrateDBColumn> columns = this.getColumns();
        return columns != null && columns.hasAutoIncrement();
    }

    /**
     * 字段是否变更
     *
     * @return 结果
     */
    public boolean isColumnChanged() {
        DBColumns<CrateDBColumn> columns = this.getColumns();
        if (columns != null) {
            for (CrateDBColumn column : columns) {
                if (column.isDeleted() || column.isCreated() || column.isColumnChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void copy(CrateDBTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        this.setClusteredBy(table.getClusteredBy());
        this.setNumberOfShards(table.getNumberOfShards());
        this.setPartitionedBy(table.getPartitionedBy());
        this.setColumnPolicy(table.getColumnPolicy());
        this.setNumberOfReplicas(table.getNumberOfReplicas());
        DBColumns<CrateDBColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(CrateDBTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition())
                && Objects.equals(table.tableOptionsTail(), this.tableOptionsTail());
    }
}
