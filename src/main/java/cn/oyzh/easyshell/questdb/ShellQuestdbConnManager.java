package cn.oyzh.easyshell.questdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;

/**
 * QuestDB 连接管理器。
 * <p>
 * 独立于通用 JDBC 兼容模式：单库单连接，使用 PostgreSQL 线协议驱动（{@code org.postgresql.Driver}）
 * 以 simple 查询模式连接 QuestDB；连接失效后由父类 {@code DBConnManager} 检测并回调本类重建连接。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        ShellQuestdbConnConfig config = this.questdbConfig();
        String url = ShellQuestdbHelper.connectionUrl(config);
        Properties props = new Properties();
        props.put("user", StringUtil.blankToDefault(config.getUser(), ShellQuestdbHelper.DEFAULT_USER));
        props.put("password", StringUtil.blankToDefault(config.getPassword(), ShellQuestdbHelper.DEFAULT_PASSWORD));
        props.put("connectTimeout", String.valueOf(Math.max(1, config.getConnectTimeout())));
        if (config.isUseSSL()) {
            props.put("sslmode", "require");
        }
        // 环境参数按行 key=value 追加（如 ApplicationName、tcpKeepAlive 等）
        for (String[] item : ShellQuestdbHelper.parseEnvironment(config.getEnv())) {
            props.put(item[0], item[1]);
        }
        for (Map.Entry<Object, Object> entry : props.entrySet()) {
            JulLog.info("connect prop: {}={}", entry.getKey(),
                    "password".equalsIgnoreCase(String.valueOf(entry.getKey())) ? "******" : entry.getValue());
        }
        return this.openConnection(url, props);
    }

    /**
     * 获取 QuestDB 连接配置
     *
     * @return 连接配置
     */
    public ShellQuestdbConnConfig questdbConfig() {
        if (!(this.config instanceof ShellQuestdbConnConfig questdbConfig)) {
            throw new IllegalStateException("QuestDB connection config is not initialized");
        }
        return this.config == null ? null : (ShellQuestdbConnConfig) this.config;
    }

    @Override
    public String getConnectionString() {
        ShellQuestdbConnConfig config = this.questdbConfig();
        return config == null ? null : ShellQuestdbHelper.connectionUrl(config);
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
