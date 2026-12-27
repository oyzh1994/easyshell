package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.db.data.adapter.PostgresqlDataAdapter;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryUtil;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * PostgreSQL 查询补全索引刷新集成测试。
 * <p>
 * 覆盖用户场景：在查询页用 SQL 建表后，补全索引必须能看到新表；
 * 仅靠重新展开模式树不会刷新索引。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class PostgresqlQueryIndexRefreshIntegrationTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));

    private static final String USER = property("pg.user", "PG_USER", "postgres");

    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "postgres@2026");

    private static final String SCHEMA = "easyshell_pg_query_index_it";

    private static final String TABLE = "created_by_sql";

    private static ShellPostgresqlClient client;

    /**
     * 初始化测试环境
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        Assume.assumeFalse("PostgreSQL password was not provided", PASSWORD.isBlank());
        ShellJdbcDriverContext.initialize();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
                client.close();
            }
        } finally {
            client = null;
        }
    }

    /**
     * SQL 建表后刷新索引能看到新表
     */
    @Test
    public void refreshIndexPicksSqlCreatedTable() throws Exception {
        String scope = PostgresqlDataAdapter.scopeName("postgres", SCHEMA);
        String connectId = client.iid();
        // 先加载作用域索引（此时还没有新表）
        ShellPostgresqlQueryUtil.useScope(client, scope);
        assertTrue("索引加载超时", waitUntil(() -> ShellPostgresqlQueryUtil.index(connectId).scopeOf(scope).isLoaded(), 5000));
        assertFalse(hasTable(connectId, scope));
        // 模拟查询页执行建表 DDL，再强制刷新
        client.executeSqlSimple(null, null, "CREATE TABLE \"" + SCHEMA + "\".\"" + TABLE + "\" (id integer)");
        ShellPostgresqlQueryUtil.refreshIndex(client);
        assertTrue("刷新后索引仍未包含新表", waitUntil(() -> hasTable(connectId, scope), 5000));
    }

    /**
     * 索引中是否包含新表
     */
    private static boolean hasTable(String connectId, String scope) {
        return ShellPostgresqlQueryUtil.getTables(connectId, scope).stream()
                .anyMatch(table -> TABLE.equalsIgnoreCase(table.getName()));
    }

    /**
     * 轮询等待
     */
    private static boolean waitUntil(Check check, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (check.ok()) {
                return true;
            }
            Thread.sleep(50);
        }
        return false;
    }

    /**
     * 检查条件
     */
    private interface Check {
        boolean ok();
    }

    /**
     * 打开客户端
     */
    private static ShellPostgresqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient postgresqlClient = new ShellPostgresqlClient(connect);
        postgresqlClient.start(5000);
        return postgresqlClient;
    }

    /**
     * 端口可达
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /**
     * 读取配置
     */
    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
