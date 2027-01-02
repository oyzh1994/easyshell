package cn.oyzh.easyshell.trino;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Properties;

/**
 * Trino 连接管理器。
 * <p>
 * 独立于通用 JDBC 兼容模式：连接按 catalog + schema 划分，使用 Trino JDBC 驱动
 * （{@code io.trino.jdbc.TrinoDriver}）；连接失效后由父类 {@code DBConnManager}
 * 检测并回调本类重建连接。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        return this.initConnection(dbName, null, user, password);
    }

    @Override
    protected Connection initConnection(String database, String schema, String user, String password) throws Exception {
        ShellTrinoConnConfig config = this.trinoConfig();
        String catalog = StringUtil.isNotBlank(database) ? database : ShellTrinoHelper.DEFAULT_CATALOG;
        String schemaName = StringUtil.isNotBlank(schema) ? schema : null;
        String url = ShellTrinoHelper.connectionUrl(config, catalog, schemaName);
        return this.openConnection(url, this.buildProperties(config, user, password));
    }

    /**
     * 构造 Trino JDBC 连接属性。
     *
     * @param config   连接配置
     * @param user     用户名
     * @param password 密码
     * @return 连接属性
     */
    private Properties buildProperties(ShellTrinoConnConfig config, String user, String password) {
        Properties props = new Properties();
        props.put("user", StringUtil.blankToDefault(StringUtil.isNotBlank(user) ? user : config.getUser(), ShellTrinoHelper.DEFAULT_USER));
        String pass = StringUtil.isNotBlank(password) ? password : config.getPassword();
        if (pass != null) {
            props.put("password", pass);
        }
        if (config.isUseSSL()) {
            props.put("SSL", "true");
        }
        // 会话参数按行 key=value 追加
        for (String[] item : ShellTrinoHelper.parseEnvironment(config.getEnv())) {
            props.put(item[0], item[1]);
        }
        for (Map.Entry<Object, Object> entry : props.entrySet()) {
            JulLog.debug("connect prop: {}={}", entry.getKey(),
                    "password".equalsIgnoreCase(String.valueOf(entry.getKey())) ? "******" : entry.getValue());
        }
        return props;
    }

    /**
     * 获取 Trino 连接配置
     *
     * @return 连接配置
     */
    public ShellTrinoConnConfig trinoConfig() {
        if (!(this.config instanceof ShellTrinoConnConfig trinoConfig)) {
            throw new IllegalStateException("Trino connection config is not initialized");
        }
        return trinoConfig;
    }

    @Override
    public String getConnectionString() {
        ShellTrinoConnConfig config = this.config instanceof ShellTrinoConnConfig trinoConfig ? trinoConfig : null;
        return config == null ? null : ShellTrinoHelper.connectionUrl(config);
    }

    @Override
    public boolean isValid(Connection connection) throws SQLException {
        try {
            if (connection == null || connection.isClosed()) {
                return false;
            }
            int timeout = this.getConfig() == null ? 1 : Math.max(1, this.getConnectTimeout());
            if (connection.isValid(timeout)) {
                return true;
            }
            try (Statement statement = connection.createStatement()) {
                statement.execute("SELECT 1");
                return true;
            }
        } catch (Exception ex) {
            return false;
        }
    }
}
