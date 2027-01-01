package cn.oyzh.easyshell.cockroachdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import java.util.Properties;

/**
 * CockroachDB连接管理器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBConnManager extends DBConnManager {

    /**
     * 获取配置的默认库名称
     *
     * @return 库名称
     */
    public String defaultDatabase() {
        if (this.config != null && StringUtil.isNotBlank(this.config.getDatabase())) {
            return this.config.getDatabase();
        }
        return "defaultdb";
    }

    @Override
    public Connection connection(String schema) throws Exception {
        if (StringUtil.isBlank(schema)) {
            return super.connection();
        }
        return super.connection(null, schema);
    }

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        // CockroachDB一个连接对应一个数据库，数据库名优先取传入值，其次取配置值，最后使用defaultdb
        String database = dbName;
        if (StringUtil.isBlank(database)) {
            database = this.config.getDatabase();
        }
        if (StringUtil.isBlank(database)) {
            database = "defaultdb";
        }
        String host = this.getConnectionString() + database;
        Properties props = new Properties();
        props.put("user", StringUtil.isNotBlank(user) ? user : this.config.getUser());
        props.put("password", StringUtil.isNotBlank(password) ? password : this.config.getPassword());
        // 连接超时（CockroachDB的connectTimeout单位为秒）
        int connectTimeout = Math.max(1, this.config.getConnectTimeout());
        props.put("connectTimeout", String.valueOf(connectTimeout));
        props.put("loginTimeout", String.valueOf(connectTimeout));
        // SSL：CockroachDB 线协议为 PostgreSQL，未启用SSL时显式禁用，避免驱动先尝试SSL再回退
        props.put("sslmode", this.config.isUseSSL() ? "require" : "disable");
        // 代理配置
        if (StringUtil.isNotBlank(this.config.getSocketFactory())) {
            ShellProxyConfig proxyConfig = new ShellProxyConfig();
            proxyConfig.setProtocol(this.config.getProxyType());
            proxyConfig.setHost(this.config.getProxyHost());
            proxyConfig.setPort(this.config.getProxyPort());
            proxyConfig.setUser(this.config.getProxyUser());
            proxyConfig.setPassword(this.config.getProxyPassword());
            // isPasswordAuth() 判的是 authType 字段，不设就不会向代理下发凭据
            proxyConfig.setAuthType(
                    StringUtil.isNotBlank(this.config.getProxyUser()) || StringUtil.isNotBlank(this.config.getProxyPassword())
                            ? "password" : "none"
            );
            props.put("socketFactory", this.config.getSocketFactory());
            props.put("socketFactoryArg", ShellCockroachDBProxySocketFactory.buildArg(
                    proxyConfig,
                    Math.max(1, this.config.getConnectTimeout()) * 1000,
                    this.config.getHost(),
                    this.config.getPort()
            ));
        }
        // 自定义环境参数设置
        String envs = this.config.getEnv();
        if (StringUtil.isNotBlank(envs)) {
            envs.lines().forEach(line -> {
                String[] split = line.split("=", 2);
                if (split.length == 2) {
                    props.put(split[0].trim(), split[1].trim());
                }
            });
        }
        // Print connection properties with credentials masked.
        for (Map.Entry<Object, Object> entry : props.entrySet()) {
            Object value = entry.getValue();
            String key = String.valueOf(entry.getKey());
            if ("password".equalsIgnoreCase(key) || "socketFactoryArg".equalsIgnoreCase(key)) {
                value = "******";
            }
            JulLog.info("connect prop: {}={}", key, value);
        }
        // 创建数据库连接
        Connection connection = this.openConnection(host, props);
        // Print client info with credentials masked.
        Properties info = connection.getClientInfo();
        for (Map.Entry<Object, Object> entry : info.entrySet()) {
            Object value = entry.getValue();
            String key = String.valueOf(entry.getKey());
            if ("password".equalsIgnoreCase(key) || "socketFactoryArg".equalsIgnoreCase(key)) {
                value = "******";
            }
            JulLog.info("connect info: {}={}", key, value);
        }
        return connection;
    }

    @Override
    public String getConnectionString() {
        return "jdbc:postgresql://" + this.config.getHost() + ":" + this.config.getPort() + "/";
    }

    @Override
    public boolean isValid(Connection connection) throws SQLException {
        return connection != null && !connection.isClosed();
    }
}
