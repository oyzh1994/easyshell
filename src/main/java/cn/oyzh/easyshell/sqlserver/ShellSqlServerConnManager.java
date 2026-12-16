package cn.oyzh.easyshell.sqlserver;


import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.util.Map;
import java.util.Properties;


/**
 * SqlServer连接管理器
 * <p>
 * SQL Server 无法在连接层指定模式：驱动 {@code SQLServerConnection#setSchema} 是空实现
 * （只加一条“setSchema 无操作”的警告），服务端也没有 {@code SET SCHEMA}，
 * {@code DEFAULT_SCHEMA} 是数据库主体的属性而非会话状态。因此 {@code DBDialect.SQLSERVER}
 * 声明为按库划分连接：同一个库只用一条连接，连接里的会话模式始终是登录主体默认模式（通常 dbo），
 * 模式限定由语句层完成（{@code ShellDdlHelper#qualifySchema}，如 {@code [模式].[对象]}）。
 * <p>
 * 相应地，单参连接的语义与本类不再有模式含义：{@code connection(String)} 的参数是库名（与基类一致）。
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellSqlServerConnManager extends DBConnManager {

    // 已移除「按模式获取连接」的覆盖实现，待清理。
    // 移除原因：
    // 1. 基类 connection(String) 的单参语义是库名，而该覆盖把它当成模式名：降级为按库划分连接后，
    //    传入库名会被当作模式交给 initConnection(null, ...)，实际连到配置库（缺失时 master），
    //    还会以库名为键缓存一条连错库的连接。
    // 2. 即使参数真是模式名也不起作用：驱动 setSchema 是空操作，得到的是「缓存键写着某模式、
    //    会话仍是 dbo」的假作用域连接，且每个模式多开一条物理连接。
    //    现统一由基类按库名取连接，模式限定交给 ShellDdlHelper#qualifySchema。
    //    /**
    //     * 按模式获取连接
    //     * <p>
    //     * 注意：SQL Server 驱动不支持会话级默认模式，{@code setSchema} 是空实现（只加一条警告），
    //     * 因此这里拿到的连接会话仍然是登录默认模式（通常是 dbo）。模式限定必须在语句层完成
    //     * （{@code ShellDdlHelper#qualifySchema}），不要依赖本方法的“模式作用域”语义。
    //     *
    //     * @param schema 模式名称
    //     * @return 连接
    //     * @throws Exception 异常
    //     */
    //    @Override
    //    public Connection connection(String schema) throws Exception {
    //        if (StringUtil.isBlank(schema)) {
    //            return super.connection();
    //        }
    //        Connection connection = super.getConnection(schema);
    //        if (!this.isValid(connection)) {
    //            connection = this.initConnection(null, this.config.getUser(), this.config.getPassword());
    //            connection.setSchema(schema);
    //            this.addConnection(schema, connection);
    //            JulLog.info("initConnection for schema {}", schema);
    //        }
    //        connection.setAutoCommit(true);
    //        return connection;
    //    }

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        // SQL Server一个连接对应一个数据库，数据库名优先取传入值，其次取配置值，最后使用master
        String database = dbName;
        if (StringUtil.isBlank(database)) {
            database = this.config.getDatabase();
        }
        if (StringUtil.isBlank(database)) {
            database = "master";
        }
        String host = "jdbc:sqlserver://" + this.config.getHost() + ":" + this.config.getPort()
                + ";databaseName=" + this.escapePropertyValue(database);
        Properties props = new Properties();
        props.put("user", StringUtil.isNotBlank(user) ? user : this.config.getUser());
        props.put("password", StringUtil.isNotBlank(password) ? password : this.config.getPassword());
        // 连接超时（SQL Server的loginTimeout单位为秒）
        int connectTimeout = Math.max(1, this.config.getConnectTimeout());
        props.put("loginTimeout", String.valueOf(connectTimeout));
        props.put("applicationName", "EasyShell");
        props.put("encrypt", String.valueOf(this.config.isUseSSL()));
        props.put("trustServerCertificate", String.valueOf(!this.config.isUseSSL()));
        // 代理配置：mssql-jdbc 通过 socketFactoryClass/socketFactoryConstructorArg 实例化自定义工厂
        if (StringUtil.isNotBlank(this.config.getSocketFactory())) {
            ShellProxyConfig proxyConfig = new ShellProxyConfig();
            proxyConfig.setProtocol(this.config.getProxyType());
            proxyConfig.setHost(this.config.getProxyHost());
            proxyConfig.setPort(this.config.getProxyPort());
            proxyConfig.setUser(this.config.getProxyUser());
            proxyConfig.setPassword(this.config.getProxyPassword());
            proxyConfig.setAuthType(
                    StringUtil.isNotBlank(this.config.getProxyUser()) || StringUtil.isNotBlank(this.config.getProxyPassword())
                            ? "password" : "none"
            );
            props.put("socketFactoryClass", this.config.getSocketFactory());
            props.put("socketFactoryConstructorArg", ShellSqlServerProxySocketFactory.buildArg(
                    proxyConfig,
                    Math.max(1, connectTimeout) * 1000,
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
        return "jdbc:sqlserver://" + this.config.getHost() + ":" + this.config.getPort();
    }

    /**
     * 转义属性值
     *
     * @param value 值
     * @return 结果字符串
     */
    private String escapePropertyValue(String value) {
        return value.replace(";", ";;");
    }
}
