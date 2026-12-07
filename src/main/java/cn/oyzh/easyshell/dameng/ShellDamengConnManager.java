package cn.oyzh.easyshell.dameng;


import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;
import java.util.Map;
import java.util.Properties;


/**
 * 达梦连接管理器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDamengConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        // 达梦没有库名路径段，URL 里的路径被驱动当作「默认模式」解析：
        // jdbc:dm://host:port/SYS 连上后 CURRENT_SCHID 即为 SYS（已实测），因此这里传入的
        // dbName 实际是模式名；等价写法是连接属性 ?schema=XXX
        String host = this.getConnectionString();
        if (dbName != null) {
            host += dbName;
        }
        Properties props = new Properties();
        props.put("user", config.getUser());
        props.put("password", config.getPassword());
        // 自定义环境参数设置
        String envs = this.config.getEnv();
        if (StringUtil.isNotBlank(envs)) {
            envs.lines().forEach(line -> {
                String[] split = line.split("=");
                props.put(split[0].trim(), split[1].trim());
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
        return "jdbc:dm://" + this.config.getHost() + ":" + this.config.getPort() + "/";
    }
}
