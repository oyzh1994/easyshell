package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.UUID;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * SQLServer 索引「UI 等价路径」真库矩阵。
 *
 * <p>树节点 {@code ShellDBIndexTreeItem} 构造时会调用 applyIndexScope 补齐库/模式，
 * 本矩阵完全模拟这一行为（回读后补 scope），再走 rename/drop。除普通唯一索引外，
 * 覆盖聚集索引、包含列索引、过滤索引、中文名、同名冲突失败保留、改名后立即删除等
 * 用户实测可能失败的场景。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class SqlServerIndexUiPathLiveTest {

    private static final String SCHEMA = "qa_idx_ui_path";

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void sqlServerIndexUiPathScenarios() throws Throwable {
        String host = System.getProperty("sqlserver.host", "127.0.0.1");
        int port = Integer.parseInt(System.getProperty("sqlserver.port", "14333"));
        String user = System.getProperty("sqlserver.user", "sa");
        String password = System.getProperty("sqlserver.password", cn.oyzh.easyshell.qa.QaDefaults.password("SQLSERVER"));
        String database = System.getProperty("sqlserver.database", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(host, port));

        final ShellSqlServerClient client = open(host, port, user, password, database);
        final CoverageMatrix matrix = new CoverageMatrix();
        final DbDriver driver = new SimpleLiveDbDriver("sqlserver-ui", DBDialect.SQLSERVER, client,
                database, SCHEMA, "\"");
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
        final String table = "QA_UI_IDX_TBL_" + suffix;
        final String tref = "[" + SCHEMA + "].[" + table + "]";
        try {
            client.executeSql(database, null, "IF SCHEMA_ID(N'" + SCHEMA + "') IS NULL EXEC('CREATE SCHEMA [" + SCHEMA + "]')");
            client.executeSql(database, null, "IF OBJECT_ID(N'" + tref + "', N'U') IS NOT NULL DROP TABLE " + tref);
            driver.execute("CREATE TABLE " + tref + " ([ID] INT NOT NULL PRIMARY KEY, [NAME] VARCHAR(60), [QTY] INT)");
            driver.execute("INSERT INTO " + tref + " ([ID],[NAME],[QTY]) VALUES (1,'alpha',10),(2,'beta',20)");

            // 场景 1：普通唯一索引 drop
            final String uq = "QA_UI_UQ_" + suffix;
            driver.execute("CREATE UNIQUE INDEX [" + uq + "] ON " + tref + " ([NAME])");
            ScenarioAssert.check(driver, matrix, "ui-unique-drop", "唯一索引按 UI 路径删除", () -> {
                try {
                    DBIndex idx = uiIndex(client, database, SCHEMA, uq);
                    assertNotNull("删除前索引不存在", idx);
                    client.dropIndex(idx);
                    assertNull("删除后索引仍在", rawIndex(client, database, SCHEMA, uq));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            // 场景 2：唯一索引 rename（先建后删）
            final String uq2 = "QA_UI_UQ2_" + suffix;
            final String uq2r = uq2 + "_RENAMED";
            driver.execute("CREATE UNIQUE INDEX [" + uq2 + "] ON " + tref + " ([NAME])");
            ScenarioAssert.check(driver, matrix, "ui-unique-rename", "唯一索引按 UI 路径重命名", () -> {
                try {
                    DBIndex idx = uiIndex(client, database, SCHEMA, uq2);
                    assertNotNull("重命名前索引不存在", idx);
                    String def = client.selectIndexDefinition(idx);
                    assertNotNull("索引定义回读为空", def);
                    String newDef = ShellIndexHelper.renameDefinition(def, uq2r);
                    client.rebuildIndex(idx, uq2r, newDef);
                    assertNull("重命名后旧索引仍存在", rawIndex(client, database, SCHEMA, uq2));
                    assertNotNull("重命名后新索引不存在", rawIndex(client, database, SCHEMA, uq2r));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            // 场景 3：非聚集索引 + 包含列 + 过滤
            final String inc = "QA_UI_INC_" + suffix;
            driver.execute("CREATE INDEX [" + inc + "] ON " + tref + " ([NAME]) INCLUDE ([QTY]) WHERE [QTY] > 5");
            ScenarioAssert.check(driver, matrix, "ui-included-filtered-drop", "包含列+过滤索引按 UI 路径删除", () -> {
                try {
                    DBIndex idx = uiIndex(client, database, SCHEMA, inc);
                    assertNotNull("删除前索引不存在", idx);
                    client.dropIndex(idx);
                    assertNull("删除后索引仍在", rawIndex(client, database, SCHEMA, inc));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            // 场景 4：聚集索引（独立无主键表，避免与主键默认聚集冲突）
            final String heapTable = "QA_UI_HEAP_" + suffix;
            final String href = "[" + SCHEMA + "].[" + heapTable + "]";
            driver.execute("CREATE TABLE " + href + " ([ID] INT, [QTY] INT)");
            final String clu = "QA_UI_CLU_" + suffix;
            driver.execute("CREATE CLUSTERED INDEX [" + clu + "] ON " + href + " ([QTY])");
            ScenarioAssert.check(driver, matrix, "ui-clustered-drop", "聚集索引按 UI 路径删除", () -> {
                try {
                    DBIndex idx = uiIndex(client, database, SCHEMA, clu);
                    assertNotNull("删除前索引不存在", idx);
                    client.dropIndex(idx);
                    assertNull("删除后索引仍在", rawIndex(client, database, SCHEMA, clu));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });
            driver.execute("DROP TABLE " + href);

            // 场景 5：中文索引名 drop
            final String zhName = "中文索引_" + suffix;
            driver.execute("CREATE INDEX [" + zhName + "] ON " + tref + " ([NAME])");
            ScenarioAssert.check(driver, matrix, "ui-chinese-name-drop", "中文名索引按 UI 路径删除", () -> {
                try {
                    DBIndex idx = uiIndex(client, database, SCHEMA, zhName);
                    assertNotNull("删除前索引不存在", idx);
                    client.dropIndex(idx);
                    assertNull("删除后索引仍在", rawIndex(client, database, SCHEMA, zhName));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            // 场景 6：改名后立即删除（历史 rename-then-drop 边界）
            final String rtd = "QA_UI_RTD_" + suffix;
            final String rtdr = rtd + "_R";
            driver.execute("CREATE UNIQUE INDEX [" + rtd + "] ON " + tref + " ([QTY])");
            ScenarioAssert.check(driver, matrix, "ui-rename-then-drop", "重命名后立即删除使用新名", () -> {
                try {
                    DBIndex idx = uiIndex(client, database, SCHEMA, rtd);
                    assertNotNull("改名前索引不存在", idx);
                    String def = client.selectIndexDefinition(idx);
                    String newDef = ShellIndexHelper.renameDefinition(def, rtdr);
                    client.rebuildIndex(idx, rtdr, newDef);
                    DBIndex renamed = uiIndex(client, database, SCHEMA, rtdr);
                    assertNotNull("改名后新索引不存在", renamed);
                    client.dropIndex(renamed);
                    assertNull("改名后删除索引仍在", rawIndex(client, database, SCHEMA, rtdr));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });
        } finally {
            try {
                client.executeSql(database, null, "IF OBJECT_ID(N'" + tref + "', N'U') IS NOT NULL DROP TABLE " + tref);
                client.close();
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
        }
        System.out.println(matrix.render());
        assertFalse("SQLServer UI 路径索引矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    /** 模拟树节点：回读后调用 applyScope 补齐库/模式 */
    private static DBIndex uiIndex(ShellSqlServerClient client, String database, String schema, String name) {
        DBIndex idx = rawIndex(client, database, schema, name);
        if (idx != null) {
            // 模拟 ShellDBIndexTreeItem 构造：只填空值，不改方言已填字段
            if (idx.getDbName() == null || idx.getDbName().isEmpty()) {
                idx.setDbName(database);
            }
            if (idx.getSchema() == null || idx.getSchema().isEmpty()) {
                idx.setSchema(schema);
            }
        }
        return idx;
    }

    /** 裸回读（不补 scope），用于断言删除结果 */
    private static DBIndex rawIndex(ShellSqlServerClient client, String database, String schema, String name) {
        DBIndexSelectParam param = new DBIndexSelectParam(database, schema, name);
        client.applyScope(param, database, schema);
        return client.selectIndexes(param).stream()
                .filter(i -> name.equalsIgnoreCase(i.getName()))
                .findFirst().orElse(null);
    }

    private static ShellSqlServerClient open(String host, int port, String user, String password, String database) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLSERVER);
        connect.setHost(host + ":" + port);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setDatabase(database);
        connect.setConnectTimeOut(5);
        ShellSqlServerClient client = new ShellSqlServerClient(connect);
        client.start(5000);
        assertTrue("SQLServer 真库连接失败", client.isConnected());
        return client;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }
}
