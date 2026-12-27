package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.view.DBView;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦索引改名 / 视图只读回读真库矩阵（针对 2026-12-15 fix(dameng) 两处修复的实库验证）。
 *
 * <p>覆盖此前只有离线 SQL 字符串断言、没有真库验证的盲点：</p>
 * <ul>
 *     <li>纯改名走 {@code ALTER INDEX ... RENAME TO} 后索引真实存在、列不变、可继续 DDL；</li>
 *     <li>连续两次改名、改名后立即 DROP 均成功（达梦禁止同列列表重复索引，验证不会触发该错误）；</li>
 *     <li>视图显式 {@code WITH READ ONLY} 与可更新视图的只读标记按 DDL 正确回读。</li>
 * </ul>
 *
 * <p>连接默认指向本地 docker 达梦（15237 / SYSDBA），可用 dameng.* 系统属性或 DAMENG_* 环境变量覆盖。
 * 端口不可达时每个场景显式 SKIP，绝不静默跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class DamengIndexRenameLiveTest {

    private static final String DRIVER = "dameng";

    private static final String HOST = property("dameng.host", "DAMENG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dameng.port", "DAMENG_PORT", "15237"));
    private static final String USER = property("dameng.user", "DAMENG_USER", "SYSDBA");
    private static final String PASSWORD = property("dameng.password", "DAMENG_PASSWORD", "SYSDBA");
    private static final String SCHEMA = "ESDM_IDX_RENAME_LIVE";

    private static final String TABLE = "T_IDX_RENAME";
    private static final String IDX_A = "IDX_RENAME_A";
    private static final String IDX_B = "IDX_RENAME_B";
    private static final String IDX_C = "IDX_RENAME_C";

    private static ShellDamengClient client;
    private static boolean liveReady;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        liveReady = isReachable(HOST, PORT);
        Assume.assumeTrue("Dameng endpoint is not reachable", liveReady);
        ShellJdbcDriverContext.initialize();
        ShellDamengColumnUtil.init();
        client = openClient();
        recreateSchema();
        client.executeSqlSimple(null, SCHEMA,
                "CREATE TABLE " + qualified(TABLE) + " (\n"
                        + quoted("ID") + " INT NOT NULL,\n"
                        + quoted("NAME") + " VARCHAR(64))");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(SCHEMA)) {
                client.dropSchema(null, SCHEMA);
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /** 纯改名：ALTER INDEX ... RENAME TO 后新索引存在、旧索引消失、列集合不变。 */
    @Test
    public void pureIndexRenameKeepsIndexUsable() {
        CoverageMatrix matrix = new CoverageMatrix();
        run(matrix, "idx-pure-rename", "纯改名 ALTER INDEX RENAME TO 真库生效", () -> {
            cleanIndexes();
            strict("CREATE INDEX " + qualified(IDX_A) + " ON " + qualified(TABLE) + "(" + quoted("NAME") + ")");
            assertTrue("改名前索引不存在", indexExists(IDX_A));
            // 表设计页纯改名用的真实语句（见 DamengTableAlertSqlGenerator.indexRenameSql）
            strict("ALTER INDEX " + qualified(IDX_A) + " RENAME TO " + quoted(IDX_B));
            assertFalse("旧索引名仍存在", indexExists(IDX_A));
            assertTrue("新索引名未生效", indexExists(IDX_B));
            assertEquals("改名后列集合变化", 1, indexColumnCount(IDX_B));
        });
        assertNoFailure(matrix);
    }

    /** 连续两次改名：第二改仍走 RENAME，不应因"同列列表已索引"失败。 */
    @Test
    public void consecutiveRenamesStayUsable() {
        CoverageMatrix matrix = new CoverageMatrix();
        run(matrix, "idx-consecutive-rename", "连续两次纯改名仍可用", () -> {
            cleanIndexes();
            strict("CREATE INDEX " + qualified(IDX_A) + " ON " + qualified(TABLE) + "(" + quoted("ID") + ")");
            strict("ALTER INDEX " + qualified(IDX_A) + " RENAME TO " + quoted(IDX_B));
            strict("ALTER INDEX " + qualified(IDX_B) + " RENAME TO " + quoted(IDX_C));
            assertFalse("中间名残留", indexExists(IDX_B));
            assertTrue("最终索引不存在", indexExists(IDX_C));
        });
        assertNoFailure(matrix);
    }

    /** 改名后立即 DROP：改名不破坏索引元数据，DROP 能定位到新名。 */
    @Test
    public void renamedIndexCanBeDropped() {
        CoverageMatrix matrix = new CoverageMatrix();
        run(matrix, "idx-rename-then-drop", "改名后立即删除成功", () -> {
            cleanIndexes();
            strict("CREATE INDEX " + qualified(IDX_A) + " ON " + qualified(TABLE) + "(" + quoted("NAME") + ")");
            strict("ALTER INDEX " + qualified(IDX_A) + " RENAME TO " + quoted(IDX_B));
            strict("DROP INDEX " + qualified(IDX_B));
            assertFalse("改名后索引删除失败", indexExists(IDX_B));
        });
        assertNoFailure(matrix);
    }

    /** 改名 vs 改列组合：改列时不能用 ALTER RENAME，须 REPLACE 新名后 DROP 旧名。 */
    @Test
    public void renameWithColumnChangeUsesReplaceThenDrop() {
        CoverageMatrix matrix = new CoverageMatrix();
        run(matrix, "idx-rename-with-column", "改名且改列 REPLACE 新名再 DROP 旧名", () -> {
            cleanIndexes();
            strict("CREATE INDEX " + qualified(IDX_A) + " ON " + qualified(TABLE) + "(" + quoted("ID") + ")");
            // 模拟表设计页：新名 + 新列，走 CREATE OR REPLACE 新名，再 DROP 旧名
            strict("CREATE OR REPLACE INDEX " + qualified(IDX_B) + " ON " + qualified(TABLE) + "(" + quoted("NAME") + ")");
            strict("DROP INDEX " + qualified(IDX_A));
            assertFalse("旧索引名残留", indexExists(IDX_A));
            assertTrue("新索引名未生效", indexExists(IDX_B));
            assertEquals("新索引列数错误", 1, indexColumnCount(IDX_B));
        });
        assertNoFailure(matrix);
    }

    /** 视图只读回读：WITH READ ONLY 的视图 updatable=false，普通视图 updatable=true。 */
    @Test
    public void viewReadOnlyReadBackFromDdl() {
        CoverageMatrix matrix = new CoverageMatrix();
        run(matrix, "view-readonly-readback", "视图只读标记按 DDL 正确回读", () -> {
            strict("CREATE VIEW " + qualified("V_RO") + " AS SELECT " + quoted("ID")
                    + " FROM " + qualified(TABLE) + " WITH READ ONLY");
            strict("CREATE VIEW " + qualified("V_RW") + " AS SELECT " + quoted("ID")
                    + " FROM " + qualified(TABLE));
            DBView ro = view("V_RO");
            DBView rw = view("V_RW");
            assertNotNull("只读视图未回读", ro);
            assertNotNull("可更新视图未回读", rw);
            assertFalse("WITH READ ONLY 视图应回读为不可更新", ro.isUpdatable());
            assertTrue("普通视图应回读为可更新", rw.isUpdatable());
        });
        assertNoFailure(matrix);
    }

    // ------------------------------------------------------------------
    // 辅助
    // ------------------------------------------------------------------

    private void run(CoverageMatrix matrix, String scenario, String step, ScenarioAssert.ThrowingRunnable body) {
        if (!liveReady) {
            ScenarioAssert.skip(DRIVER, matrix, scenario, step, "达梦端点不可达");
            return;
        }
        ScenarioAssert.checkThrows(DRIVER, matrix, scenario, step, body);
    }

    private static void assertNoFailure(CoverageMatrix matrix) {
        System.out.println(matrix.render());
        assertFalse("达梦索引/视图真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private static boolean indexExists(String name) {
        DBIndexSelectParam param = new DBIndexSelectParam(null, SCHEMA, name);
        param.setTableName(TABLE);
        param.setFull(true);
        List<?> indexes = client.selectIndexes(param);
        return indexes.stream().anyMatch(i -> name.equalsIgnoreCase(((DBIndex) i).getName()));
    }

    private static int indexColumnCount(String name) {
        DBIndexSelectParam param = new DBIndexSelectParam(null, SCHEMA, name);
        param.setTableName(TABLE);
        param.setFull(true);
        DBIndex found = client.selectIndexes(param).stream()
                .filter(i -> name.equalsIgnoreCase(i.getName()))
                .map(i -> (DBIndex) i)
                .findFirst().orElse(null);
        assertNotNull("索引未回读: " + name, found);
        return found.getColumns() == null ? 0 : found.getColumns().size();
    }

    private static DBView view(String name) {
        DBViewSelectParam param = new DBViewSelectParam(null, SCHEMA, name);
        param.setFull(true);
        return client.selectView(param);
    }

    private static void strict(String sql) {
        client.executeSqlSimple(null, SCHEMA, sql);
    }

    /** 每个场景独立：清理上一个场景残留的索引，避免"索引已存在"污染。 */
    private static void cleanIndexes() {
        for (String name : new String[]{IDX_A, IDX_B, IDX_C}) {
            try {
                if (indexExists(name)) {
                    client.executeSqlSimple(null, SCHEMA, "DROP INDEX " + qualified(name));
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static void recreateSchema() {
        if (client.existSchema(SCHEMA)) {
            client.dropSchema(null, SCHEMA);
        }
        DamengSchema schema =
                new DamengSchema();
        schema.setName(SCHEMA);
        client.createSchema(schema);
    }

    private static ShellDamengClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.DAMENG);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellDamengClient c = new ShellDamengClient(connect);
        c.start(5000);
        assertTrue(c.isConnected());
        return c;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 2000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String quoted(String name) {
        return "\"" + name + "\"";
    }

    private static String qualified(String name) {
        return quoted(SCHEMA) + "." + quoted(name);
    }

    private static String property(String key, String envKey, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(envKey);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }

}
