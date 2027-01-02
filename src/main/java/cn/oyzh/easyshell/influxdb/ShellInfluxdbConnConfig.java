package cn.oyzh.easyshell.influxdb;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * InfluxDB 连接配置。
 * <p>
 * 独立于通用 JDBC 兼容模式：InfluxDB 专用协议通过外置 JDBC 驱动建立连接，
 * 配置在标准 host/port/database/user/password 之外保留可覆盖的完整 JDBC URL。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbConnConfig extends DBConnConfig {

    /**
     * JDBC URL（为空时由 {@link ShellInfluxdbHelper#baseUrl(ShellInfluxdbConnConfig)} 拼装）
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
