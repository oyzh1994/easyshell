package cn.oyzh.easyshell.db.param;

/**
 * 事件查询参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellEventSelectParam {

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
     * 事件名称
     */
    private String eventName;

    /**
     * 构造事件查询参数
     */
    public ShellEventSelectParam() {
    }

    /**
     * 构造事件查询参数
     *
     * @param eventName 事件名称
     */
    public ShellEventSelectParam(String eventName) {
        this.eventName = eventName;
    }

    /**
     * 构造事件查询参数
     *
     * @param scope ('作用域名称（库名称或模式名称）', '事件名称')
     */
    public ShellEventSelectParam(String scope, String eventName) {
        this.dbName = scope;
        this.schema = scope;
        this.eventName = eventName;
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
     * 获取事件名称
     *
     * @return 事件名称
     */
    public String getEventName() {
        return this.eventName;
    }

    /**
     * 设置事件名称
     *
     * @param eventName 事件名称
     */
    public void setEventName(String eventName) {
        this.eventName = eventName;
    }
}
