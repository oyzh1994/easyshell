package cn.oyzh.easyshell.questdb;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * QuestDB 连接配置。
 * <p>
 * 独立于通用 JDBC 兼容模式：QuestDB 通过 PostgreSQL 线协议访问，
 * 配置在标准 host/port/database/user/password 之外保留可覆盖的完整 JDBC URL。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbConnConfig extends DBConnConfig {

    /**
     * JDBC URL（为空时由 {@link ShellQuestdbHelper#connectionUrl(ShellQuestdbConnConfig)} 拼装）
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
