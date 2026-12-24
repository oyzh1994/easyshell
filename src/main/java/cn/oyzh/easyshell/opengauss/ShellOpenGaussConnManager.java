package cn.oyzh.easyshell.opengauss;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.util.Map;
import java.util.Properties;
import java.sql.SQLException;

/**
 * OpenGauss连接管理器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOpenGaussConnManager extends DBConnManager {

    /**
     * 获取配置的默认库名称
     *
     * @return 库名称
     */
    public String defaultDatabase() {
        if (this.config != null && StringUtil.isNotBlank(this.config.getDatabase())) {
            return this.config.getDatabase();
        }
        return "postgres";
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
        // OpenGauss一个连接对应一个数据库，数据库名优先取传入值，其次取配置值，最后使用postgres
        String database = dbName;
        if (StringUtil.isBlank(database)) {
            database = this.config.getDatabase();
        }
        if (StringUtil.isBlank(database)) {
            database = "postgres";
        }
        String host = this.getConnectionString() + database;
        Properties props = new Properties();
        props.put("user", StringUtil.isNotBlank(user) ? user : this.config.getUser());
        props.put("password", StringUtil.isNotBlank(password) ? password : this.config.getPassword());
        // 连接超时（OpenGauss的connectTimeout单位为秒）
        int connectTimeout = Math.max(1, this.config.getConnectTimeout());
        props.put("connectTimeout", String.valueOf(connectTimeout));
        props.put("loginTimeout", String.valueOf(connectTimeout));
        // SSL
        if (this.config.isUseSSL()) {
            props.put("sslmode", "require");
        }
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
            props.put("socketFactoryArg", ShellOpenGaussProxySocketFactory.buildArg(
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
        // openGauss驱动不允许 batchMode 与 reWriteBatchedInserts 同时为 true：
        // 旧版本连接里保存的默认环境可能仍带有 reWriteBatchedInserts=true，未显式关闭 batchMode 时忽略该项，保留驱动原生的批量绑定
        String batchMode = null;
        String rewriteKey = null;
        for (String key : props.stringPropertyNames()) {
            if ("batchMode".equalsIgnoreCase(key)) {
                batchMode = props.getProperty(key);
            } else if ("reWriteBatchedInserts".equalsIgnoreCase(key)) {
                rewriteKey = key;
            }
        }
        if (rewriteKey != null && "true".equalsIgnoreCase(props.getProperty(rewriteKey))
                && (batchMode == null || !"off".equalsIgnoreCase(batchMode))) {
            JulLog.warn("openGauss环境参数 batchMode 与 reWriteBatchedInserts 冲突，已忽略 {}", rewriteKey);
            props.remove(rewriteKey);
        }
        // 打印信息
        for (Map.Entry<Object, Object> entry : props.entrySet()) {
            JulLog.info("connect prop: {}={}", entry.getKey(), entry.getValue());
        }
        // 创建数据库连接
        Connection connection = this.openConnection(host, props);
        // 打印信息
        Properties info = connection.getClientInfo();
        for (Map.Entry<Object, Object> entry : info.entrySet()) {
            JulLog.info("connect info: {}={}", entry.getKey(), entry.getValue());
        }
        return connection;
    }

    @Override
    public String getConnectionString() {
        return "jdbc:opengauss://" + this.config.getHost() + ":" + this.config.getPort() + "/";
    }

    /**
     * OpenGauss 的 PostgreSQL 系驱动在 isValid 中复用带 queryTimeout 的 PreparedStatement，
     * 其 killTimerTask 偶发与当前线程互锁导致连接校验永久挂起；连接校验改用轻量 isClosed 判断，
     * 语句执行期的真实异常照常抛出，不会伪装连接成功。
     */
    @Override
    public boolean isValid(Connection connection) throws SQLException {
        return connection != null && !connection.isClosed();
    }
}
