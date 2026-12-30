package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcExecuteResult;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 兼容驱动的真实数据库集成测试。
 *
 * <p>覆盖 ClickHouse / TiDB / QuestDB / DuckDB / HSQLDB 以及 KingbaseES / openGauss /
 * OceanBase（后者需对应 Docker 容器已启动）。端口不可达时对应用例跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class JdbcCompatLiveTest {

    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    private static final String HOST = "127.0.0.1";

    /**
     * 打开通用 JDBC 客户端
     *
     * @param driverId 驱动 ID
     * @param version  驱动版本
     * @param url      JDBC URL
     * @param user     用户
     * @param password 密码
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open(String driverId, String version, String url,
                                        String user, String password) throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("compat-it-" + driverId);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellJdbcHelper.setUrl(connect, url);
        ShellDBProviderConfig.select(connect, driverId, version, "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        assertTrue(driverId + " not connected", client.isConnected());
        return client;
    }

    /**
     * 判断端口是否可达
     *
     * @param port 端口
     * @return 是否可达
     */
    private static boolean reachable(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(HOST, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 读取单行数值结果
     *
     * @param result 执行结果
     * @param column 列名
     * @return 数值
     */
    private static long number(ShellJdbcExecuteResult result, String column) {
        assertNotNull(result);
        assertTrue("sql failed", result.isSuccess());
        List<JdbcRecord> records = result.getRecords();
        assertNotNull(records);
        assertEquals(1, records.size());
        Object value = records.getFirst().getValue(column);
        assertNotNull("column " + column + " is null", value);
        return ((Number) value).longValue();
    }

    /**
     * ClickHouse：连接、查询与建表读写。
     */
    @Test
    public void clickHouse() throws Throwable {
        Assume.assumeTrue("ClickHouse not reachable", reachable(18123));
        try (ShellJdbcClient client = open("clickhouse-jdbc", "0.11.3",
                "jdbc:clickhouse://127.0.0.1:18123/demo?compress=0", "easyshell", "ClickHouse@2026")) {
            assertTrue(client.selectProduct().toLowerCase().contains("clickhouse"));
            assertNotNull(client.selectVersion());
            assertEquals(6L, number(client.executeSingleSql("demo", null,
                    "SELECT count(*) AS c FROM demo.object_test"), "c"));

            client.executeSqlSimple("demo", null, "DROP TABLE IF EXISTS demo.compat_it_t");
            client.executeSqlSimple("demo", null,
                    "CREATE TABLE demo.compat_it_t (id UInt64, name String) ENGINE = MergeTree ORDER BY id");
            client.executeSqlSimple("demo", null, "INSERT INTO demo.compat_it_t VALUES (1, 'a'), (2, 'b')");
            assertEquals(2L, number(client.executeSingleSql("demo", null,
                    "SELECT count(*) AS c FROM demo.compat_it_t"), "c"));
            client.executeSqlSimple("demo", null, "DROP TABLE demo.compat_it_t");
        }
    }

    /**
     * TiDB：MySQL 协议兼容连接、元数据与建表读写。
     */
    @Test
    public void tidb() throws Throwable {
        Assume.assumeTrue("TiDB not reachable", reachable(14000));
        try (ShellJdbcClient client = open("tidb-jdbc", "26.10.0",
                "jdbc:mysql://127.0.0.1:14000/demo?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8",
                "root", "TiDB@2026")) {
            String version = client.selectVersion();
            assertNotNull(version);
            assertTrue("unexpected version: " + version, version.toLowerCase().contains("tidb"));
            assertEquals(6L, number(client.executeSingleSql("demo", null,
                    "SELECT COUNT(*) AS c FROM object_test"), "c"));
            List<DBTable> tables = client.selectTables(new DBTableSelectParam("demo", null));
            assertTrue(tables.stream().anyMatch(item -> "object_test".equalsIgnoreCase(item.getName())));

            client.executeSqlSimple("demo", null, "DROP TABLE IF EXISTS compat_it_t");
            client.executeSqlSimple("demo", null,
                    "CREATE TABLE compat_it_t (id INT PRIMARY KEY, name VARCHAR(50))");
            client.executeSqlSimple("demo", null, "INSERT INTO compat_it_t VALUES (1, 'a'), (2, 'b')");
            assertEquals(2L, number(client.executeSingleSql("demo", null,
                    "SELECT COUNT(*) AS c FROM compat_it_t"), "c"));
            client.executeSqlSimple("demo", null, "DROP TABLE compat_it_t");
        }
    }

    /**
     * QuestDB：PostgreSQL 线协议连接、查询与建表读写。
     */
    @Test
    public void questDb() throws Throwable {
        Assume.assumeTrue("QuestDB not reachable", reachable(18812));
        try (ShellJdbcClient client = open("questdb-jdbc", "42.7.15",
                "jdbc:postgresql://127.0.0.1:18812/qdb", "easyshell", "QuestDB@2026")) {
            assertTrue(client.selectProduct().toLowerCase().contains("postgresql"));
            assertNotNull(client.selectVersion());
            assertEquals(3L, number(client.executeSingleSql("qdb", null,
                    "SELECT count() AS c FROM object_test"), "c"));

            client.executeSqlSimple("qdb", null, "DROP TABLE IF EXISTS compat_it_t");
            client.executeSqlSimple("qdb", null, "CREATE TABLE compat_it_t (id INT, name STRING)");
            client.executeSqlSimple("qdb", null, "INSERT INTO compat_it_t VALUES (1, 'a'), (2, 'b')");
            assertEquals(2L, number(client.executeSingleSql("qdb", null,
                    "SELECT count() AS c FROM compat_it_t"), "c"));
            client.executeSqlSimple("qdb", null, "DROP TABLE compat_it_t");
        }
    }

    /**
     * DuckDB：嵌入式内存库连接与建表读写。
     */
    @Test
    public void duckDb() throws Throwable {
        try (ShellJdbcClient client = open("duckdb-jdbc", "2.0.1.0",
                "jdbc:duckdb:", null, null)) {
            assertTrue(client.selectProduct().toLowerCase().contains("duckdb"));
            assertNotNull(client.selectVersion());
            client.executeSqlSimple(null, null, "CREATE TABLE compat_it_t (id INT, name VARCHAR(50))");
            client.executeSqlSimple(null, null, "INSERT INTO compat_it_t VALUES (1, 'a'), (2, 'b')");
            assertEquals(2L, number(client.executeSingleSql(null, null,
                    "SELECT COUNT(*) AS c FROM compat_it_t"), "c"));
            client.executeSqlSimple(null, null, "DROP TABLE compat_it_t");
        }
    }

    /**
     * HSQLDB：嵌入式内存库连接与建表读写。
     */
    @Test
    public void hsqldb() throws Throwable {
        try (ShellJdbcClient client = open("hsqldb-jdbc", "2.7.4",
                "jdbc:hsqldb:mem:compat_it", "SA", "")) {
            assertTrue(client.selectProduct().toLowerCase().contains("hsql"));
            assertNotNull(client.selectVersion());
            client.executeSqlSimple(null, null, "CREATE TABLE compat_it_t (id INT PRIMARY KEY, name VARCHAR(50))");
            client.executeSqlSimple(null, null, "INSERT INTO compat_it_t VALUES (1, 'a'), (2, 'b')");
            assertEquals(2L, number(client.executeSingleSql(null, null,
                    "SELECT COUNT(*) AS \"c\" FROM compat_it_t"), "c"));
            client.executeSqlSimple(null, null, "DROP TABLE compat_it_t");
        }
    }

    /**
     * KingbaseES：pg 协议驱动连接与对象查询。
     */
    @Test
    public void kingbase() throws Throwable {
        Assume.assumeTrue("KingbaseES not reachable", reachable(15433));
        try (ShellJdbcClient client = open("kingbase8-jdbc", "9.0.1",
                "jdbc:kingbase8://127.0.0.1:15433/kingbase", "system", "Kingbase@2026")) {
            assertNotNull(client.selectProduct());
            assertNotNull(client.selectVersion());
            assertEquals(6L, number(client.executeSingleSql("kingbase", null,
                    "SELECT count(*) AS c FROM demo.object_test"), "c"));
            client.executeSqlSimple("kingbase", null, "DROP TABLE IF EXISTS demo.compat_it_t");
            client.executeSqlSimple("kingbase", null,
                    "CREATE TABLE demo.compat_it_t (id INT PRIMARY KEY, name VARCHAR(50))");
            client.executeSqlSimple("kingbase", null, "INSERT INTO demo.compat_it_t VALUES (1, 'a'), (2, 'b')");
            assertEquals(2L, number(client.executeSingleSql("kingbase", null,
                    "SELECT count(*) AS c FROM demo.compat_it_t"), "c"));
            client.executeSqlSimple("kingbase", null, "DROP TABLE demo.compat_it_t");
        }
    }

    /**
     * openGauss：opengauss 协议驱动连接与对象查询。
     */
    @Test
    public void openGauss() throws Throwable {
        Assume.assumeTrue("openGauss not reachable", reachable(15434));
        try (ShellJdbcClient client = open("opengauss-jdbc", "7.0.0-og",
                "jdbc:opengauss://127.0.0.1:15434/gaussdb", "gaussdb", "OpenGauss@2026")) {
            assertNotNull(client.selectProduct());
            assertNotNull(client.selectVersion());
            assertEquals(6L, number(client.executeSingleSql("gaussdb", null,
                    "SELECT count(*) AS c FROM demo.object_test"), "c"));
            client.executeSqlSimple("gaussdb", null, "DROP TABLE IF EXISTS demo.compat_it_t");
            client.executeSqlSimple("gaussdb", null,
                    "CREATE TABLE demo.compat_it_t (id INTEGER PRIMARY KEY, name VARCHAR(50))");
            client.executeSqlSimple("gaussdb", null, "INSERT INTO demo.compat_it_t VALUES (1, 'a'), (2, 'b')");
            assertEquals(2L, number(client.executeSingleSql("gaussdb", null,
                    "SELECT count(*) AS c FROM demo.compat_it_t"), "c"));
            client.executeSqlSimple("gaussdb", null, "DROP TABLE demo.compat_it_t");
        }
    }

    /**
     * OceanBase：oceanbase 协议驱动连接与对象查询。
     */
    @Test
    public void oceanBase() throws Throwable {
        Assume.assumeTrue("OceanBase not reachable", reachable(2881));
        try (ShellJdbcClient client = open("oceanbase-jdbc", "2.4.19",
                "jdbc:oceanbase://127.0.0.1:2881/demo?socketTimeout=60000", "root@test", "OceanBase@2026")) {
            assertNotNull(client.selectProduct());
            assertNotNull(client.selectVersion());
            assertEquals(6L, number(client.executeSingleSql("demo", null,
                    "SELECT COUNT(*) AS c FROM object_test"), "c"));
            client.executeSqlSimple("demo", null, "DROP TABLE IF EXISTS compat_it_t");
            client.executeSqlSimple("demo", null,
                    "CREATE TABLE compat_it_t (id INT PRIMARY KEY, name VARCHAR(50))");
            client.executeSqlSimple("demo", null, "INSERT INTO compat_it_t VALUES (1, 'a'), (2, 'b')");
            assertEquals(2L, number(client.executeSingleSql("demo", null,
                    "SELECT COUNT(*) AS c FROM compat_it_t"), "c"));
            client.executeSqlSimple("demo", null, "DROP TABLE compat_it_t");
        }
    }

    /**
     * Trino：单节点 coordinator，memory catalog 查询与建表读写基准。
     */
    @Test
    public void trino() throws Throwable {
        Assume.assumeTrue("Trino not reachable", reachable(18080));
        try (ShellJdbcClient client = open("trino-jdbc", "435",
                "jdbc:trino://127.0.0.1:18080/memory/default", "trino", null)) {
            assertTrue("product=" + client.selectProduct(),
                    client.selectProduct().toLowerCase().contains("trino"));
            assertNotNull(client.selectVersion());
            assertEquals(6L, number(client.executeSingleSql("memory", null,
                    "SELECT count(*) AS c FROM memory.default.object_test"), "c"));

            long start = System.nanoTime();
            client.executeSqlSimple("memory", null, "DROP TABLE IF EXISTS memory.default.compat_it_t");
            client.executeSqlSimple("memory", null,
                    "CREATE TABLE memory.default.compat_it_t (id bigint, name varchar(50))");
            client.executeSqlSimple("memory", null,
                    "INSERT INTO memory.default.compat_it_t VALUES (1, 'a'), (2, 'b'), (3, 'c')");
            assertEquals(3L, number(client.executeSingleSql("memory", null,
                    "SELECT count(*) AS c FROM memory.default.compat_it_t"), "c"));
            System.out.println("[bench] trino create+insert+query = "
                    + (System.nanoTime() - start) / 1_000_000 + " ms");
            client.executeSqlSimple("memory", null, "DROP TABLE memory.default.compat_it_t");
        }
    }

    /**
     * TDengine：taosAdapter WebSocket 线协议连接、查询与建表读写基准。
     */
    @Test
    public void tdengine() throws Throwable {
        Assume.assumeTrue("TDengine not reachable", reachable(16041));
        try (ShellJdbcClient client = open("taos-jdbcdriver", "3.6.0",
                "jdbc:TAOS-WS://127.0.0.1:16041/demo", "root", "taosdata")) {
            assertNotNull(client.selectProduct());
            assertNotNull(client.selectVersion());
            assertEquals(6L, number(client.executeSingleSql("demo", null,
                    "SELECT count(*) AS c FROM demo.object_test"), "c"));

            long start = System.nanoTime();
            client.executeSqlSimple("demo", null, "DROP TABLE IF EXISTS demo.compat_it_t");
            client.executeSqlSimple("demo", null,
                    "CREATE TABLE demo.compat_it_t (ts TIMESTAMP, id INT, name VARCHAR(50))");
            client.executeSqlSimple("demo", null,
                    "INSERT INTO demo.compat_it_t VALUES ('2026-01-01 09:00:00', 1, 'a') "
                            + "('2026-01-02 09:00:00', 2, 'b') ('2026-01-03 09:00:00', 3, 'c')");
            assertEquals(3L, number(client.executeSingleSql("demo", null,
                    "SELECT count(*) AS c FROM demo.compat_it_t"), "c"));
            System.out.println("[bench] tdengine create+insert+query = "
                    + (System.nanoTime() - start) / 1_000_000 + " ms");
            client.executeSqlSimple("demo", null, "DROP TABLE demo.compat_it_t");
        }
    }

    /**
     * Apache Derby：嵌入式内存库连接、查询与建表读写基准。
     */
    @Test
    public void derby() throws Throwable {
        // Derby 10.17 SPI 驱动类由 AutoloadedDriver 注册，内存库随 JVM 生命周期存在
        try (ShellJdbcClient client = open("derby-jdbc", "10.17.1.0",
                "jdbc:derby:memory:compat_it;create=true", "APP", null)) {
            assertNotNull(client.selectProduct());
            assertNotNull(client.selectVersion());

            long start = System.nanoTime();
            // Derby 不支持 DROP TABLE IF EXISTS；内存库随 JVM 新建，无需预删除
            client.executeSqlSimple(null, null,
                    "CREATE TABLE compat_it_t (id INTEGER PRIMARY KEY, name VARCHAR(50))");
            client.executeSqlSimple(null, null, "INSERT INTO compat_it_t VALUES (1, 'a'), (2, 'b'), (3, 'c')");
            // Derby 列名默认大写，用双引号保留小写别名 c，与 number() 取值键一致
            assertEquals(3L, number(client.executeSingleSql(null, null,
                    "SELECT COUNT(*) AS \"c\" FROM compat_it_t"), "c"));
            System.out.println("[bench] derby create+insert+query = "
                    + (System.nanoTime() - start) / 1_000_000 + " ms");
            client.executeSqlSimple(null, null, "DROP TABLE compat_it_t");
        }
    }

    /**
     * 未安装驱动时不应伪装连接成功。
     */
    @Test
    public void unknownDriverFailsFast() {
        boolean failed = false;
        try (ShellJdbcClient ignored = open("no-such-driver", "1.0.0", "jdbc:nosuch://127.0.0.1:1/x", "u", "p")) {
            // 不应到达
        } catch (Throwable ex) {
            failed = true;
        }
        assertTrue("missing driver must fail", failed);
    }
}
