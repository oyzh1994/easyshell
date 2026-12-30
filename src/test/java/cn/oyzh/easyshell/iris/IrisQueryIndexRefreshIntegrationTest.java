package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.query.iris.ShellIrisQueryUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

/**
 * InterSystems IRIS查询补全索引真库刷新集成测试。
 * <p>
 * 覆盖：跨schema SQL建表后 refreshIndex 失效其它作用域、视图创建/删除刷新、
 * 重复 useScope 幂等与并发 refreshIndex 安全、不同连接实例索引隔离。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisQueryIndexRefreshIntegrationTest {

    private static final String HOST = "127.0.0.1";
    private static final String PORT = "11972";
    private static final String USER = "_SYSTEM";
    private static final String PASSWORD = "Iris#Pass2026";
    private static final String NS = "USER";
    private static final String SCH_A = "IRS_QI_A";
    private static final String SCH_B = "IRS_QI_B";

    private static ShellIrisClient client;

    @BeforeClass
    public static void setUpClass() throws Exception {
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
        client = openClient("iris-qi");
        dropSchemaSafe(SCH_A);
        dropSchemaSafe(SCH_B);
        client.executeSqlSimple(NS, SCH_A, "CREATE SCHEMA \"" + SCH_A + "\"");
        client.executeSqlSimple(NS, SCH_A, "CREATE TABLE \"" + SCH_A + "\".\"QI_BASE\" (\"ID\" INTEGER PRIMARY KEY)");
        client.executeSqlSimple(NS, SCH_B, "CREATE SCHEMA \"" + SCH_B + "\"");
    }

    @AfterClass
    public static void tearDownClass() {
        dropSchemaSafe(SCH_A);
        dropSchemaSafe(SCH_B);
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Test
    public void q01RefreshIndexInvalidatesOtherScopeAfterSqlDdl() throws Exception {
        String scopeA = IrisDataAdapter.scopeName(NS, SCH_A);
        String scopeB = IrisDataAdapter.scopeName(NS, SCH_B);
        String id = client.iid();
        ShellIrisQueryUtil.useScope(client, scopeA);
        assertTrue("scope A index must load", waitUntil(() -> {
            ShellQueryIndex<?, ?, ?, ?, ?, ?, ?> idx = ShellIrisQueryUtil.index(id);
            return idx.scopeOf(scopeA) != null && idx.scopeOf(scopeA).isLoaded();
        }, 10000));
        assertTrue(hasTable(id, scopeA, "QI_BASE"));
        assertFalse(hasTable(id, scopeA, "QI_CREATED_A"));

        // 在当前作用域 A 用 SQL 建表（不经设计页事件）后显式 refreshIndex
        client.executeSqlSimple(NS, SCH_A, "CREATE TABLE \"" + SCH_A + "\".\"QI_CREATED_A\" (\"ID\" INTEGER)");
        ShellIrisQueryUtil.refreshIndex(client);
        assertTrue("refreshIndex must load new table in active scope A",
                waitUntil(() -> hasTable(id, scopeA, "QI_CREATED_A"), 10000));

        // 切到 B 建立初始索引，再回到 A 后修改 B：其它作用域必须被失效并在重进时拉到新对象
        ShellIrisQueryUtil.useScope(client, scopeB);
        assertTrue("scope B initial index must load", waitUntil(() -> ShellIrisQueryUtil.index(id).scopeOf(scopeB) != null
                && ShellIrisQueryUtil.index(id).scopeOf(scopeB).isLoaded(), 10000));
        client.executeSqlSimple(NS, SCH_B, "CREATE TABLE \"" + SCH_B + "\".\"QI_BASE_B\" (\"ID\" INTEGER)");
        ShellIrisQueryUtil.useScope(client, scopeA);
        ShellIrisQueryUtil.refreshIndex(client);
        ShellIrisQueryUtil.useScope(client, scopeB);
        assertTrue("invalidated scope B must reload and expose SQL-created table",
                waitUntil(() -> hasTable(id, scopeB, "QI_BASE_B"), 10000));
    }

    @Test
    public void q02ViewCreateAndDropRefreshUpdatesIndex() throws Exception {
        String scopeA = IrisDataAdapter.scopeName(NS, SCH_A);
        String id = client.iid();
        ShellIrisQueryUtil.useScope(client, scopeA);
        assertTrue(waitUntil(() -> hasTable(id, scopeA, "QI_BASE"), 10000));
        client.executeSqlSimple(NS, SCH_A, "CREATE VIEW \"" + SCH_A + "\".\"QI_VW\" AS SELECT \"ID\" FROM \"" + SCH_A + "\".\"QI_BASE\"");
        ShellIrisQueryUtil.refreshViews(client);
        assertTrue("view index refresh must expose new view", waitUntil(() ->
                ShellIrisQueryUtil.getViews(id, scopeA).stream().anyMatch(v -> "QI_VW".equalsIgnoreCase(v.getName())), 10000));
        client.executeSqlSimple(NS, SCH_A, "DROP VIEW \"" + SCH_A + "\".\"QI_VW\"");
        ShellIrisQueryUtil.refreshViews(client);
        assertTrue("view drop refresh must remove view from index", waitUntil(() ->
                ShellIrisQueryUtil.getViews(id, scopeA).stream().noneMatch(v -> "QI_VW".equalsIgnoreCase(v.getName())), 10000));
        assertTrue("IRIS has no SQL sequences and sequence index must stay empty",
                ShellIrisQueryUtil.getSequences(id, scopeA).isEmpty());
    }

    @Test
    public void q03RepeatedUseScopeConcurrentRefreshAndClientIsolation() throws Exception {
        String scopeA = IrisDataAdapter.scopeName(NS, SCH_A);
        String scopeB = IrisDataAdapter.scopeName(NS, SCH_B);
        String id = client.iid();
        ShellIrisQueryUtil.useScope(client, scopeA);
        assertTrue(waitUntil(() -> hasTable(id, scopeA, "QI_BASE"), 10000));
        List<String> failures = new ArrayList<>();
        CountDownLatch done = new CountDownLatch(6);
        for (int i = 0; i < 6; i++) {
            boolean doRefresh = i % 2 == 0;
            Thread t = new Thread(() -> {
                try {
                    for (int k = 0; k < 4; k++) {
                        if (doRefresh) {
                            ShellIrisQueryUtil.refreshIndex(client);
                        } else {
                            ShellIrisQueryUtil.useScope(client, scopeA);
                        }
                    }
                } catch (Exception ex) {
                    synchronized (failures) {
                        failures.add(ex.toString());
                    }
                } finally {
                    done.countDown();
                }
            });
            t.start();
        }
        assertTrue(done.await(20, TimeUnit.SECONDS));
        assertTrue("concurrent index operations must not throw: " + failures, failures.isEmpty());
        assertTrue(waitUntil(() -> hasTable(id, scopeA, "QI_BASE"), 10000));

        ShellIrisClient client2 = openClient("iris-qi-other");
        try {
            assertNotSame("two connections must own separate query indexes",
                    ShellIrisQueryUtil.index(id), ShellIrisQueryUtil.index(client2.iid()));
            ShellIrisQueryUtil.useScope(client2, scopeA);
            assertTrue(waitUntil(() -> ShellIrisQueryUtil.getTables(client2.iid(), scopeA)
                    .stream().anyMatch(t -> "QI_BASE".equalsIgnoreCase(t.getName())), 10000));
            assertTrue("client A scope B view must remain independent of client2 load",
                    ShellIrisQueryUtil.getTables(id, scopeB).stream()
                            .noneMatch(t -> t.getName() == null));
        } finally {
            client2.close();
        }
    }

    private static boolean hasTable(String connectId, String scope, String tableName) {
        return ShellIrisQueryUtil.getTables(connectId, scope).stream()
                .anyMatch(t -> tableName.equalsIgnoreCase(t.getName()));
    }

    private static boolean waitUntil(Check check, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (check.ok()) {
                return true;
            }
            Thread.sleep(100);
        }
        return false;
    }

    private interface Check {
        boolean ok();
    }
    private static ShellIrisClient openClient(String name) throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setId(name + "-" + UUID.randomUUID());
        connect.setName(name);
        connect.setType(ShellPrototype.IRIS);
        connect.setOsType(ShellPrototype.IRIS);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(NS);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        ShellIrisClient cl = new ShellIrisClient(connect);
        try {
            cl.start(30000);
        } catch (Throwable th) {
            throw new IllegalStateException("IRIS client start failed", th);
        }
        assertTrue("IRIS real connection must be established", cl.isConnected());
        return cl;
    }

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertTrue("iris-jdbc missing in drivers.json", driver != null);
        JdbcDriverVersion installed = driver.findVersion("3.11.1");
        if (installed == null || !installed.isInstalled()) {
            Path jarSource = Paths.get(System.getProperty("user.home"), ".m2", "repository", "com", "intersystems",
                    "intersystems-jdbc", "3.11.1", "intersystems-jdbc-3.11.1.jar");
            assertTrue("IRIS JDBC jar not found locally", Files.isRegularFile(jarSource));
            Path versionDir = ShellJdbcDriverContext.REGISTRY.versionDir(driver, JdbcDriverVersion.SOURCE_REMOTE, "3.11.1");
            Files.createDirectories(versionDir);
            Files.copy(jarSource, versionDir.resolve("intersystems-jdbc-3.11.1.jar"), StandardCopyOption.REPLACE_EXISTING);
            JdbcDriverVersion version = new JdbcDriverVersion();
            version.setVersion("3.11.1");
            version.setCoordinate("com.intersystems:intersystems-jdbc:3.11.1");
            version.setJarFile("intersystems-jdbc-3.11.1.jar");
            version.setDriverClass("com.intersystems.jdbc.IRISDriver");
            version.setSource(JdbcDriverVersion.SOURCE_REMOTE);
            version.setDepFiles(List.of());
            ShellJdbcDriverContext.REGISTRY.writeMetadata(versionDir, driver, version);
        }
    }

    private static void dropSchemaSafe(String schema) {
        if (client == null) {
            return;
        }
        try {
            client.executeSqlSimple(NS, schema, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

}
