package cn.oyzh.easyshell.influxdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;

/**
 * InfluxDB 连接管理器。
 * <p>
 * 独立于通用 JDBC 兼容模式：使用外置 InfluxDB JDBC 驱动
 * （{@value ShellInfluxdbHelper#DRIVER_CLASS}）通过 JDBC API 执行 InfluxQL；
 * 连接失效后由父类 {@code DBConnManager} 检测并回调本类重建连接。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        ShellInfluxdbConnConfig config = this.influxdbConfig();
        String url = ShellInfluxdbHelper.connectionUrl(config);
        String database = StringUtil.blankToDefault(dbName,
                StringUtil.blankToDefault(config.getDatabase(), ShellInfluxdbHelper.DEFAULT_DATABASE));
        Properties props = new Properties();
        props.put("user", StringUtil.blankToDefault(user,
                StringUtil.blankToDefault(config.getUser(), ShellInfluxdbHelper.DEFAULT_USER)));
        props.put("password", password == null ? ShellInfluxdbHelper.DEFAULT_PASSWORD : password);
        props.put("database", database);
        // 环境参数按行 key=value 追加，驱动可选属性由用户显式覆盖
        for (Map.Entry<Object, Object> entry : ShellJdbcHelper.parseEnvironment(config.getEnv()).entrySet()) {
            props.put(entry.getKey(), entry.getValue());
        }
        return this.openConnection(url, props);
    }

    /**
     * 获取 InfluxDB 连接配置
     *
     * @return 连接配置
     */
    public ShellInfluxdbConnConfig influxdbConfig() {
        if (!(this.config instanceof ShellInfluxdbConnConfig influxdbConfig)) {
            throw new IllegalStateException("InfluxDB connection config is not initialized");
        }
        return influxdbConfig;
    }

    @Override
    public String getConnectionString() {
        if (!(this.config instanceof ShellInfluxdbConnConfig config)) {
            return null;
        }
        return ShellInfluxdbHelper.connectionUrl(config);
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
