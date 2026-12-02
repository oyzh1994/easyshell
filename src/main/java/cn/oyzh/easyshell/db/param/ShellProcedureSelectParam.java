package cn.oyzh.easyshell.db.param;

/**
 * 过程查询参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellProcedureSelectParam {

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
     * 过程名称
     */
    private String procedureName;

    /**
     * 构造过程查询参数
     */
    public ShellProcedureSelectParam() {
    }

    /**
     * 构造过程查询参数
     *
     * @param procedureName 过程名称
     */
    public ShellProcedureSelectParam(String procedureName) {
        this.procedureName = procedureName;
    }

    /**
     * 构造过程查询参数
     *
     * @param scope ('作用域名称（库名称或模式名称）', '过程名称')
     */
    public ShellProcedureSelectParam(String scope, String procedureName) {
        this.dbName = scope;
        this.schema = scope;
        this.procedureName = procedureName;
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
     * 获取过程名称
     *
     * @return 过程名称
     */
    public String getProcedureName() {
        return this.procedureName;
    }

    /**
     * 设置过程名称
     *
     * @param procedureName 过程名称
     */
    public void setProcedureName(String procedureName) {
        this.procedureName = procedureName;
    }
}
