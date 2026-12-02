package cn.oyzh.easyshell.db.param;

import cn.oyzh.common.util.StringUtil;

/**
 * 类型查询参数
 * <p>各数据库统一使用此参数查询自定义类型列表，库名称与模式名称同时保留，由各数据库按需取用。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellTypeSelectParam {

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 类型名称，为空表示查询全部
     */
    private String typeName;

    /**
     * 构造类型查询参数
     */
    public ShellTypeSelectParam() {
    }

    /**
     * 构造类型查询参数
     *
     * @param scope 作用域名称（库名称或模式名称）
     */
    public ShellTypeSelectParam(String scope) {
        this.dbName = scope;
        this.schema = scope;
    }

    /**
     * 构造类型查询参数
     *
     * @param scope    作用域名称（库名称或模式名称）
     * @param typeName 类型名称，为空表示查询全部
     */
    public ShellTypeSelectParam(String scope, String typeName) {
        this.dbName = scope;
        this.schema = scope;
        this.typeName = typeName;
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
     * 获取类型名称
     *
     * @return 类型名称
     */
    public String getTypeName() {
        return this.typeName;
    }

    /**
     * 设置类型名称
     *
     * @param typeName 类型名称
     */
    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }
}
