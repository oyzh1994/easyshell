package cn.oyzh.easyshell.phoenix;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Phoenix 连接管理器。
 * <p>
 * 独立于通用 JDBC 兼容模式：通过 phoenix-queryserver-client 的瘦客户端驱动按
 * {@code jdbc:phoenix:thin:url=http://host:port;serialization=PROTOBUF} 建立连接，
 * 单连接即可通过 {@code Connection.setSchema} 切换模式。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellPhoenixConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String name, String user, String password) throws Exception {
        ShellPhoenixConnConfig config = this.phoenixConfig();
        Properties props = ShellPhoenixHelper.connectionProperties(config);
        if (StringUtil.isNotBlank(user)) {
            props.put("user", user);
        }
        if (password != null) {
            props.put("password", password);
        }
        return this.openConnection(config.getUrl(), props);
    }

    /**
     * 获取 Phoenix 连接配置
     *
     * @return 连接配置
     */
    public ShellPhoenixConnConfig phoenixConfig() {
        if (!(this.config instanceof ShellPhoenixConnConfig phoenixConfig)) {
            throw new IllegalStateException("Phoenix connection config is not initialized");
        }
        return phoenixConfig;
    }

    @Override
    public String getConnectionString() {
        return this.phoenixConfig().getUrl();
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
