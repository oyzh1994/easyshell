package cn.oyzh.easyshell.hive;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryResult;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Hive 初始化脚本通过查询页执行链路（DBSqlParser + executeSql）的真库验证。
 * <p>
 * 覆盖 Docker 环境 {@code docker/hive/init.sql} 的幂等重建、对象/分区/视图创建与样例数据行数。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveInitScriptIntegrationTest {

    private static final String HOST = property("hive.host", "HIVE_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("hive.port", "HIVE_PORT", "10000"));

    private static final String USER = property("hive.user", "HIVE_USER", "hive");

    private static final String PASSWORD = property("hive.password", "HIVE_PASSWORD", "");

    private static final String DATABASE = property("hive.database", "HIVE_DATABASE", "default");

    private static ShellHiveClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("Hive endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellHiveColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.HIVE);
        connect.setName("hive-init-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellHiveClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            client.close();
        }
    }

    @Test
    public void executeInitScriptThroughQueryPipeline() throws Exception {
        Path script = Path.of("docker", "hive", "init.sql");
        assertTrue("缺少 Hive init 脚本: " + script, Files.exists(script));
        String sql = Files.readString(script);
        executeScript(sql);
        // 重复执行验证脚本幂等（DROP IF EXISTS + 重建）
        executeScript(sql);

        assertEquals(4L, count("SELECT COUNT(*) FROM `object_test`"));
        assertEquals(2L, count("SELECT COUNT(*) FROM `trigger_target`"));
        assertEquals(3L, count("SELECT COUNT(*) FROM `complex_types`"));
        assertEquals(3L, count("SELECT COUNT(*) FROM `partitioned_events`"));
        assertEquals(4L, count("SELECT COUNT(*) FROM `v_object_test`"));
        assertEquals(2L, count("SELECT COUNT(*) FROM `v_trigger_target`"));
        assertEquals(3L, count("SELECT COUNT(*) FROM `v_complex_types`"));
        assertEquals(3L, count("SELECT COUNT(*) FROM `v_partitioned_events`"));
        DBQueryResult complexQuery = client.executeSql(DATABASE, null, "SELECT * FROM `complex_types`")
                .getResults().getFirst();
        assertTrue(complexQuery instanceof ShellHiveQueryResult);
        assertTrue("Complete single-table query should support appending records", complexQuery.isUpdatable());
        assertEquals("complex_types", ((ShellHiveQueryResult) complexQuery).getUpdatableTable());

        HiveTable objectTable = client.selectTable(tableParam("object_test"));
        assertNotNull(objectTable);
        assertEquals("数据库对象测试表", objectTable.getComment());
        assertEquals("orc", objectTable.getStoredAs().toLowerCase(Locale.ROOT));

        HiveTable complexTable = client.selectTable(tableParam("complex_types"));
        assertNotNull(complexTable);
        assertEquals("复杂类型测试表", complexTable.getComment());
        assertEquals("parquet", complexTable.getStoredAs().toLowerCase(Locale.ROOT));

        HiveTable partitionedTable = client.selectTable(tableParam("partitioned_events"));
        assertNotNull(partitionedTable);
        List<HiveColumn> partitionColumns = partitionedTable.getColumns().stream()
                .filter(HiveColumn::isPartition)
                .toList();
        assertEquals(2, partitionColumns.size());

        List<HiveView> views = client.selectViews(new DBViewSelectParam(DATABASE, null, null));
        assertFalse(views.isEmpty());
        assertTrue(views.stream().anyMatch(view -> "v_object_test".equals(view.getName())));
        assertTrue(views.stream().anyMatch(view -> "v_trigger_target".equals(view.getName())));
        assertTrue(views.stream().anyMatch(view -> "v_complex_types".equals(view.getName())));
        assertTrue(views.stream().anyMatch(view -> "v_partitioned_events".equals(view.getName())));
    }

    private static void executeScript(String sql) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(DATABASE, null, sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        assertNotNull(results.getResults());
        for (DBQueryResult result : results.getResults()) {
            assertTrue(result.getContent() + " -> " + result.getMsg(), result.isSuccess());
        }
    }

    private static DBTableSelectParam tableParam(String name) {
        DBTableSelectParam param = new DBTableSelectParam(DATABASE, null);
        param.setTableName(name);
        return param;
    }

    private static Object scalar(String sql) {
        DBQueryResults<?> results = client.executeSql(DATABASE, null, sql);
        assertTrue(results.getErrMsg(), results.isSuccess());
        DBQueryResult result = results.getResults().getLast();
        assertNotNull(result.getRecords());
        assertFalse("expected rows for: " + sql, result.getRecords().isEmpty());
        return result.getRecords().getFirst().getValue(result.getColumns().iterator().next().getName());
    }

    private static long count(String sql) {
        return ((Number) scalar(sql)).longValue();
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
