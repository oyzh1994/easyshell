package cn.oyzh.easyshell.trino;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.trino.ShellTrinoExecuteResult;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Trino 初始化脚本通过查询页执行链路（DBSqlParser + executeSql）的真库验证。
 * <p>
 * 覆盖 Docker 环境 {@code docker/trino/init.sql} 的幂等重建、catalog/schema 作用域、
 * 样例表、视图与样例数据行数。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoInitScriptIntegrationTest {

    private static final String HOST = property("trino.host", "TRINO_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("trino.port", "TRINO_PORT", "18081"));

    private static final String USER = property("trino.user", "TRINO_USER", "trino");

    private static final String PASSWORD = property("trino.password", "TRINO_PASSWORD", "");

    private static final String CATALOG = "memory";

    private static final String SCHEMA = "default";

    private static ShellTrinoClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Trino endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTrinoColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TRINO);
        connect.setName("trino-init-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(CATALOG + "/" + SCHEMA);
        connect.setConnectTimeOut(5);
        client = new ShellTrinoClient(connect);
        client.start(10000);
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
        Path script = Path.of("docker", "trino", "init.sql");
        assertTrue("缺少 Trino init 脚本: " + script, Files.exists(script));
        String sql = Files.readString(script);
        executeScript(sql);
        executeScript(sql);

        assertEquals(6L, count("SELECT COUNT(*) FROM \"memory\".\"default\".\"object_test\""));
        assertEquals(1L, count("SELECT COUNT(*) FROM \"memory\".\"default\".\"complex_types\""));
        assertEquals(6L, count("SELECT COUNT(*) FROM \"memory\".\"default\".\"v_object_test\""));
        assertEquals(3L, count("SELECT COUNT(*) FROM \"postgresql\".\"public\".\"pg_object_test\""));

        DBTableSelectParam tableParam = new DBTableSelectParam(CATALOG, SCHEMA);
        tableParam.setTableName("object_test");
        tableParam.setFull(true);
        TrinoTable table = client.selectTable(tableParam);
        assertNotNull(table);
        assertEquals(CATALOG, table.getDbName());
        assertEquals(SCHEMA, table.getSchema());
        List<TrinoColumn> columns = client.selectColumns(new DBColumnSelectParam(CATALOG, SCHEMA, "object_test"));
        assertEquals(5, columns.size());
        assertTrue(columns.stream().map(DBColumn::getName).toList().containsAll(
                List.of("id", "name", "amount", "created_at", "remark")));
        ShellTrinoExecuteResult result = query(
                "SELECT name, amount FROM \"memory\".\"default\".\"object_test\" ORDER BY id LIMIT 1");
        assertFalse(result.getRecords().isEmpty());
        assertEquals("alpha", result.getRecords().getFirst().getValue("name"));

        TrinoView view = client.selectView(new DBViewSelectParam(CATALOG, SCHEMA, "v_object_test"));
        assertNotNull(view);
        assertEquals(CATALOG, view.getDbName());
        assertEquals(SCHEMA, view.getSchema());
        assertEquals("v_object_test", view.getName());
        assertNotNull(view.getColumns());
        assertEquals(5, view.getColumns().size());
        assertNotNull("简单投影视图应生成基表更新映射", view.getUpdateMapping());
        assertTrue(client.showCreateView(view).toUpperCase().contains("CREATE VIEW"));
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

    private static void executeScript(String script) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(CATALOG, SCHEMA, script);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
    }

    private static long count(String sql) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(CATALOG, SCHEMA, sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        return ((Number) results.getResults().getLast().getRecords().getFirst().getValue("_col0")).longValue();
    }

    private static ShellTrinoExecuteResult query(String sql) {
        DBQueryResults<? extends DBQueryResult> results = client.executeSql(CATALOG, SCHEMA, sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        return (ShellTrinoExecuteResult) results.getResults().getLast();
    }
}
