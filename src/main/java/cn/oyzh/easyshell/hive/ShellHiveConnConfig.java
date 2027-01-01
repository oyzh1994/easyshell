package cn.oyzh.easyshell.hive;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * Hive 连接配置。
 * <p>
 * 独立于通用 JDBC 兼容模式：Hive 通过 HiveServer2（Thrift/JDBC）访问，
 * 配置在标准 host/port/database/user/password 之外保留可覆盖的完整 JDBC URL。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveConnConfig extends DBConnConfig {

    /**
     * JDBC URL（为空时由 {@link ShellHiveHelper#connectionUrl(ShellHiveConnConfig)} 拼装）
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
