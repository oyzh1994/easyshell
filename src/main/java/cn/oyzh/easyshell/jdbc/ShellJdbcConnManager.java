package cn.oyzh.easyshell.jdbc;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;

/**
 * 通用 JDBC 连接管理器。
 * <p>
 * 基础连接使用连接配置中的完整 JDBC URL；按库/模式访问其它作用域时，
 * 库名通过替换 URL 中的库段（或 databaseName 参数）选择，模式通过 setSchema 切换。
 * 连接属性由用户环境的 key=value 决定，不做任何方言级加工。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellJdbcConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String name, String user, String password) throws Exception {
        ShellJdbcConnConfig jdbcConfig = this.jdbcConfig();
        String url = jdbcConfig.getUrl();
        if (StringUtil.isBlank(url)) {
            throw new IllegalArgumentException("JDBC URL is empty");
        }
        // name 为目标库（catalog）：与基础连接不同库时按库替换 URL 中的库名
        if (StringUtil.isNotBlank(name)) {
            url = ShellJdbcHelper.urlWithDatabase(url, name);
        }
        Properties props = new Properties();
        props.putAll(ShellJdbcHelper.parseEnvironment(jdbcConfig.getEnv()));
        if (StringUtil.isNotBlank(user) && !props.containsKey("user")) {
            props.setProperty("user", user);
        }
        if (StringUtil.isNotBlank(password) && !props.containsKey("password")) {
            props.setProperty("password", password);
        }
        for (Map.Entry<Object, Object> entry : props.entrySet()) {
            // 密码不落日志
            String key = String.valueOf(entry.getKey());
            JulLog.info("jdbc connect prop: {}={}", key,
                    key.equalsIgnoreCase("password") ? "******" : entry.getValue());
        }
        return this.openConnection(url, props);
    }

    /**
     * 初始化作用域连接（库 + 模式）。
     * <p>
     * 标准 JDBC 中库通过 URL/catalog 选择（由 {@link #initConnection(String, String, String)} 完成），
     * 模式通过 {@link Connection#setSchema(String)} 切换；部分驱动不支持 setSchema，
     * 此时忽略切换失败（SQL 中对象名已按模式限定）。
     *
     * @param database 库名称
     * @param schema   模式名称
     * @param user     用户名
     * @param password 密码
     * @return 连接
     * @throws Exception 异常
     */
    @Override
    protected Connection initConnection(String database, String schema, String user, String password) throws Exception {
        Connection connection = this.initConnection(database, user, password);
        if (connection != null && StringUtil.isNotBlank(schema)) {
            try {
                connection.setSchema(schema);
            } catch (Throwable ignored) {
                // 驱动不支持会话模式切换时忽略；对象名已按模式限定
            }
        }
        return connection;
    }

    /**
     * 获取通用 JDBC 连接配置。
     *
     * @return 连接配置
     */
    public ShellJdbcConnConfig jdbcConfig() {
        if (!(this.config instanceof ShellJdbcConnConfig jdbcConfig)) {
            throw new IllegalStateException("JDBC connection config is not initialized");
        }
        return jdbcConfig;
    }

    /**
     * openGauss / Kingbase 的 PostgreSQL 系驱动在 isValid 中复用带 queryTimeout 的 PreparedStatement，
     * 其 killTimerTask 偶发与当前线程互锁导致连接校验永久挂起；这些连接改用轻量 isClosed 判断，
     * 语句执行期的真实异常照常抛出，不会伪装连接成功。
     */
    @Override
    public boolean isValid(Connection connection) throws SQLException {
        if (connection == null || connection.isClosed()) {
            return false;
        }
        String url = this.jdbcConfig().getUrl();
        if (url != null && (url.startsWith("jdbc:opengauss:")
                || url.startsWith("jdbc:kingbase8:"))) {
            return true;
        }
        return super.isValid(connection);
    }

    @Override
    public String getConnectionString() {
        return this.jdbcConfig().getUrl();
    }
}
