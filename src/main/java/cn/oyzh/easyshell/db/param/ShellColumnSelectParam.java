package cn.oyzh.easyshell.db.param;

/**
 * 字段查询参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellColumnSelectParam {

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 表或视图名称
     */
    private String tableName;

    /**
     * 构造字段查询参数
     */
    public ShellColumnSelectParam() {
    }

    /**
     * 构造字段查询参数
     *
     * @param tableName 表或视图名称
     */
    public ShellColumnSelectParam(String tableName) {
        this.tableName = tableName;
    }

    /**
     * 构造字段查询参数
     *
     * @param scope ('作用域名称（库名称或模式名称）', '表或视图名称')
     */
    public ShellColumnSelectParam(String scope, String tableName) {
        this.dbName = scope;
        this.schema = scope;
        this.tableName = tableName;
    }

    /**
     * 构造字段查询参数
     *
     * @param dbName ('库名称', '模式名称', '表或视图名称')
     */
    public ShellColumnSelectParam(String dbName, String schema, String tableName) {
        this.dbName = dbName;
        this.schema = schema;
        this.tableName = tableName;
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
     * 获取表或视图名称
     *
     * @return 表或视图名称
     */
    public String getTableName() {
        return this.tableName;
    }

    /**
     * 设置表或视图名称
     *
     * @param tableName 表或视图名称
     */
    public void setTableName(String tableName) {
        this.tableName = tableName;
    }
}
