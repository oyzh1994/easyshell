package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;

import java.util.Properties;

/**
 * ClickHouse 连接辅助工具。
 * <p>
 * 负责 HTTP 协议连接地址、JDBC URL 与默认连接配置构建。
 * ClickHouse 的 JDBC 驱动基于 HTTP 接口，默认端口 8123；
 * URL 显式带 {@code compress=0}，避免 Windows 平台缺少 zstd-jni 本地库导致连接失败。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public final class ShellClickhouseHelper {

    /**
     * ClickHouse JDBC URL 前缀
     */
    public static final String URL_PREFIX = "jdbc:clickhouse://";

    /**
     * 默认数据库名称
     */
    public static final String DEFAULT_DATABASE = "default";

    /**
     * 默认 HTTP 端口
     */
    public static final int DEFAULT_PORT = 8123;

    private ShellClickhouseHelper() {
    }

    /**
     * 默认数据库名称
     *
     * @param connect 连接
     * @return 数据库名称
     */
    public static String defaultEnvironment() {
        return "compress=0";
    }

    public static String databaseName(ShellConnect connect) {
        if (connect == null || StringUtil.isBlank(connect.getDatabase())) {
            return DEFAULT_DATABASE;
        }
        return connect.getDatabase().trim();
    }

    /**
     * 构建基础 JDBC URL（不含参数）
     *
     * @param connect 连接
     * @return JDBC URL
     */
    public static String jdbcUrl(ShellConnect connect) {
        String host = connect == null ? "127.0.0.1" : connect.hostIp();
        int port = connect == null ? DEFAULT_PORT : connect.hostPort();
        if (port <= 0) {
            port = DEFAULT_PORT;
        }
        return URL_PREFIX + host + ":" + port + "/" + databaseName(connect) + "?compress=0";
    }

    /**
     * 构建连接配置
     *
     * @param connect 连接
     * @return 连接配置
     */
    public static ShellClickhouseConnConfig connConfig(ShellConnect connect) {
        ShellClickhouseConnConfig config = new ShellClickhouseConnConfig();
        config.setHost(connect == null ? null : connect.hostIp());
        config.setPort(connect == null ? DEFAULT_PORT : (connect.hostPort() > 0 ? connect.hostPort() : DEFAULT_PORT));
        config.setDatabase(databaseName(connect));
        config.setUser(connect == null ? null : connect.getUser());
        config.setPassword(connect == null ? null : connect.getPassword());
        config.setUrl(jdbcUrl(connect));
        if (connect != null) {
            config.setEnv(connect.getEnvironment());
            config.setConnectTimeout(Math.max(1, connect.connectTimeOutMs() / 1000));
            config.setUseSSL(connect.isSSLMode());
            ShellDBProviderConfig.apply(config, connect, ShellPrototype.CLICKHOUSE);
        }
        return config;
    }

    /**
     * 构建连接属性
     *
     * @param config 连接配置
     * @return 连接属性
     */
    public static Properties connectionProperties(ShellClickhouseConnConfig config) {
        Properties props = new Properties();
        if (config == null) {
            return props;
        }
        if (StringUtil.isNotBlank(config.getUser())) {
            props.put("user", config.getUser());
        }
        if (config.getPassword() != null) {
            props.put("password", config.getPassword());
        }
        if (config.isUseSSL()) {
            props.put("ssl", "true");
        }
        // ClickHouse 0.11.x 客户端对未知属性会直接拒绝，超时与扩展参数统一由 JDBC URL 承载
        return props;
    }
}