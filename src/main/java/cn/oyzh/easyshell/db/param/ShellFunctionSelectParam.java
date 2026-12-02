package cn.oyzh.easyshell.db.param;

/**
 * 函数查询参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellFunctionSelectParam {

    /**
     * 是否查询完整信息
     */
    private boolean full;

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 函数名称
     */
    private String functionName;

    /**
     * 构造函数查询参数
     */
    public ShellFunctionSelectParam() {
    }

    /**
     * 构造函数查询参数
     *
     * @param functionName 函数名称
     */
    public ShellFunctionSelectParam(String functionName) {
        this.functionName = functionName;
    }

    /**
     * 构造函数查询参数
     *
     * @param scope ('作用域名称（库名称或模式名称）', '函数名称')
     */
    public ShellFunctionSelectParam(String scope, String functionName) {
        this.dbName = scope;
        this.schema = scope;
        this.functionName = functionName;
    }

    /**
     * 获取是否查询完整信息
     *
     * @return 是否查询完整信息
     */
    public boolean isFull() {
        return this.full;
    }

    /**
     * 设置是否查询完整信息
     *
     * @param full 是否查询完整信息
     */
    public void setFull(boolean full) {
        this.full = full;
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
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String getFunctionName() {
        return this.functionName;
    }

    /**
     * 设置函数名称
     *
     * @param functionName 函数名称
     */
    public void setFunctionName(String functionName) {
        this.functionName = functionName;
    }
}
