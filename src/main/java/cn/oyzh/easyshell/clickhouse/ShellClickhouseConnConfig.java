package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * ClickHouse 连接配置。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseConnConfig extends DBConnConfig {

    /**
     * JDBC URL
     */
    private String url;

    public String getUrl() {
        return this.url;
    }

    public void setUrl(String url) {
        this.url = url;
    }
}