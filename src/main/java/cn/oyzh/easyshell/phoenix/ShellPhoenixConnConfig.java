package cn.oyzh.easyshell.phoenix;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * Phoenix 连接配置。
 * <p>
 * 独立于通用 JDBC 兼容模式：Phoenix 通过 Phoenix Query Server 的瘦客户端接入
 * （Avatica 协议，默认端口 8765），单目录多模式（默认模式没有名字，界面以
 * DEFAULT 表示），{@code url} 为实际连接地址。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellPhoenixConnConfig extends DBConnConfig {

    /**
     * JDBC URL
     */
    private String url;

    /**
     * 默认模式
     */
    private String defaultSchema = ShellPhoenixHelper.DEFAULT_SCHEMA;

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
