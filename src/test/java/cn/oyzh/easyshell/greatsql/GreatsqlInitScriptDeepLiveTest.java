package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.greatsql.object.GreatsqlCheck;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.easyshell.qa.SqlScriptSupport;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBCheckSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 使用项目 docker/greatsql/init.sql 初始化真实库后，按表设计页保存路径深度改表。
 *
 * <p>覆盖：脚本建库/复杂类型表/触发器/检查/索引，新增字段与替换检查约束，
 * 并验证样例数据、触发器审计和约束行为。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class GreatsqlInitScriptDeepLiveTest {

    private static final String HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));
    private static final String USER = property("greatsql.user", "GREATSQL_USER", "root");
    private static final String PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", "greatsql@2026");
    private static final String DATABASE = "easyshell_greatsql_init_deep";
    private static final String TABLE = "object_test";

    private static ShellGreatsqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("GreatSQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellGreatsqlColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        GreatsqlDatabase database = new GreatsqlDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);

        Path script = Path.of("docker", "greatsql", "init.sql");
        assertTrue("缺少 GreatSQL init 脚本: " + script, Files.exists(script));
        String sql = Files.readString(script).replace("demo", DATABASE);
        List<String> statements = SqlScriptSupport.statements(sql);
        assertTrue("init 脚本语句过少: " + statements.size(), statements.size() > 20);
        for (String statement : statements) {
            client.executeSqlSimple(null, null, statement);
        }
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
                client.close();
            }
        } catch (Exception ignored) {
        }
    }

    @Test
    public void alterTableInitializedByScript() {
        assertEquals(4L, count("SELECT COUNT(*) AS value FROM `object_test`"));
        assertEquals(3L, count("SELECT COUNT(*) AS value FROM `complex_types`"));
        long auditBefore = count("SELECT COUNT(*) AS value FROM `trigger_target`");
        assertTrue("init 脚本触发器未生成审计数据", auditBefore > 0);

        GreatsqlColumn note = new GreatsqlColumn("note");
        note.setType("VARCHAR");
        note.setSize(50);
        note.setDefaultValue("''");
        note.setCreated(true);

        DBChecks<GreatsqlCheck> checks = new DBChecks<>();
        for (GreatsqlCheck check : client.selectChecks(new DBCheckSelectParam(DATABASE, null, TABLE))) {
            GreatsqlCheck copy = ShellDBModelUtil.copyOf(check);
            copy.setDeleted(true);
            checks.add(copy);
        }
        GreatsqlCheck newCheck = new GreatsqlCheck("ck_init_amount_floor");
        newCheck.setClause("amount >= -100");
        newCheck.setCreated(true);
        checks.add(newCheck);

        GreatsqlTable table = new GreatsqlTable();
        table.setDbName(DATABASE);
        table.setName(TABLE);
        table.setOriginalName(TABLE);
        DBTableAlertParam<GreatsqlTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(note)));
        param.setChecks(checks);
        client.alertTable(param);

        assertTrue("新增字段未落库", client.selectColumns(
                new DBColumnSelectParam(DATABASE, null, TABLE)).stream()
                .anyMatch(item -> "note".equalsIgnoreCase(item.getName())));
        assertTrue("新检查约束未落库", client.selectChecks(new DBCheckSelectParam(DATABASE, null, TABLE)).stream()
                .anyMatch(item -> "ck_init_amount_floor".equalsIgnoreCase(item.getName())));

        assertEquals("root one", scalar("SELECT name AS value FROM `object_test` WHERE code='ROOT-1'"));
        assertAccepted("INSERT INTO `object_test` (code,name,amount) VALUES ('NEW-1','new',10)");
        assertEquals("", scalar("SELECT note AS value FROM `object_test` WHERE code='NEW-1'"));
        long auditAfter = count("SELECT COUNT(*) AS value FROM `trigger_target`");
        assertTrue("改表后触发器失效", auditAfter > auditBefore);
        assertRejected("INSERT INTO `object_test` (code,name,amount) VALUES ('BAD-1','bad',-200)");
    }

    private static Object scalar(String sql) {
        var results = client.executeSql(DATABASE, null, sql);
        assertTrue(String.valueOf(results.getErrMsg()), results.isSuccess());
        return results.getResults().getFirst().getRecords().getFirst().getValue("value");
    }

    private static long count(String sql) {
        Object value = scalar(sql);
        return value instanceof Number number ? number.longValue() : Long.parseLong(String.valueOf(value));
    }

    private static void assertAccepted(String sql) {
        var results = client.executeSql(DATABASE, null, sql);
        assertNotNull(results);
        assertTrue(sql + " -> " + results.getErrMsg(), results.getResults().stream()
                .allMatch(item -> item.isSuccess()));
    }

    private static void assertRejected(String sql) {
        var results = client.executeSql(DATABASE, null, sql);
        assertNotNull(results);
        assertFalse("期望被拒绝但成功: " + sql, results.getResults().stream()
                .allMatch(item -> item.isSuccess()));
    }

    private static ShellGreatsqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.GREATSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellGreatsqlClient shellClient = new ShellGreatsqlClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }
}
