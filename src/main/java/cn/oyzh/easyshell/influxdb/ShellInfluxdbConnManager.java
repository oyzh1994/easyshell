package cn.oyzh.easyshell.influxdb;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.sql.Connection;

/**
 * InfluxDB 连接管理器。
 * <p>
 * InfluxDB 专用协议通过 HTTP API 访问，不持有 JDBC 连接；
 * 这里仅承载连接配置与 HTTP 地址，连接建立由 {@link ShellInfluxdbClient} 负责。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String dbName, String user, String password) throws Exception {
        throw new ShellException("InfluxDB uses the HTTP API instead of JDBC connections");
    }

    /**
     * 获取 InfluxDB 连接配置
     *
     * @return 连接配置
     */
    public ShellInfluxdbConnConfig influxdbConfig() {
        if (!(this.config instanceof ShellInfluxdbConnConfig influxdbConfig)) {
            throw new IllegalStateException("InfluxDB connection config is not initialized");
        }
        return influxdbConfig;
    }

    @Override
    public String getConnectionString() {
        if (!(this.config instanceof ShellInfluxdbConnConfig config)) {
            return null;
        }
        return ShellInfluxdbHelper.baseUrl(config);
    }
}
