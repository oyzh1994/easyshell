package cn.oyzh.easyshell.phoenix;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;

import java.util.Properties;

/**
 * Phoenix 连接辅助工具。
 * <p>
 * 负责 JDBC URL、默认连接配置与环境参数构建。Phoenix 通过 Phoenix Query Server
 * 的瘦客户端接入（Avatica 协议，默认端口 8765），单个连接通过
 * {@code Connection.setSchema} 切换模式；环境参数按每行 {@code key=value}
 * 解析并作为 URL 参数透传给驱动。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellPhoenixHelper {

    /**
     * Phoenix JDBC URL 前缀
     */
    public static final String URL_PREFIX = "jdbc:phoenix:thin:url=";

    /**
     * 默认端口
     */
    public static final int DEFAULT_PORT = 8765;

    /**
     * 默认模式（Phoenix 默认模式没有名字，界面以 DEFAULT 表示，SQL 中省略模式限定）
     */
    public static final String DEFAULT_SCHEMA = "DEFAULT";

    /**
     * 逻辑目录名称
     */
    public static final String DEFAULT_DATABASE = "phoenix";

    /**
     * 默认序列化方式
     */
    public static final String DEFAULT_SERIALIZATION = "PROTOBUF";

    private ShellPhoenixHelper() {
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
     * 构建基础 JDBC URL（不含环境参数）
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
        String scheme = connect != null && connect.isSSLMode() ? "https" : "http";
        return URL_PREFIX + scheme + "://" + host + ":" + port + ";serialization=" + DEFAULT_SERIALIZATION;
    }

    /**
     * 构建连接配置
     *
     * @param connect 连接
     * @return 连接配置
     */
    public static ShellPhoenixConnConfig connConfig(ShellConnect connect) {
        ShellPhoenixConnConfig config = new ShellPhoenixConnConfig();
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
        String env = connect == null ? null : connect.getEnvironment();
        config.setUrl(appendEnvironment(jdbcUrl(connect), env));
        if (connect != null) {
            config.setEnv(env);
            config.setConnectTimeout(Math.max(1, connect.connectTimeOutMs() / 1000));
            config.setUseSSL(connect.isSSLMode());
            ShellDBProviderConfig.apply(config, connect, ShellPrototype.PHOENIX);
        }
        return config;
    }

    /**
     * 追加环境参数到 JDBC URL。
     *
     * @param url 基础 URL
     * @param env 环境文本
     * @return 完整 URL
     */
    public static String appendEnvironment(String url, String env) {
        if (StringUtil.isBlank(env)) {
            return url;
        }
        StringBuilder builder = new StringBuilder(url);
        String current = builder.toString();
        for (String line : env.lines().toList()) {
            String value = line.trim();
            if (value.isEmpty() || value.startsWith("#")) {
                continue;
            }
            int index = value.indexOf('=');
            if (index <= 0) {
                throw new IllegalArgumentException("Invalid Phoenix environment line: " + line);
            }
            String key = value.substring(0, index).trim();
            String val = value.substring(index + 1).trim();
            if (!current.contains(";" + key + "=") && !current.contains("?" + key + "=")) {
                builder.append(';').append(key).append('=').append(val);
                current = builder.toString();
            }
        }
        return builder.toString();
    }

    /**
     * 构建连接属性
     *
     * @param config 连接配置
     * @return 连接属性
     */
    public static Properties connectionProperties(ShellPhoenixConnConfig config) {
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
        return properties;
    }
}
