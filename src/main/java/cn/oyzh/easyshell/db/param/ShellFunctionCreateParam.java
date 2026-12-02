package cn.oyzh.easyshell.db.param;

import cn.oyzh.fx.db.DBName;

/**
 * 函数创建参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellFunctionCreateParam<T extends DBName> {

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 函数
     */
    private T function;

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
     * 获取函数
     *
     * @return 函数
     */
    public T getFunction() {
        return this.function;
    }

    /**
     * 设置函数
     *
     * @param function 函数
     */
    public void setFunction(T function) {
        this.function = function;
    }

    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String getFunctionName() {
        return this.function.getName();
    }

    /**
     * 设置函数名称
     *
     * @param functionName 函数名称
     */
    public void setFunctionName(String functionName) {
        this.function.setName(functionName);
    }
}
