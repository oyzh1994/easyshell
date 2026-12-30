package cn.oyzh.easyshell.iris;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.util.Properties;

/**
 * InterSystems IRIS连接管理器
 * <p>
 * IRIS 按命名空间（namespace）隔离连接：{@code jdbc:IRIS://host:port/<namespace>}。
 * 连接池按命名空间名缓存连接，跨命名空间查询直接获取对应命名空间连接，避免切换连接串全局状态。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        String namespace = dbName;
        if (StringUtil.isBlank(namespace)) {
            namespace = this.config.getDatabase();
        }
        if (StringUtil.isBlank(namespace)) {
            namespace = "USER";
        }
        String host = this.getConnectionString() + "/" + namespace;
        Properties props = new Properties();
        props.put("user", StringUtil.isNotBlank(user) ? user : this.config.getUser());
        props.put("password", StringUtil.isNotBlank(password) ? password : this.config.getPassword());
        int connectTimeout = this.config.getConnectTimeout();
        if (connectTimeout > 0) {
            props.put("loginTimeout", String.valueOf(Math.max(1, connectTimeout)));
        }
        String envs = this.config.getEnv();
        if (StringUtil.isNotBlank(envs)) {
            envs.lines().forEach(line -> {
                String[] split = line.split("=", 2);
                if (split.length == 2 && StringUtil.isNotBlank(split[0])) {
                    props.put(split[0].trim(), split[1].trim());
                }
            });
        }
        JulLog.info("init IRIS connection url: {} user: {}", host, props.getProperty("user"));
        return this.openConnection(host, props);
    }

    @Override
    public String getConnectionString() {
        return "jdbc:IRIS://" + this.config.getHost() + ":" + this.config.getPort();
    }
}
