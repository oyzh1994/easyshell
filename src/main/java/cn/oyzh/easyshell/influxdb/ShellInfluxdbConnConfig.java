package cn.oyzh.easyshell.influxdb;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * InfluxDB 连接配置。
 * <p>
 * 独立于通用 JDBC 兼容模式：InfluxDB 通过 HTTP API 访问，
 * 配置在标准 host/port/database/user/password 之外保留可覆盖的完整 HTTP 地址。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbConnConfig extends DBConnConfig {

    /**
     * HTTP 基础地址（为空时由 {@link ShellInfluxdbHelper#baseUrl(ShellInfluxdbConnConfig)} 拼装）
     */
    private String url;

    /**
     * 获取 HTTP 基础地址
     *
     * @return HTTP 基础地址
     */
    public String getUrl() {
        return this.url;
    }

    /**
     * 设置 HTTP 基础地址
     *
     * @param url HTTP 基础地址
     */
    public void setUrl(String url) {
        this.url = url;
    }
}
