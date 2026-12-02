package cn.oyzh.easyshell.db.param;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecordFilter;
import org.checkerframework.checker.units.qual.K;

import java.util.List;

/**
 * 记录查询参数
 * <p>各数据库统一使用此参数查询记录列表，库名称与模式名称同时保留，由各数据库按需取用。
 *
 * @param <C> 字段类型
 * @param <K> 主键类型
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellRecordSelectParam<C extends DBColumn, K> {

    /**
     * 起始位置
     */
    private Long start;

    /**
     * 查询条数
     */
    private Long limit;

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 表或集合名称
     */
    private String tableName;

    /**
     * 是否只读
     */
    private boolean readonly;

    /**
     * 字段列表
     */
    private List<C> columns;

    /**
     * 过滤条件列表
     */
    private List<? extends DBRecordFilter> filters;

    /**
     * 主键
     */
    private K primaryKey;

    /**
     * 构造记录查询参数
     */
    public ShellRecordSelectParam() {
    }

    /**
     * 构造记录查询参数
     *
     * @param scope     作用域名称（库名称或模式名称）
     * @param tableName 表或集合名称
     */
    public ShellRecordSelectParam(String scope, String tableName) {
        this.dbName = scope;
        this.schema = scope;
        this.tableName = tableName;
    }

    /**
     * 是否包含分页条件
     *
     * @return 是否包含分页条件
     */
    public boolean hasPageControl() {
        return this.start != null && this.limit != null;
    }

    /**
     * 获取起始位置
     *
     * @return 起始位置
     */
    public Long getStart() {
        return this.start;
    }

    /**
     * 设置起始位置
     *
     * @param start 起始位置
     */
    public void setStart(Long start) {
        this.start = start;
    }

    /**
     * 获取查询条数
     *
     * @return 查询条数
     */
    public Long getLimit() {
        return this.limit;
    }

    /**
     * 设置查询条数
     *
     * @param limit 查询条数
     */
    public void setLimit(Long limit) {
        this.limit = limit;
    }

    /**
     * 获取库名称
     *
     * @return 库名称
     */
    public String getDbName() {
        return this.dbName;
    }

    /**
     * 设置库名称
     *
     * @param dbName 库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String getSchema() {
        return this.schema;
    }

    /**
     * 设置模式名称
     *
     * @param schema 模式名称
     */
    public void setSchema(String schema) {
        this.schema = schema;
    }

    /**
     * 获取表或集合名称
     *
     * @return 表或集合名称
     */
    public String getTableName() {
        return this.tableName;
    }

    /**
     * 设置表或集合名称
     *
     * @param tableName 表或集合名称
     */
    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    /**
     * 获取集合名称，语义等同于表名称
     *
     * @return 集合名称
     */
    public String getCollectionName() {
        return this.tableName;
    }

    /**
     * 设置集合名称，语义等同于表名称
     *
     * @param collectionName 集合名称
     */
    public void setCollectionName(String collectionName) {
        this.tableName = collectionName;
    }

    /**
     * 是否只读
     *
     * @return 是否只读
     */
    public boolean isReadonly() {
        return this.readonly;
    }

    /**
     * 设置是否只读
     *
     * @param readonly 是否只读
     */
    public void setReadonly(boolean readonly) {
        this.readonly = readonly;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public List<C> getColumns() {
        return this.columns;
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(List<C> columns) {
        this.columns = columns;
    }

    /**
     * 获取过滤条件列表
     *
     * @param <F> 过滤条件类型
     * @return 过滤条件列表
     */
    @SuppressWarnings("unchecked")
    public <F extends DBRecordFilter> List<F> getFilters() {
        return (List<F>) this.filters;
    }

    /**
     * 设置过滤条件列表
     *
     * @param filters 过滤条件列表
     */
    public void setFilters(List<? extends DBRecordFilter> filters) {
        this.filters = filters;
    }

    /**
     * 获取主键
     *
     * @return 主键
     */
    public K getPrimaryKey() {
        return this.primaryKey;
    }

    /**
     * 设置主键
     *
     * @param primaryKey 主键
     */
    public void setPrimaryKey(K primaryKey) {
        this.primaryKey = primaryKey;
    }
}
