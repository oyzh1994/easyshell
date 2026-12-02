package cn.oyzh.easyshell.db.param;

/**
 * 序列查询参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellSequenceSelectParam {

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
     * 序列名称
     */
    private String sequenceName;

    /**
     * 构造序列查询参数
     */
    public ShellSequenceSelectParam() {
    }

    /**
     * 构造序列查询参数
     *
     * @param sequenceName 序列名称
     */
    public ShellSequenceSelectParam(String sequenceName) {
        this.sequenceName = sequenceName;
    }

    /**
     * 构造序列查询参数
     *
     * @param scope ('作用域名称（库名称或模式名称）', '序列名称')
     */
    public ShellSequenceSelectParam(String scope, String sequenceName) {
        this.dbName = scope;
        this.schema = scope;
        this.sequenceName = sequenceName;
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
     * 获取序列名称
     *
     * @return 序列名称
     */
    public String getSequenceName() {
        return this.sequenceName;
    }

    /**
     * 设置序列名称
     *
     * @param sequenceName 序列名称
     */
    public void setSequenceName(String sequenceName) {
        this.sequenceName = sequenceName;
    }
}
