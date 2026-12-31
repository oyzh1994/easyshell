package cn.oyzh.easyshell.cratedb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;

import java.util.Properties;

/**
 * CrateDB 连接辅助工具。
 * <p>
 * 负责 JDBC URL、默认连接配置与环境参数构建。CrateDB 兼容 PostgreSQL 线协议，
 * 默认端口 5432，单目录 {@code crate}、默认模式 {@code doc}；环境参数按每行
 * {@code key=value} 解析为连接属性透传给驱动。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellCrateDBHelper {

    /**
     * CrateDB JDBC URL 前缀
     */
    public static final String URL_PREFIX = "jdbc:crate://";

    /**
     * 默认端口
     */
    public static final int DEFAULT_PORT = 5432;

    /**
     * 默认模式
     */
    public static final String DEFAULT_SCHEMA = "doc";

    /**
     * 目录名称
     */
    public static final String DEFAULT_DATABASE = "crate";

    private ShellCrateDBHelper() {
    }

    /**
     * 默认环境参数
     *
     * @return 环境文本
     */
    public static String defaultEnvironment() {
        return "";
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
        return URL_PREFIX + host + ":" + port + "/";
    }

    /**
     * 构建连接配置
     *
     * @param connect 连接
     * @return 连接配置
     */
    public static ShellCrateDBConnConfig connConfig(ShellConnect connect) {
        ShellCrateDBConnConfig config = new ShellCrateDBConnConfig();
        String host = connect == null ? "127.0.0.1" : connect.hostIp();
        int port = connect == null ? DEFAULT_PORT : connect.hostPort();
        if (port <= 0) {
            port = DEFAULT_PORT;
        }
        config.setHost(host);
        config.setPort(port);
        config.setDatabase(DEFAULT_DATABASE);
        config.setDefaultSchema(DEFAULT_SCHEMA);
        config.setUser(connect == null ? null : connect.getUser());
        config.setPassword(connect == null ? null : connect.getPassword());
        config.setUrl(jdbcUrl(connect));
        if (connect != null) {
            config.setEnv(connect.getEnvironment());
            config.setConnectTimeout(Math.max(1, connect.connectTimeOutMs() / 1000));
            config.setUseSSL(connect.isSSLMode());
            ShellDBProviderConfig.apply(config, connect, ShellPrototype.CRATEDB);
        }
        return config;
    }

    /**
     * 构建连接属性
     *
     * @param config 连接配置
     * @return 连接属性
     */
    public static Properties connectionProperties(ShellCrateDBConnConfig config) {
        Properties properties = new Properties();
        if (config == null) {
            return properties;
        }
        if (StringUtil.isNotBlank(config.getUser())) {
            properties.put("user", config.getUser());
        }
        if (config.getPassword() != null) {
            properties.put("password", config.getPassword());
        }
        if (config.isUseSSL()) {
            properties.put("ssl", "true");
            properties.put("sslmode", "require");
        }
        properties.put("connectTimeout", String.valueOf(Math.max(1, config.getConnectTimeout())));
        // 环境参数按 key=value 透传给驱动，保留用户显式配置
        String env = config.getEnv();
        if (StringUtil.isNotBlank(env)) {
            for (String line : env.lines().toList()) {
                String value = line.trim();
                if (value.isEmpty() || value.startsWith("#")) {
                    continue;
                }
                int index = value.indexOf('=');
                if (index <= 0) {
                    throw new IllegalArgumentException("Invalid CrateDB environment line: " + line);
                }
                String key = value.substring(0, index).trim();
                String val = value.substring(index + 1).trim();
                properties.setProperty(key, val);
            }
        }
        return properties;
    }
}
