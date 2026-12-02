package cn.oyzh.easyshell.db.param;

import cn.oyzh.fx.db.DBName;

/**
 * 视图创建参数
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellViewCreateParam<T extends DBName> {

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 视图
     */
    private T view;

    /**
     * 构造视图创建参数
     */
    public ShellViewCreateParam() {
    }

    /**
     * 构造视图创建参数
     *
     * @param view 视图
     */
    public ShellViewCreateParam(T view) {
        this.view = view;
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
     * 获取视图
     *
     * @return 视图
     */
    public T getView() {
        return this.view;
    }

    /**
     * 设置视图
     *
     * @param view 视图
     */
    public void setView(T view) {
        this.view = view;
    }

    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String getViewName() {
        return this.view.getName();
    }

    /**
     * 设置视图名称
     *
     * @param viewName 视图名称
     */
    public void setViewName(String viewName) {
        this.view.setName(viewName);
    }
}
