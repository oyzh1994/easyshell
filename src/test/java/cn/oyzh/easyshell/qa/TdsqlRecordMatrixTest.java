package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.record.AdvancedFilterScenario;
import cn.oyzh.easyshell.qa.record.ColumnMetadataScenario;
import cn.oyzh.easyshell.qa.record.CompositeRecordScenario;
import cn.oyzh.easyshell.qa.record.ConstraintEffectScenario;
import cn.oyzh.easyshell.qa.record.DataTypeScenario;
import cn.oyzh.easyshell.qa.record.DefaultValueScenario;
import cn.oyzh.easyshell.qa.record.DeleteScenario;
import cn.oyzh.easyshell.qa.record.FilterScenario;
import cn.oyzh.easyshell.qa.record.GeneratedColumnScenario;
import cn.oyzh.easyshell.qa.record.InsertScenario;
import cn.oyzh.easyshell.qa.record.MultiDeleteFailureScenario;
import cn.oyzh.easyshell.qa.record.NoPrimaryKeyScenario;
import cn.oyzh.easyshell.qa.record.PagingScenario;
import cn.oyzh.easyshell.qa.record.RecordDriver;
import cn.oyzh.easyshell.qa.record.RecordScenario;
import cn.oyzh.easyshell.qa.record.TdsqlRecordDriver;
import cn.oyzh.easyshell.qa.record.TriggerEffectScenario;
import cn.oyzh.easyshell.qa.record.UpdateScenario;
import cn.oyzh.easyshell.qa.record.ViewScenario;
import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
import cn.oyzh.easyshell.tdsql.object.TdsqlDatabase;
import cn.oyzh.easyshell.util.tdsql.ShellTdsqlColumnUtil;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * TDSQL 真库记录页矩阵测试。
 *
 * <p>通过真实连接和真实树节点 target 复用统一的 16 个记录场景，验证 TDSQL 专用协议包
 * 的增删改查、过滤、分页、生成列、约束、视图写入与复合场景。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TdsqlRecordMatrixTest {

    private static final String HOST = property("tdsql.host", "TDSQL_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("tdsql.port", "TDSQL_PORT", "13307"));
    private static final String USER = property("tdsql.user", "TDSQL_USER", "root");
    private static final String PASSWORD = property("tdsql.password", "TDSQL_PASSWORD", "123456");
    private static final String DATABASE = "easyshell_tdsql_record_it";

    private static ShellTdsqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("TDSQL endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTdsqlColumnUtil.init();
        ensureDriver();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.TDSQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        client = new ShellTdsqlClient(connect);
        client.start(5000);
        assertTrue("TDSQL client should connect", client.isConnected());
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        TdsqlDatabase database = new TdsqlDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        client.executeSqlSimple(DATABASE, null,
                "SET SESSION sql_mode = CONCAT(@@sql_mode, ',ANSI_QUOTES')");
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    @Test
    public void runTdsqlRecordMatrix() {
        RecordDriver driver = new TdsqlRecordDriver(client, DATABASE);
        CoverageMatrix matrix = new CoverageMatrix();
        for (RecordScenario scenario : scenarios()) {
            int before = matrix.failureCount();
            try {
                scenario.run(driver, matrix);
            } catch (AssertionError ex) {
                if (matrix.failureCount() == before) {
                    matrix.record(scenario.name(), driver.id(), CoverageMatrix.Status.FAIL,
                            String.valueOf(ex.getMessage()));
                }
            } catch (Exception ex) {
                matrix.record(scenario.name(), driver.id(), CoverageMatrix.Status.FAIL,
                        "场景异常: " + ex);
            }
        }
        String report = matrix.render();
        System.out.println(report);
        assertFalse("TDSQL 记录矩阵存在失败单元格:" + matrix.failureSummary(), matrix.hasFailure());
    }

    private static List<RecordScenario> scenarios() {
        return List.of(
                new ColumnMetadataScenario(),
                new DefaultValueScenario(),
                new GeneratedColumnScenario(),
                new ConstraintEffectScenario(),
                new TriggerEffectScenario(),
                new InsertScenario(),
                new DeleteScenario(),
                new MultiDeleteFailureScenario(),
                new UpdateScenario(),
                new NoPrimaryKeyScenario(),
                new DataTypeScenario(),
                new FilterScenario(),
                new AdvancedFilterScenario(),
                new PagingScenario(),
                new ViewScenario(),
                new CompositeRecordScenario());
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value != null && !value.isBlank()) {
            return value;
        }
        value = System.getenv(env);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static void ensureDriver() throws Exception {
        JdbcDriver driver = ShellJdbcDriverContext.MANAGER.list().stream()
                .filter(item -> "TDSQL".equalsIgnoreCase(item.getType()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("TDSQL driver manifest is missing"));
        if (!driver.isInstalled()) {
            ShellJdbcDriverContext.MANAGER.install(driver, progress -> {
            });
        }
        assertTrue("TDSQL JDBC driver should be installed",
                ShellJdbcDriverContext.MANAGER.list().stream()
                        .anyMatch(item -> "TDSQL".equalsIgnoreCase(item.getType()) && item.isInstalled()));
    }
}
