package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.param.DBTypeSelectParam;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.check;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.skip;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · Oracle 类型克隆/删除游标防回归真库 lane。
 *
 * <p>回归场景来自实际报错：反复克隆对象类型后删除克隆类型，
 * {@code DROP TYPE ... FORCE} 报 ORA-00604 / ORA-01000（超出打开游标的最大数）。
 * 上游根因是 {@code showCreateType} 漏传 typeName，导致每次克隆走全量 selectTypes，
 * 对 schema 下每个类型执行 DBMS_METADATA.GET_DDL；类型越积越多时空洞游标压力放大。
 * 本 lane 用产品 client 端到端验证：① 多类型环境下 showCreateType 返回目标定义；
 * ② 反复「克隆→刷新→删除」不因游标耗尽而失败。</p>
 *
 * <p>连接串从环境变量注入（ORACLE_HOST/PORT/USER/PASSWORD/DATABASE），默认指向本地 docker 23c。
 * 端口不可达时以 SKIP 记录，符合矩阵 PASS/FAIL/SKIP 无静默跳过约定。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class OracleTypeCloneCursorLiveTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();
    private static final String DRIVER = "ORACLE";

    private static final String HOST = prop("oracle.host", "ORACLE_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(prop("oracle.port", "ORACLE_PORT", "31521"));
    private static final String USER = prop("oracle.user", "ORACLE_USER", "DEMO");
    private static final String PASSWORD = prop("oracle.password", "ORACLE_PASSWORD", "Demo2026");
    private static final String DATABASE = prop("oracle.database", "ORACLE_DATABASE", "FREEPDB1");

    private static ShellOracleClient client;
    private static boolean liveReady;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        if (reachable(HOST, PORT)) {
            try {
                client = open();
                liveReady = client.isConnected();
            } catch (Throwable ex) {
                System.out.println("[WARN] Oracle 不可用: " + ex);
                liveReady = false;
            }
        } else {
            System.out.println("[WARN] Oracle 端口不可达，真库场景 SKIP");
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("Oracle 类型克隆游标防回归矩阵"));
        if (client != null) {
            try { clear(); } catch (Exception ignored) { }
            try { client.close(); } catch (Exception ignored) { }
        }
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    @Test
    public void showCreateTypeScopesAmongManyTypes() {
        requireLive();
        check(DRIVER, MATRIX, "type.show-create-scoped", "多类型环境下 showCreateType 只返回目标定义", () -> {
            String src = "QA_SCOPE_SRC";
            quiet("DROP TYPE \"" + src + "\" FORCE");
            strict("CREATE TYPE \"" + src + "\" AS OBJECT (\"V\" NUMBER)");
            // 制造干扰类型：旧实现全量拉取时会把这些类型的 DDL 也生成一遍
            for (int i = 1; i <= 12; i++) {
                strict("CREATE OR REPLACE TYPE \"QA_SCOPE_NOISE" + i + "\" AS TABLE OF NUMBER");
            }
            String ddl = client.showCreateType(client.type(null, USER, src));
            assertNotNull("应返回源类型定义", ddl);
            assertTrue("应返回目标类型自身 DDL: " + ddl,
                    ddl.toUpperCase(Locale.ROOT).contains("QA_SCOPE_SRC"));
            assertFalse("不应混入干扰类型定义: " + ddl,
                    ddl.toUpperCase(Locale.ROOT).contains("QA_SCOPE_NOISE"));
        });
    }

    @Test
    public void repeatedCloneDeleteDoesNotExhaustCursors() {
        requireLive();
        check(DRIVER, MATRIX, "type.clone-delete-cursor", "反复克隆→删除类型不因游标耗尽失败", () -> {
            String src = "QA_CURSOR_SRC";
            quiet("DROP TYPE \"" + src + "\" FORCE");
            strict("CREATE TYPE \"" + src + "\" AS OBJECT (\"STREET\" VARCHAR2(80), \"CITY\" VARCHAR2(40))");
            int rounds = 30;
            for (int i = 1; i <= rounds; i++) {
                String clone = "QA_CURSOR_CLONE_" + i;
                // 走产品 showCreateType（修复后只查单个类型）+ 克隆定义改名
                String def = client.showCreateType(client.type(null, USER, src));
                assertNotNull("源类型定义不能为空（第 " + i + " 轮）", def);
                String newDef = def.replace("QA_CURSOR_SRC", clone);
                client.executeTypeSql(null, USER, List.of(newDef));
                // 模拟树刷新对类型的重复查询
                client.existType(client.type(null, USER, clone));
                client.selectTypes(new DBTypeSelectParam(null, USER));
                // 报错点：DROP TYPE FORCE（修复前上游全量 DDL 放大游标压力）
                client.dropType(client.type(null, USER, clone));
                assertFalse("克隆类型应被删除（第 " + i + " 轮）", client.existType(client.type(null, USER, clone)));
            }
        });
    }

    private static void requireLive() {
        if (!liveReady) {
            skip(DRIVER, MATRIX, "oracle-live", "Oracle 真库不可用", "端口不可达或未连接");
        }
        Assume.assumeTrue("Oracle 真库不可用，场景 SKIP", liveReady);
    }

    private static void strict(String sql) { client.executeSqlSimple(null, USER, sql); }
    private static void quiet(String sql) {
        try { client.executeSqlSimple(null, USER, sql); } catch (Exception ignored) { }
    }
    private static void clear() {
        quiet("DROP TYPE \"QA_SCOPE_SRC\" FORCE");
        for (int i = 1; i <= 12; i++) quiet("DROP TYPE \"QA_SCOPE_NOISE" + i + "\" FORCE");
        quiet("DROP TYPE \"QA_CURSOR_SRC\" FORCE");
        for (int i = 1; i <= 30; i++) quiet("DROP TYPE \"QA_CURSOR_CLONE_" + i + "\" FORCE");
    }

    private static ShellOracleClient open() throws Throwable {
        ShellConnect c = new ShellConnect();
        c.setType("Oracle");
        c.setHost(HOST + ":" + PORT);
        c.setUser(USER);
        c.setPassword(PASSWORD);
        c.setDatabase(DATABASE);
        c.setConnectTimeOut(5);
        ShellOracleClient client = new ShellOracleClient(c);
        client.start(10000);
        return client;
    }

    private static boolean reachable(String host, int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String prop(String key, String env, String def) {
        String v = System.getProperty(key, System.getenv(env));
        return v == null ? def : v;
    }
}
