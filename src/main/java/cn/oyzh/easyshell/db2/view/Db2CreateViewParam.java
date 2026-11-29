package cn.oyzh.easyshell.db2.view;

import cn.oyzh.easyshell.db2.view.Db2View;

/**
 * Db2创建视图参数
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2CreateViewParam {

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 视图
     */
    private Db2View view;

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String getSchema() {
        return this.schema != null ? this.schema : this.view.getSchema();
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
    public Db2View getView() {
        return view;
    }

    /**
     * 设置视图
     *
     * @param view 视图
     */
    public void setView(Db2View view) {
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
