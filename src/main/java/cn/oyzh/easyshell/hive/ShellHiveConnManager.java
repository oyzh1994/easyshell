package cn.oyzh.easyshell.hive;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Properties;

/**
 * Hive 连接管理器。
 * <p>
 * 独立于通用 JDBC 兼容模式：每个数据库一条 HiveServer2 连接（连接按库划分），
 * 使用 Hive JDBC 驱动（{@code org.apache.hive.jdbc.HiveDriver}）；
 * 连接失效后由父类 {@code DBConnManager} 检测并回调本类重建连接。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        ShellHiveConnConfig config = this.hiveConfig();
        // 作用域数据库优先，否则使用配置中的默认数据库
        String database = StringUtil.isNotBlank(dbName) ? dbName : config.getDatabase();
        String url = ShellHiveHelper.connectionUrl(config, database);
        return this.openConnection(url, this.buildProperties(config, user, password));
    }

    /**
     * 构造 Hive JDBC 连接属性。
     *
     * @param config   连接配置
     * @param user     用户名
     * @param password 密码
     * @return 连接属性
     */
    private Properties buildProperties(ShellHiveConnConfig config, String user, String password) {
        Properties props = new Properties();
        props.put("user", StringUtil.blankToDefault(StringUtil.isNotBlank(user) ? user : config.getUser(), ShellHiveHelper.DEFAULT_USER));
        props.put("password", StringUtil.blankToDefault(StringUtil.isNotBlank(password) ? password : config.getPassword(), ShellHiveHelper.DEFAULT_PASSWORD));
        int timeout = Math.max(1, config.getConnectTimeout());
        props.put("connectTimeout", String.valueOf(timeout * 1000));
        props.put("socketTimeout", String.valueOf(timeout * 1000));
        // 会话参数按行 key=value 追加
        for (String[] item : ShellHiveHelper.parseEnvironment(config.getEnv())) {
            props.put(item[0], item[1]);
        }
        for (Map.Entry<Object, Object> entry : props.entrySet()) {
            JulLog.info("connect prop: {}={}", entry.getKey(),
                    "password".equalsIgnoreCase(String.valueOf(entry.getKey())) ? "******" : entry.getValue());
        }
        return props;
    }

    /**
     * 获取 Hive 连接配置
     *
     * @return 连接配置
     */
    public ShellHiveConnConfig hiveConfig() {
        if (!(this.config instanceof ShellHiveConnConfig hiveConfig)) {
            throw new IllegalStateException("Hive connection config is not initialized");
        }
        return hiveConfig;
    }

    @Override
    public String getConnectionString() {
        ShellHiveConnConfig config = this.config instanceof ShellHiveConnConfig hiveConfig ? hiveConfig : null;
        return config == null ? null : ShellHiveHelper.connectionUrl(config);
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
            // 部分 Hive JDBC 版本的 isValid 实现抛异常或不可用，降级为轻量探测
            try (Statement statement = connection.createStatement()) {
                statement.execute("SELECT 1");
                return true;
            }
        } catch (Exception ex) {
            return false;
        }
    }
}
