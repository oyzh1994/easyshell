package cn.oyzh.easyshell.firebird;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.util.Map;
import java.util.Properties;

/**
 * Firebird连接管理器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        String host = this.getConnectionString();
        String database = StringUtil.isNotBlank(this.config.getDatabase()) ? this.config.getDatabase() : dbName;
        if (StringUtil.isNotBlank(database)) {
            if (!database.startsWith("/")) {
                host += "/";
            }
            host += database;
        }
        if (host.contains("?")) {
            if (!host.toLowerCase().contains("charset=")) {
                host += "&charSet=UTF8";
            }
        } else {
            host += "?charSet=UTF8";
        }
        Properties props = new Properties();
        props.put("user", this.config.getUser());
        props.put("password", this.config.getPassword());
        String envs = this.config.getEnv();
        if (StringUtil.isNotBlank(envs)) {
            envs.lines().forEach(line -> {
                String[] split = line.split("=", 2);
                if (split.length == 2 && StringUtil.isNotBlank(split[0])) {
                    props.put(split[0].trim(), split[1].trim());
                }
            });
        }
        for (Map.Entry<Object, Object> entry : props.entrySet()) {
            JulLog.info("connect prop: {}={}", entry.getKey(), entry.getKey().equals("password") ? "******" : entry.getValue());
        }
        Connection connection = this.openConnection(host, props);
        Properties info = connection.getClientInfo();
        for (Map.Entry<Object, Object> entry : info.entrySet()) {
            JulLog.info("connect info: {}={}", entry.getKey(), entry.getValue());
        }
        return connection;
    }

    @Override
    public String getConnectionString() {
        return "jdbc:firebirdsql://" + this.config.getHost() + ":" + this.config.getPort() + "/";
    }
}