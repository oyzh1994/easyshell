package cn.oyzh.easyshell.tdengine;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * TDengine 连接配置。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineConnConfig extends DBConnConfig {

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