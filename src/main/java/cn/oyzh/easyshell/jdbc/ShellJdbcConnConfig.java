package cn.oyzh.easyshell.jdbc;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * 通用 JDBC 连接配置。
 * <p>
 * 与专有方言不同，通用 JDBC 兼容模式不按主机/端口/库名拼装 URL，
 * 而是直接使用用户填写的 JDBC URL（完整 URL 或经驱动模板生成），
 * 因此这里只额外保存 URL 本身，其余认证与属性仍沿用 {@link DBConnConfig}。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellJdbcConnConfig extends DBConnConfig {

    /**
     * JDBC URL
     */
    private String url;

    /**
     * 获取 JDBC URL
     *
     * @return JDBC URL
     */
    public String getUrl() {
        return this.url;
    }

    /**
     * 设置 JDBC URL
     *
     * @param url JDBC URL
     */
    public void setUrl(String url) {
        this.url = url;
    }
}
