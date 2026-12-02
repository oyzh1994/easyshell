package cn.oyzh.easyshell.db.param;

import cn.oyzh.common.util.StringUtil;

/**
 * 触发器查询参数
 * <p>各数据库统一使用此参数查询触发器列表，库名称与模式名称同时保留，由各数据库按需取用。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellTriggerSelectParam {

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
     * 表名称
     */
    private String tableName;

    /**
     * 触发器名称，为空表示查询全部
     */
    private String triggerName;

    /**
     * 构造触发器查询参数
     */
    public ShellTriggerSelectParam() {
    }

    /**
     * 构造触发器查询参数
     *
     * @param scope 作用域名称（库名称或模式名称）
     */
    public ShellTriggerSelectParam(String scope) {
        this.dbName = scope;
        this.schema = scope;
    }

    /**
     * 构造触发器查询参数
     *
     * @param scope       作用域名称（库名称或模式名称）
     * @param triggerName 触发器名称，为空表示查询全部
     */
    public ShellTriggerSelectParam(String scope, String triggerName) {
        this.dbName = scope;
        this.schema = scope;
        this.triggerName = triggerName;
    }

    /**
     * 获取作用域名称（库名称或模式名称）
     *
     * @return 作用域名称
     */
    public String getScope() {
        return StringUtil.isBlank(this.schema) ? this.dbName : this.schema;
    }

    /**
     * 设置作用域名称（库名称或模式名称）
     * <p>同时写入库名称与模式名称，由各数据库按需取用。
     *
     * @param scope 作用域名称
     */
    public void setScope(String scope) {
        this.dbName = scope;
        this.schema = scope;
    }

    /**
     * 是否查询完整信息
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
     * 获取表名称
     *
     * @return 表名称
     */
    public String getTableName() {
        return this.tableName;
    }

    /**
     * 设置表名称
     *
     * @param tableName 表名称
     */
    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    /**
     * 获取触发器名称
     *
     * @return 触发器名称
     */
    public String getTriggerName() {
        return this.triggerName;
    }

    /**
     * 设置触发器名称
     *
     * @param triggerName 触发器名称
     */
    public void setTriggerName(String triggerName) {
        this.triggerName = triggerName;
    }
}
