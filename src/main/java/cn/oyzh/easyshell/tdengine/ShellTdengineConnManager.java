package cn.oyzh.easyshell.tdengine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * TDengine 连接管理器。
 * <p>
 * TDengine 按库划分连接：每个数据库名对应一条独立连接，
 * 连接 URL 指向该数据库，切换数据库即获取对应连接；
 * 未指定数据库时连接不带库名，可执行跨库元数据查询。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String name, String user, String password) throws Exception {
        ShellTdengineConnConfig config = this.tdengineConfig();
        StringBuilder urlBuilder = new StringBuilder(ShellTdengineHelper.URL_PREFIX)
                .append(config.getHost()).append(":").append(config.getPort());
        if (StringUtil.isNotBlank(name)) {
            urlBuilder.append("/").append(encode(name));
        }
        String env = config.getEnv();
        if (StringUtil.isNotBlank(env)) {
            boolean first = true;
            for (String line : env.lines().toList()) {
                String value = line.trim();
                if (value.isEmpty() || value.startsWith("#")) {
                    continue;
                }
                int index = value.indexOf('=');
                if (index > 0) {
                    String key = value.substring(0, index).trim();
                    String val = value.substring(index + 1).trim();
                    urlBuilder.append(first ? "?" : "&").append(encode(key)).append("=").append(encode(val));
                    first = false;
                }
            }
        }
        String url = urlBuilder.toString();
        Properties props = ShellTdengineHelper.connectionProperties(config);
        if (StringUtil.isNotBlank(user)) {
            props.put("user", user);
        }
        if (StringUtil.isNotBlank(password)) {
            props.put("password", password);
        }
        return this.openConnection(url, props);
    }

    private static String encode(String value) {
        return value.replace("%", "%25").replace("/", "%2F").replace(" ", "%20")
                .replace("?", "%3F").replace("&", "%26").replace("=", "%3D");
    }

    /**
     * 获取 TDengine 连接配置
     *
     * @return 连接配置
     */
    public ShellTdengineConnConfig tdengineConfig() {
        if (!(this.config instanceof ShellTdengineConnConfig tdengineConfig)) {
            throw new IllegalStateException("TDengine connection config is not initialized");
        }
        return tdengineConfig;
    }

    @Override
    public String getConnectionString() {
        return this.tdengineConfig().getUrl();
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