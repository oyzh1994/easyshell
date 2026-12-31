package cn.oyzh.easyshell.cratedb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * CrateDB 连接管理器。
 * <p>
 * 独立于通用 JDBC 兼容模式：通过 crate-jdbc 驱动按 {@code jdbc:crate://host:port/} 建立连接，
 * 单连接即可通过会话 search_path 切换模式。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String name, String user, String password) throws Exception {
        ShellCrateDBConnConfig config = this.crateDBConfig();
        Properties props = ShellCrateDBHelper.connectionProperties(config);
        if (StringUtil.isNotBlank(user)) {
            props.put("user", user);
        }
        if (password != null) {
            props.put("password", password);
        }
        return this.openConnection(config.getUrl(), props);
    }

    /**
     * 获取 CrateDB 连接配置
     *
     * @return 连接配置
     */
    public ShellCrateDBConnConfig crateDBConfig() {
        if (!(this.config instanceof ShellCrateDBConnConfig crateDBConfig)) {
            throw new IllegalStateException("CrateDB connection config is not initialized");
        }
        return crateDBConfig;
    }

    @Override
    public String getConnectionString() {
        return this.crateDBConfig().getUrl();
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
