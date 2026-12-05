package cn.oyzh.easyshell.db2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.fx.db.conn.DBConnConfig;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Properties;

/**
 * DB2 LUW连接管理器。
 *
 * <p>URL固定为 {@code jdbc:db2://host:port/database}，SSL通过JCC属性开启。
 * Schema仅作为运行时上下文，不对应连接配置字段。</p>
 *
 * @author oyzh
 * @since 2026-11-18
 */
public class ShellDb2ConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String schema, String user, String password) throws Exception {
        DBConnConfig config = this.getConfig();
        Properties properties = new Properties();
        properties.setProperty("user", StringUtil.blankToDefault(user, config.getUser()));
        properties.setProperty("password", StringUtil.blankToDefault(password, config.getPassword()));
        // JCC 的连接超时单位为秒
        properties.setProperty("connectTimeout", String.valueOf(Math.max(1, config.getConnectTimeout())));
        if (config.isUseSSL()) {
            // SSL总开关，其余信任库参数（sslTrustStoreLocation、sslTrustStorePassword、
            // sslTrustStoreType）通过下方的环境参数逐行注入，避免表单出现驱动专属输入项
            properties.setProperty("sslConnection", "true");
        }

        String envs = config.getEnv();
        if (StringUtil.isNotBlank(envs)) {
            envs.lines()
                    .map(String::trim)
                    .filter(line -> !line.isBlank() && !line.startsWith("#"))
                    .forEach(line -> {
                        int index = line.indexOf('=');
                        if (index > 0) {
                            properties.setProperty(line.substring(0, index).trim(), line.substring(index + 1).trim());
                        }
                    });
        }

        ShellDb2ProxyTunnel proxyTunnel = null;
        try {
            proxyTunnel = this.configureProxy(config);
            String connectionString = buildConnectionString(config);
            for (Map.Entry<Object, Object> entry : properties.entrySet()) {
                if (!"password".equalsIgnoreCase(String.valueOf(entry.getKey()))) {
                    JulLog.info("db2 connect prop: {}={}", entry.getKey(), entry.getValue());
                }
            }
            Connection connection = this.openConnection(connectionString, properties);
            if (StringUtil.isNotBlank(schema)) {
                this.useSchema(connection, schema);
            }
            return proxyTunnel == null ? connection : ShellDb2ConnectionWrapper.wrap(connection, proxyTunnel);
        } catch (SQLException | RuntimeException ex) {
            closeQuietly(proxyTunnel);
            throw ex;
        } catch (Exception ex) {
            closeQuietly(proxyTunnel);
            throw new SQLException("Failed to initialize DB2 connection", ex);
        }
    }

    @Override
    public String getConnectionString() {
        return buildConnectionString(this.getConfig());
    }

    /**
     * 生成DB2 JDBC URL。
     *
     * @param config 连接配置
     * @return JDBC URL
     */
    public static String buildConnectionString(DBConnConfig config) {
        String database = StringUtil.blankToDefault(config.getDatabase(), "").strip();
        // 允许直接粘贴完整URL，便于排查连接问题
        if (database.regionMatches(true, 0, "jdbc:db2:", 0, 9)) {
            return database;
        }
        return "jdbc:db2://" + config.getHost() + ":" + config.getPort() + "/"
                + database.replaceFirst("^/+", "");
    }

    /**
     * 获取configureProxy
     *
     * @param config 配置
     * @return 处理结果
     * @throws SQLException 异常
     */
    private ShellDb2ProxyTunnel configureProxy(DBConnConfig config) throws SQLException {
        String type = config.getProxyType();
        if (StringUtil.isBlank(config.getProxyHost()) || config.getProxyPort() == null || config.getProxyPort() <= 0) {
            return null;
        }
        if (!isSocksProxy(type) && !"http".equalsIgnoreCase(type)) {
            throw new SQLException("Unsupported DB2 proxy protocol: " + type);
        }
        boolean authentication = StringUtil.isNotBlank(config.getProxyUser()) || StringUtil.isNotBlank(config.getProxyPassword());
        // 无认证的SOCKS代理可直接交给JCC；HTTP和带认证的代理统一走本地隧道
        if (!authentication && isSocksProxy(type)) {
            return null;
        }
        ShellDb2ProxyTunnel tunnel = new ShellDb2ProxyTunnel(this.createProxyConfig(config),
                Math.max(1, config.getConnectTimeout()) * 1000);
        try {
            InetSocketAddress endpoint = tunnel.start();
            // 通过JCC的SOCKS能力连接本地隧道端口
            System.setProperty("socksProxyHost", endpoint.getHostString());
            System.setProperty("socksProxyPort", String.valueOf(endpoint.getPort()));
            return tunnel;
        } catch (IOException | RuntimeException ex) {
            closeQuietly(tunnel);
            throw new SQLException("Failed to start DB2 proxy tunnel", ex);
        }
    }

    /**
     * 创建Proxy配置
     *
     * @param config 配置
     * @return 处理结果
     */
    private ShellProxyConfig createProxyConfig(DBConnConfig config) {
        ShellProxyConfig proxyConfig = new ShellProxyConfig();
        proxyConfig.setProtocol(config.getProxyType());
        proxyConfig.setHost(config.getProxyHost());
        proxyConfig.setPort(config.getProxyPort());
        proxyConfig.setUser(config.getProxyUser());
        proxyConfig.setPassword(config.getProxyPassword());
        proxyConfig.setAuthType(
                StringUtil.isNotBlank(config.getProxyUser()) || StringUtil.isNotBlank(config.getProxyPassword())
                        ? "password" : "none"
        );
        return proxyConfig;
    }

    /**
     * 判断是否为SocksProxy
     *
     * @param type 类型
     * @return 是否满足条件
     */
    private static boolean isSocksProxy(String type) {
        return StringUtil.equalsAnyIgnoreCase(type, "socks", "socks4", "socks5");
    }

    /**
     * 关闭Quietly
     *
     * @param closeable 参数
     */
    private static void closeQuietly(AutoCloseable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (Exception ignored) {
        }
    }

    /**
     * 执行useSchema处理
     *
     * @param connection 连接
     * @param schema 参数
     * @throws SQLException 异常
     */
    private void useSchema(Connection connection, String schema) throws SQLException {
        String normalized = schema.trim();
        if (normalized.isEmpty() || normalized.length() > 128 || normalized.indexOf('\0') >= 0) {
            throw new SQLException("Invalid DB2 schema name: " + schema);
        }
        // DB2使用SET CURRENT SCHEMA，而不是Oracle的ALTER SESSION
        String sql = "SET CURRENT SCHEMA " + quoteIdentifier(normalized);
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    /**
     * 按DB2规则引用标识符：双引号内部双写转义。
     *
     * @param identifier 标识符
     * @return 引用后的标识符
     */
    public static String quoteIdentifier(String identifier) {
        String value = identifier;
        if (value.length() > 1 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
