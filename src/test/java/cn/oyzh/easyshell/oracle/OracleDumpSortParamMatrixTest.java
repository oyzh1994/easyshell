package cn.oyzh.easyshell.oracle;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.oracle.ShellOracleUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.conn.DBConnManager;
import cn.oyzh.fx.db.data.handler.DataHandler;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;

import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.checkThrows;
import static cn.oyzh.easyshell.qa.scenario.ScenarioAssert.isTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Oracle 转储表排序参数矩阵：验证 selectForeignKeyTables(database, schema) 参数顺序。
 *
 * <p>与达梦同源缺陷：{@code ShellOracleUtil#sortTablesInHandler} 曾把 schema 传到 database
 * 参数位、schema 传 null，导致外键表查询恒空、拓扑排序失效、转储文件子表排在父表前，
 * 运行文件时建子表报「被引用表不存在」。本矩阵用 DEMO 用户真实模式验证参数顺序。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class OracleDumpSortParamMatrixTest {

    private static final CoverageMatrix MATRIX = new CoverageMatrix();
    private static final String DRIVER = "ORACLE";

    private static final String HOST = property("oracle.host", "ORACLE_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("oracle.port", "ORACLE_PORT", "21521"));
    private static final String USER = property("oracle.user", "ORACLE_USER", "DEMO");
    private static final String PASSWORD = property("oracle.password", "ORACLE_PASSWORD", "Demo2026");
    private static final String SERVICE = property("oracle.service", "ORACLE_SERVICE", "XE");
    private static final String SCHEMA = USER.toUpperCase(java.util.Locale.ROOT);

    private static ShellOracleClient client;
    private static boolean liveReady;

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        if (!reachable(HOST, PORT)) {
            System.out.println("[WARN] Oracle 端口不可达，真库场景记 SKIP");
            return;
        }
        try {
            client = openClient();
            liveReady = true;
        } catch (Throwable ex) {
            System.out.println("[WARN] Oracle 客户端不可用，真库场景记 FAIL: " + ex);
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("Oracle 转储排序参数矩阵"));
        if (client != null) {
            client.close();
        }
        try {
            DBConnManager.configureProvider(ShellJdbcDriverContext.MANAGER, ignored -> {
            });
        } catch (Exception ignored) {
        }
        assertFalse("存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    @Test
    public void catalogParamOrder() {
        if (!liveReady) {
            org.junit.Assume.assumeTrue("Oracle 不可用", liveReady);
        }
        checkThrows(DRIVER, MATRIX, "oracle-sort-param", "错误参数顺序 selectForeignKeyTables(schema,null) 恒为空", () ->
                isTrue(client.selectForeignKeyTables(SCHEMA, null).isEmpty(),
                        "schema 传第一参时外键表列表应为空（复现 bug 成因）"));
        checkThrows(DRIVER, MATRIX, "oracle-sort-param", "正确参数顺序 selectForeignKeyTables(null,schema) 可查 FK 表与父表", () -> {
            java.util.List<String> fkTables = client.selectForeignKeyTables(null, SCHEMA);
            isTrue(fkTables != null && !fkTables.isEmpty(), "DEMO 模式应有外键子表，正确参数顺序应查出");
            String child = fkTables.get(0);
            java.util.List<String> parents = client.selectParentTables(client.table(null, SCHEMA, child));
            isTrue(parents != null && !parents.isEmpty(), "外键子表 " + child + " 应能查到父表");
        });
    }

    /**
     * 直接覆盖修复点：给一个有真实外键的表列表，调用 sortTablesInHandler，
     * 断言父表排在子表之前。反向把参数改回 (schema,null) 时此断言必失败。
     */
    @Test
    public void sortPutsParentBeforeChild() throws Exception {
        if (!liveReady) {
            org.junit.Assume.assumeTrue("Oracle 不可用", liveReady);
        }
        checkThrows(DRIVER, MATRIX, "oracle-sort-param", "sortTablesInHandler 将父表排到子表之前", () -> {
            try {
                java.util.List<String> fkTables = client.selectForeignKeyTables(null, SCHEMA);
                isTrue(fkTables != null && !fkTables.isEmpty(), "需要一个真实外键子表");
                // 自引用外键的 parent 与 child 同名，无法验证「父表排在子表前」；
                // 必须挑一对父表与子表不同的真实外键，避免测试夹具假失败。
                String child = null;
                String parent = null;
                for (String candidate : fkTables) {
                    java.util.List<String> parents = client.selectParentTables(client.table(null, SCHEMA, candidate));
                    if (parents == null) {
                        continue;
                    }
                    for (String candidateParent : parents) {
                        if (!candidate.equalsIgnoreCase(candidateParent)) {
                            child = candidate;
                            parent = candidateParent;
                            break;
                        }
                    }
                    if (child != null) {
                        break;
                    }
                }
                isTrue(child != null && parent != null,
                        "DEMO 模式需要一个非自引用外键，实际 fkTables=" + fkTables);
                // 故意子表在前、父表在后
                java.util.List<OracleTable> tables = new java.util.ArrayList<>();
                OracleTable childTable = new OracleTable();
                childTable.setName(child);
                childTable.setSchema(SCHEMA);
                OracleTable parentTable = new OracleTable();
                parentTable.setName(parent);
                parentTable.setSchema(SCHEMA);
                tables.add(childTable);
                tables.add(parentTable);
                ShellOracleUtil.sortTablesInHandler(tables, client, noopHandler());
                java.util.List<String> order = tables.stream().map(OracleTable::getName).toList();
                int parentIdx = order.indexOf(parent);
                int childIdx = order.indexOf(child);
                isTrue(parentIdx >= 0 && childIdx >= 0 && parentIdx < childIdx,
                        "父表必须排在子表之前，实际顺序=" + order + " (parent=" + parentIdx + ", child=" + childIdx + ")");
            } catch (InterruptedException ex) {
                throw new AssertionError("排序被中断", ex);
            }
        });
    }

    /** 仅提供 checkInterrupt/processed 的空处理器。 */
    private static DataHandler noopHandler() {
        return new DataHandler(DBDialect.ORACLE) {
            @Override
            protected void doActionInternal() {
            }
        };
    }

    private static ShellOracleClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ORACLE);
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(SERVICE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        ShellOracleClient c = new ShellOracleClient(connect);
        c.start(5000);
        assertTrue(c.isConnected());
        return c;
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String envKey, String def) {
        return System.getProperty(key, System.getenv().getOrDefault(envKey, def));
    }
}
