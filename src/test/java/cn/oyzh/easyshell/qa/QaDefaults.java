package cn.oyzh.easyshell.qa;

import java.util.Locale;
import java.util.Map;

/**
 * QA 真库端点默认凭据。
 * <p>各矩阵此前把密码/端口/用户兜底写死为 {@code ""}/{@code 0}，不传环境变量就必然
 * 连接失败，被误判成产品缺陷或假 SKIP。这里集中承载本机 docker 端点的默认值，
 * 仍允许通过 {@code <prefix>.host/port/user/password/database} 系统属性或
 * {@code <prefix>_HOST/PORT/USER/PASSWORD/DATABASE} 环境变量覆盖。</p>
 * <p>默认值与 /Users/oyzh/Desktop/EasyShell-连接-2026-12-15.json 中的本地连接对齐。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
public final class QaDefaults {

    /**
     * 端点默认值
     *
     * @param host     主机
     * @param port     端口
     * @param user     用户
     * @param password 密码
     * @param database 数据库
     */
    public record Endpoint(String host, int port, String user, String password, String database) {
    }

    /**
     * 前缀到默认端点的映射
     */
    private static final Map<String, Endpoint> ENDPOINTS = Map.ofEntries(
            Map.entry("PG", new Endpoint("127.0.0.1", 15432, "postgres", "postgres@2026", "postgres")),
            Map.entry("POSTGRESQL", new Endpoint("127.0.0.1", 15432, "postgres", "postgres@2026", "postgres")),
            Map.entry("OPENGUASS", new Endpoint("127.0.0.1", 15434, "gaussdb", "OpenGauss@2026", "gaussdb")),
            Map.entry("OPENGAUSS", new Endpoint("127.0.0.1", 15434, "gaussdb", "OpenGauss@2026", "gaussdb")),
            Map.entry("MYSQL", new Endpoint("127.0.0.1", 33306, "root", "mysql@2026", "demo")),
            Map.entry("MARIADB", new Endpoint("127.0.0.1", 33307, "root", "mariadb@2026", "demo")),
            Map.entry("TIDB", new Endpoint("127.0.0.1", 14000, "root", "TiDB@2026", "easyshell_tidb_protocol_it")),
            Map.entry("DOLT", new Endpoint("127.0.0.1", 13309, "root", "Dolt@2026", "demo")),
            Map.entry("IRIS", new Endpoint("127.0.0.1", 11972, "_SYSTEM", "Iris#Pass2026", "USER")),
            Map.entry("GREATSQL", new Endpoint("127.0.0.1", 13307, "root", "greatsql@2026", "easyshell_greatsql_contract_it")),
            Map.entry("OCEANBASE", new Endpoint("127.0.0.1", 2881, "root@test", "OceanBase@2026", "demo")),
            Map.entry("POLARDBX", new Endpoint("127.0.0.1", 33308, "polardbx_root", "123456", "demo")),
            Map.entry("SQLSERVER", new Endpoint("127.0.0.1", 14333, "sa", "easyshell@2026", "master")),
            Map.entry("DB2", new Endpoint("127.0.0.1", 15000, "db2inst1", "easyshell", "TESTDB")),
            Map.entry("ORACLE", new Endpoint("127.0.0.1", 31521, "SYSTEM", "easyshell@2026", "FREEPDB1")),
            Map.entry("ORACLE11G", new Endpoint("127.0.0.1", 21521, "SYSTEM", "easyshell@2026", "XE")),
            Map.entry("ORACLE23", new Endpoint("127.0.0.1", 31521, "SYSTEM", "easyshell@2026", "FREEPDB1")),
            Map.entry("DAMENG", new Endpoint("127.0.0.1", 15237, "SYSDBA", "SYSDBA001", "SYSDBA")),
            Map.entry("KINGBASE", new Endpoint("127.0.0.1", 15433, "system", "Kingbase@2026", "kingbase")),
            Map.entry("CLICKHOUSE", new Endpoint("127.0.0.1", 18123, "easyshell", "ClickHouse@2026", "demo")),
            Map.entry("CRATEDB", new Endpoint("127.0.0.1", 15436, "crate", "", "doc")),
            Map.entry("COCKROACHDB", new Endpoint("127.0.0.1", 26257, "root", "", "defaultdb")),
            Map.entry("CRDB", new Endpoint("127.0.0.1", 26257, "root", "", "defaultdb")),
            Map.entry("TDENGINE", new Endpoint("127.0.0.1", 16041, "root", "taosdata", "demo")),
            Map.entry("TAOS", new Endpoint("127.0.0.1", 16041, "root", "taosdata", "demo")),
            Map.entry("DERBY", new Endpoint("127.0.0.1", 1527, "APP", "Derby@2026", "derby_meta")),
            // IPMI 为 UDP 协议，端口需映射到 BMC 报告的 623（SOL 会话按 623 通信）
            Map.entry("IPMI", new Endpoint("127.0.0.1", 623, "ADMIN", "ADMIN", ""))
    );

    /**
     * 协议前缀到 JDBC 驱动类的映射
     */
    private static final Map<String, String> DRIVER_CLASSES = Map.ofEntries(
            Map.entry("PG", "org.postgresql.Driver"),
            Map.entry("POSTGRESQL", "org.postgresql.Driver"),
            Map.entry("OPENGUASS", "org.opengauss.Driver"),
            Map.entry("OPENGAUSS", "org.opengauss.Driver"),
            Map.entry("MYSQL", "com.mysql.cj.jdbc.Driver"),
            Map.entry("MARIADB", "org.mariadb.jdbc.Driver"),
            Map.entry("TIDB", "com.mysql.cj.jdbc.Driver"),
            Map.entry("DOLT", "com.mysql.cj.jdbc.Driver"),
            Map.entry("IRIS", "com.intersystems.jdbc.IRISDriver"),
            Map.entry("GREATSQL", "com.mysql.cj.jdbc.Driver"),
            Map.entry("OCEANBASE", "com.oceanbase.jdbc.Driver"),
            Map.entry("POLARDBX", "com.mysql.cj.jdbc.Driver"),
            Map.entry("DUCKDB", "org.duckdb.DuckDBDriver"),
            Map.entry("CLICKHOUSE", "com.clickhouse.jdbc.ClickHouseDriver"),
            Map.entry("CRATEDB", "io.crate.client.jdbc.CrateDriver"),
            Map.entry("COCKROACHDB", "org.postgresql.Driver"),
            Map.entry("CRDB", "org.postgresql.Driver"),
            Map.entry("TDENGINE", "com.taosdata.jdbc.ws.WebSocketDriver"),
            Map.entry("TAOS", "com.taosdata.jdbc.ws.WebSocketDriver"),
            Map.entry("SQLSERVER", "com.microsoft.sqlserver.jdbc.SQLServerDriver"),
            Map.entry("DB2", "com.ibm.db2.jcc.DB2Driver"),
            Map.entry("ORACLE", "oracle.jdbc.OracleDriver"),
            Map.entry("ORACLE11G", "oracle.jdbc.OracleDriver"),
            Map.entry("ORACLE23", "oracle.jdbc.OracleDriver"),
            Map.entry("DAMENG", "dm.jdbc.driver.DmDriver"),
            Map.entry("KINGBASE", "com.kingbase8.Driver"),
            Map.entry("H2", "org.h2.Driver"),
            Map.entry("SQLITE", "org.sqlite.JDBC"),
            Map.entry("DERBY", "cn.oyzh.easyshell.derby.ShellDerbyDriver")
    );

    /**
     * 构造 QA 真库端点默认凭据
     */
    private QaDefaults() {
    }

    /**
     * 显式从应用类加载器加载 JDBC 驱动。
     * <p>隔离驱动管理器（JdbcDriverManager）用独立 ClassLoader 加载驱动时，驱动静态块会把
     * 「隔离副本」注册进全局 {@link java.sql.DriverManager}；此后裸 {@code getConnection}
     * 会因 {@code isDriverAllowed} 的类加载器身份不匹配拒绝该副本，报 No suitable driver。
     * 测试里凡是裸 {@link java.sql.DriverManager} 的路径，都要先用本方法把应用类加载器的
     * 副本注册进去，避免批内（先跑隔离驱动用例、后跑裸 JDBC 用例）假失败。</p>
     *
     * @param prefix 协议前缀（如 PG / MYSQL / ORACLE）
     */
    public static void loadDriver(String prefix) {
        String driverClass = DRIVER_CLASSES.get(prefix == null ? "" : prefix.toUpperCase(Locale.ROOT));
        if (driverClass == null || driverClass.isBlank()) {
            return;
        }
        try {
            Class.forName(driverClass);
        } catch (ClassNotFoundException ignored) {
            // 驱动不在测试类路径时，交由后续连接抛出具体错误
        }
    }

    /**
     * 获取指定协议前缀的默认端点
     *
     * @param prefix 协议前缀（如 PG / MYSQL / ORACLE）
     * @return 默认端点，未知前缀返回空值端点
     */
    public static Endpoint endpoint(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            return new Endpoint("", 0, "", "", "");
        }
        Endpoint ep = ENDPOINTS.get(prefix.toUpperCase(Locale.ROOT));
        return ep == null ? new Endpoint("", 0, "", "", "") : ep;
    }

    /**
     * 获取指定协议前缀的默认主机
     *
     * @param prefix 协议前缀
     * @return 默认主机
     */
    public static String host(String prefix) {
        return endpoint(prefix).host();
    }

    /**
     * 获取指定协议前缀的默认端口
     *
     * @param prefix 协议前缀
     * @return 默认端口
     */
    public static String port(String prefix) {
        return String.valueOf(endpoint(prefix).port());
    }

    /**
     * 获取指定协议前缀的默认用户
     *
     * @param prefix 协议前缀
     * @return 默认用户
     */
    public static String user(String prefix) {
        return endpoint(prefix).user();
    }

    /**
     * 获取指定协议前缀的默认密码
     *
     * @param prefix 协议前缀
     * @return 默认密码
     */
    public static String password(String prefix) {
        return endpoint(prefix).password();
    }

    /**
     * 获取指定协议前缀的默认数据库
     *
     * @param prefix 协议前缀
     * @return 默认数据库
     */
    public static String database(String prefix) {
        return endpoint(prefix).database();
    }
}
