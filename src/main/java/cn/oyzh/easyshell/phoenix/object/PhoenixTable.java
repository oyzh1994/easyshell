package cn.oyzh.easyshell.phoenix.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.table.DBTable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Phoenix 表。
 * <p>
 * 单库多模式结构，表属于某个模式；Phoenix 建表必须包含主键，并支持
 * IMMUTABLE_ROWS、SALT_BUCKETS、DEFAULT_COLUMN_FAMILY、DISABLE_WAL、
 * UPDATE_CACHE_FREQUENCY 等表选项，选项以 {@code KEY=value} 直接追加在列定义括号之后。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixTable extends DBObject implements DBTable, ObjectCopier<PhoenixTable>, ObjectComparator<PhoenixTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.PHOENIX;
    }

    /**
     * 构造 PhoenixTable 实例
     */
    public PhoenixTable() {
        this.setType("table");
    }

    /**
     * 构造 PhoenixTable 实例
     *
     * @param name 名称
     */
    public PhoenixTable(String name) {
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
     * 获取 IMMUTABLE_ROWS 选项
     *
     * @return 选项值
     */
    public String getImmutableRows() {
        return this.getDataString("immutableRows");
    }

    /**
     * 设置 IMMUTABLE_ROWS 选项
     *
     * @param immutableRows 选项值
     */
    public void setImmutableRows(String immutableRows) {
        this.putData("immutableRows", immutableRows);
    }

    /**
     * 获取 SALT_BUCKETS 选项
     *
     * @return 选项值
     */
    public String getSaltBuckets() {
        return this.getDataString("saltBuckets");
    }

    /**
     * 设置 SALT_BUCKETS 选项
     *
     * @param saltBuckets 选项值
     */
    public void setSaltBuckets(String saltBuckets) {
        this.putData("saltBuckets", saltBuckets);
    }

    /**
     * 获取 DEFAULT_COLUMN_FAMILY 选项
     *
     * @return 选项值
     */
    public String getDefaultColumnFamily() {
        return this.getDataString("defaultColumnFamily");
    }

    /**
     * 设置 DEFAULT_COLUMN_FAMILY 选项
     *
     * @param defaultColumnFamily 选项值
     */
    public void setDefaultColumnFamily(String defaultColumnFamily) {
        this.putData("defaultColumnFamily", defaultColumnFamily);
    }

    /**
     * 获取 DISABLE_WAL 选项
     *
     * @return 选项值
     */
    public String getDisableWal() {
        return this.getDataString("disableWal");
    }

    /**
     * 设置 DISABLE_WAL 选项
     *
     * @param disableWal 选项值
     */
    public void setDisableWal(String disableWal) {
        this.putData("disableWal", disableWal);
    }

    /**
     * 获取 UPDATE_CACHE_FREQUENCY 选项
     *
     * @return 选项值
     */
    public String getUpdateCacheFrequency() {
        return this.getDataString("updateCacheFrequency");
    }

    /**
     * 设置 UPDATE_CACHE_FREQUENCY 选项
     *
     * @param updateCacheFrequency 选项值
     */
    public void setUpdateCacheFrequency(String updateCacheFrequency) {
        this.putData("updateCacheFrequency", updateCacheFrequency);
    }

    /**
     * 获取额外原始表选项
     *
     * @return 原始选项
     */
    public String getRawOptions() {
        return this.getDataString("rawOptions");
    }

    /**
     * 设置额外原始表选项
     *
     * @param rawOptions 原始选项
     */
    public void setRawOptions(String rawOptions) {
        this.putData("rawOptions", rawOptions);
    }

    /**
     * 从建表语句或元数据加载表选项
     *
     * @param ddl 建表语句
     */
    public void loadTableOptions(String ddl) {
        PhoenixDdlUtil.TableOptions options = PhoenixDdlUtil.parseTableOptions(ddl);
        this.loadTableOptions(options.immutableRows(), options.saltBuckets(), options.defaultColumnFamily(),
                options.disableWal(), options.updateCacheFrequency(), options.rawOptions());
    }

    /**
     * 从元数据加载表选项
     *
     * @param immutableRows        IMMUTABLE_ROWS
     * @param saltBuckets          SALT_BUCKETS
     * @param defaultColumnFamily  DEFAULT_COLUMN_FAMILY
     * @param disableWal           DISABLE_WAL
     * @param updateCacheFrequency UPDATE_CACHE_FREQUENCY
     * @param rawOptions           额外选项
     */
    public void loadTableOptions(String immutableRows, String saltBuckets, String defaultColumnFamily,
                                 String disableWal, String updateCacheFrequency, String rawOptions) {
        this.setImmutableRows(defaultOption(immutableRows));
        this.setSaltBuckets(defaultOption(saltBuckets));
        this.setDefaultColumnFamily(defaultOption(defaultColumnFamily));
        this.setDisableWal(defaultOption(disableWal));
        this.setUpdateCacheFrequency(defaultOption(updateCacheFrequency));
        this.setRawOptions(defaultOption(rawOptions));
        this.originalData().put("immutableRows", this.getImmutableRows());
        this.originalData().put("saltBuckets", this.getSaltBuckets());
        this.originalData().put("defaultColumnFamily", this.getDefaultColumnFamily());
        this.originalData().put("disableWal", this.getDisableWal());
        this.originalData().put("updateCacheFrequency", this.getUpdateCacheFrequency());
        this.originalData().put("rawOptions", this.getRawOptions());
    }

    private static String defaultOption(String value) {
        return StringUtil.isBlank(value) ? null : value.trim();
    }

    /**
     * 构造表选项尾部子句
     *
     * @return 尾部子句，无选项时返回空字符串
     */
    public String tableOptionsTail() {
        return PhoenixDdlUtil.tableOptionsTail(this.getImmutableRows(), this.getSaltBuckets(),
                this.getDefaultColumnFamily(), this.getDisableWal(), this.getUpdateCacheFrequency(),
                this.getRawOptions());
    }

    /**
     * 表选项是否变更
     *
     * @return 结果
     */
    public boolean isTableOptionsChanged() {
        return this.isOptionChanged("immutableRows") || this.isOptionChanged("saltBuckets")
                || this.isOptionChanged("defaultColumnFamily") || this.isOptionChanged("disableWal")
                || this.isOptionChanged("updateCacheFrequency") || this.isOptionChanged("rawOptions");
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
        return !Objects.equals(defaultOption(current == null ? null : current.toString()),
                defaultOption(original == null ? null : original.toString()));
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    @SuppressWarnings("unchecked")
    public DBColumns<PhoenixColumn> getColumns() {
        Object columns = this.getData("columns");
        return columns instanceof DBColumns ? (DBColumns<PhoenixColumn>) columns : null;
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(DBColumns<PhoenixColumn> columns) {
        this.currentData().put("columns", columns);
        this.originalData().put("columns", columns);
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(List<PhoenixColumn> columns) {
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    /**
     * 是否包含主键
     *
     * @return 结果
     */
    public boolean hasPrimaryKey() {
        DBColumns<PhoenixColumn> columns = this.getColumns();
        return columns != null && columns.hasPrimaryKey();
    }

    /**
     * 是否包含自增字段
     *
     * @return 结果
     */
    public boolean hasAutoIncrement() {
        return false;
    }

    /**
     * 字段是否变更
     *
     * @return 结果
     */
    public boolean isColumnChanged() {
        DBColumns<PhoenixColumn> columns = this.getColumns();
        if (columns != null) {
            for (PhoenixColumn column : columns) {
                if (column.isDeleted() || column.isCreated() || column.isColumnChanged()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void copy(PhoenixTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        this.setImmutableRows(table.getImmutableRows());
        this.setSaltBuckets(table.getSaltBuckets());
        this.setDefaultColumnFamily(table.getDefaultColumnFamily());
        this.setDisableWal(table.getDisableWal());
        this.setUpdateCacheFrequency(table.getUpdateCacheFrequency());
        this.setRawOptions(table.getRawOptions());
        DBColumns<PhoenixColumn> columns = table.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
    }

    @Override
    public boolean compare(PhoenixTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition())
                && Objects.equals(table.tableOptionsTail(), this.tableOptionsTail());
    }
}
