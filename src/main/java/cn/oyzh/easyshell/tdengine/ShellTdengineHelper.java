package cn.oyzh.easyshell.tdengine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;

import java.util.Properties;

/**
 * TDengine 连接辅助工具。
 * <p>
 * TDengine 通过 taosAdapter 的 WebSocket 接口接入，默认端口 6041，
 * 连接 URL 形如 {@code jdbc:TAOS-WS://host:port/database}；
 * 连接未指定数据库时 URL 不携带库名，可在连接后切换数据库。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellTdengineHelper {

    /**
     * TDengine JDBC URL 前缀
     */
    public static final String URL_PREFIX = "jdbc:TAOS-WS://";

    /**
     * 默认 HTTP 端口
     */
    public static final int DEFAULT_PORT = 6041;

    /**
     * 默认用户名
     */
    public static final String DEFAULT_USER = "root";

    /**
     * 默认密码
     */
    public static final String DEFAULT_PASSWORD = "taosdata";

    private ShellTdengineHelper() {
    }

    /**
     * 默认连接环境
     *
     * @return 连接环境
     */
    public static String defaultEnvironment() {
        return "";
    }

    /**
     * 获取连接配置的数据库名称
     *
     * @param connect 连接
     * @return 数据库名称，未指定时返回 null
     */
    public static String databaseName(ShellConnect connect) {
        if (connect == null || StringUtil.isBlank(connect.getDatabase())) {
            return null;
        }
        return connect.getDatabase().trim();
    }

    /**
     * 构建基础 JDBC URL（不含用户信息）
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
        String database = databaseName(connect);
        return URL_PREFIX + host + ":" + port + (database == null ? "" : "/" + database);
    }

    /**
     * 构建连接配置
     *
     * @param connect 连接
     * @return 连接配置
     */
    public static ShellTdengineConnConfig connConfig(ShellConnect connect) {
        ShellTdengineConnConfig config = new ShellTdengineConnConfig();
        config.setHost(connect == null ? "127.0.0.1" : connect.hostIp());
        config.setPort(connect == null ? DEFAULT_PORT : (connect.hostPort() > 0 ? connect.hostPort() : DEFAULT_PORT));
        config.setDatabase(databaseName(connect));
        config.setUser(connect == null ? null : connect.getUser());
        config.setPassword(connect == null ? null : connect.getPassword());
        config.setUrl(jdbcUrl(connect));
        if (connect != null) {
            config.setEnv(connect.getEnvironment());
            config.setConnectTimeout(Math.max(1, connect.connectTimeOutMs() / 1000));
            config.setUseSSL(connect.isSSLMode());
            ShellDBProviderConfig.apply(config, connect, ShellPrototype.TDENGINE);
        }
        return config;
    }

    /**
     * 构建连接属性
     *
     * @param config 连接配置
     * @return 连接属性
     */
    public static Properties connectionProperties(ShellTdengineConnConfig config) {
        Properties props = new Properties();
        if (config == null) {
            return props;
        }
        props.put("user", StringUtil.blankToDefault(config.getUser(), DEFAULT_USER));
        props.put("password", config.getPassword() == null ? DEFAULT_PASSWORD : config.getPassword());
        if (config.isUseSSL()) {
            props.put("useSSL", "true");
        }
        return props;
    }
}