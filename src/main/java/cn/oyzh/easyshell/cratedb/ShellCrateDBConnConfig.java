package cn.oyzh.easyshell.cratedb;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * CrateDB 连接配置。
 * <p>
 * 独立于通用 JDBC 兼容模式：CrateDB 通过 PostgreSQL 线协议（默认端口 5432）连接，
 * 单目录（crate）+ 多模式（默认 doc），{@code url} 为实际连接地址。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBConnConfig extends DBConnConfig {

    /**
     * JDBC URL
     */
    private String url;

    /**
     * 默认模式
     */
    private String defaultSchema = ShellCrateDBHelper.DEFAULT_SCHEMA;

    /**
     * 获取URL。
     *
     * @return 处理结果。
     */
    public String getUrl() {
        return this.url;
    }

    /**
     * 设置URL。
     *
     * @param url URL。
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * 获取默认模式。
     *
     * @return 处理结果。
     */
    public String getDefaultSchema() {
        return this.defaultSchema;
    }

    /**
     * 设置默认模式。
     *
     * @param defaultSchema 默认模式。
     */
    public void setDefaultSchema(String defaultSchema) {
        this.defaultSchema = defaultSchema;
    }
}
