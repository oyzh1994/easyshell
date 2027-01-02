package cn.oyzh.easyshell.trino;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * Trino 连接配置。
 * <p>
 * 独立于通用 JDBC 兼容模式：Trino 通过 Trino JDBC 驱动访问 Coordinator HTTP 接口，
 * 配置在标准 host/port/database/user/password 之外保留可覆盖的完整 JDBC URL。
 * database 字段支持 {@code catalog/schema} 形式，缺省为 {@code memory/default}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoConnConfig extends DBConnConfig {

    /**
     * JDBC URL（为空时由 {@link ShellTrinoHelper#connectionUrl(ShellTrinoConnConfig, String, String)} 拼装）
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
