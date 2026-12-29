package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * ClickHouse 连接管理器。
 * <p>
 * ClickHouse 按库划分连接：每个数据库名对应一条独立连接，
 * 连接 URL 指向该数据库，切换数据库即获取对应连接。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String name, String user, String password) throws Exception {
        ShellClickhouseConnConfig config = this.clickhouseConfig();
        String database = StringUtil.isBlank(name) ? config.getDatabase() : name;
        if (StringUtil.isBlank(database)) {
            database = ShellClickhouseHelper.DEFAULT_DATABASE;
        }
        StringBuilder urlBuilder = new StringBuilder(ShellClickhouseHelper.URL_PREFIX)
                .append(config.getHost()).append(":").append(config.getPort()).append("/")
                .append(encode(database)).append("?compress=0");
        String env = config.getEnv();
        if (StringUtil.isNotBlank(env)) {
            for (String line : env.lines().toList()) {
                String value = line.trim();
                if (value.isEmpty() || value.startsWith("#")) {
                    continue;
                }
                int index = value.indexOf('=');
                if (index > 0) {
                    String key = value.substring(0, index).trim();
                    String val = value.substring(index + 1).trim();
                    if (!"compress".equalsIgnoreCase(key)) {
                        urlBuilder.append("&").append(encode(key)).append("=").append(encode(val));
                    }
                }
            }
        }
        String url = urlBuilder.toString();
        Properties props = ShellClickhouseHelper.connectionProperties(config);
        props.put("user", StringUtil.isNotBlank(user) ? user : StringUtil.blankToDefault(config.getUser(), "default"));
        if (StringUtil.isNotBlank(password)) {
            props.put("password", password);
        } else if (config.getPassword() != null) {
            props.put("password", config.getPassword());
        }
        return this.openConnection(url, props);
    }

    private static String encode(String value) {
        return value.replace("/", "%2F").replace(" ", "%20");
    }

    /**
     * 获取 ClickHouse 连接配置
     *
     * @return 连接配置
     */
    public ShellClickhouseConnConfig clickhouseConfig() {
        if (!(this.config instanceof ShellClickhouseConnConfig clickhouseConfig)) {
            throw new IllegalStateException("ClickHouse connection config is not initialized");
        }
        return clickhouseConfig;
    }

    @Override
    public String getConnectionString() {
        return this.clickhouseConfig().getUrl();
    }

    @Override
    public boolean isValid(Connection connection) throws SQLException {
        try {
            if (connection == null || connection.isClosed()) {
                return false;
            }
            int timeout = this.getConfig() == null ? 1 : Math.max(1, this.getConnectTimeout());
            return connection.isValid(timeout);
        } catch (Exception ex) {
            return false;
        }
    }
}