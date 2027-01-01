package cn.oyzh.easyshell.cockroachdb;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.record.AdvancedFilterScenario;
import cn.oyzh.easyshell.qa.record.ColumnMetadataScenario;
import cn.oyzh.easyshell.qa.record.CompositeRecordScenario;
import cn.oyzh.easyshell.qa.record.ConstraintEffectScenario;
import cn.oyzh.easyshell.qa.record.DataTypeScenario;
import cn.oyzh.easyshell.qa.record.DefaultValueScenario;
import cn.oyzh.easyshell.qa.record.FilterScenario;
import cn.oyzh.easyshell.qa.record.GeneratedColumnScenario;
import cn.oyzh.easyshell.qa.record.InsertScenario;
import cn.oyzh.easyshell.qa.record.MultiDeleteFailureScenario;
import cn.oyzh.easyshell.qa.record.NoPrimaryKeyScenario;
import cn.oyzh.easyshell.qa.record.PagingScenario;
import cn.oyzh.easyshell.qa.record.CockroachDBRecordDriver;
import cn.oyzh.easyshell.qa.record.RecordOps;
import cn.oyzh.easyshell.qa.record.RecordScenario;
import cn.oyzh.easyshell.qa.record.TriggerEffectScenario;
import cn.oyzh.easyshell.qa.record.UpdateScenario;
import cn.oyzh.easyshell.qa.record.ViewScenario;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSchema;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBColumnUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBEqCondition;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordFilter;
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
 * CockroachDB 真库记录页 lane：真实连接 + 真实树节点 target，跑记录页核心场景。
 *
 * <p>不复用 H2/SQLite 的 DeleteScenario（其回读用 GROUP_CONCAT，PG 不支持）；
 * 简单视图原生可更新，复用 {@link ViewScenario} 验证视图记录页编辑链路。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBRecordLiveTest {

    private static final String HOST = property("cockroachdb.host", "COCKROACHDB_HOST", "127.0.0.1");

    private static final int PORT = Integer.parseInt(property("cockroachdb.port", "COCKROACHDB_PORT", "26257"));

    private static final String USER = property("cockroachdb.user", "COCKROACHDB_USER", "root");

    private static final String PASSWORD = property("cockroachdb.password", "COCKROACHDB_PASSWORD", "");

    private static final String DATABASE = property("cockroachdb.database", "COCKROACHDB_DATABASE", "defaultdb");

    private static final String SCHEMA = "easyshell_crdb_record_live";

    private static ShellCockroachDBClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("CockroachDB endpoint is not reachable", isReachable(HOST, PORT));
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellCockroachDBColumnUtil.init();
        client = openClient();
        CockroachDBSchema schema = new CockroachDBSchema();
        schema.setDbName(DATABASE);
        schema.setName(SCHEMA);
        if (client.existSchema(DATABASE, SCHEMA)) {
            client.dropSchema(DATABASE, SCHEMA);
        }
        client.createSchema(schema);
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null && client.existSchema(DATABASE, SCHEMA)) {
                client.dropSchema(DATABASE, SCHEMA);
            }
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论。
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 在真库上运行跨方言可移植的记录页场景。
     */
    @Test
    public void recordScenariosPassOnRealCockroachDB() {
        CockroachDBRecordDriver driver = new CockroachDBRecordDriver(client, DATABASE, SCHEMA);
        CoverageMatrix matrix = new CoverageMatrix();
        List<RecordScenario> scenarios = List.of(
                new ColumnMetadataScenario(),
                new DefaultValueScenario(),
                new GeneratedColumnScenario(),
                new ConstraintEffectScenario(),
                new TriggerEffectScenario(),
                new InsertScenario(),
                new MultiDeleteFailureScenario(),
                new UpdateScenario(),
                new NoPrimaryKeyScenario(),
                new DataTypeScenario(),
                new FilterScenario(),
                new AdvancedFilterScenario(),
                new PagingScenario(),
                new ViewScenario(),
                new CompositeRecordScenario());
        for (RecordScenario scenario : scenarios) {
            runScenario(scenario, driver, matrix);
        }
        String report = matrix.render();
        JulLog.info("{}", report);
        assertFalse("存在失败的测试单元格:" + matrix.failureSummary(), matrix.hasFailure());
    }

    private static void runScenario(RecordScenario scenario, CockroachDBRecordDriver driver,
                                    CoverageMatrix matrix) {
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

    private static void record(CoverageMatrix matrix, CockroachDBRecordDriver driver,
                               String scenario, String step, Runnable check) {
        try {
            check.run();
            matrix.record(scenario, driver.id(), CoverageMatrix.Status.PASS, step);
        } catch (Throwable ex) {
            matrix.record(scenario, driver.id(), CoverageMatrix.Status.FAIL,
                    step + " -> " + ex);
        }
    }

    private static ShellCockroachDBClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.COCKROACHDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        ShellCockroachDBClient shellClient = new ShellCockroachDBClient(connect);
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
