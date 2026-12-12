package cn.oyzh.easyshell.postgresql;

import cn.oyzh.common.dto.Paging;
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
import cn.oyzh.easyshell.qa.record.PostgresqlRecordDriver;
import cn.oyzh.easyshell.qa.record.RecordOps;
import cn.oyzh.easyshell.qa.record.RecordScenario;
import cn.oyzh.easyshell.qa.record.TriggerEffectScenario;
import cn.oyzh.easyshell.qa.record.UpdateScenario;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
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
 * PostgreSQL 真库记录页 lane：真实连接 + 真实树节点 target，跑记录页核心场景。
 *
 * <p>不复用 H2/SQLite 的 DeleteScenario（其回读用 GROUP_CONCAT，PG 不支持），
 * 也不复用 ViewScenario 的可更新视图写入分支；视图查询/过滤在本类用 PG 合法 SQL 单独覆盖。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class PostgresqlRecordLiveTest {

    private static final String HOST = property("pg.host", "PG_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("pg.port", "PG_PORT", "15432"));
    private static final String USER = property("pg.user", "PG_USER", "postgres");
    private static final String PASSWORD = property("pg.password", "PG_PASSWORD", "");
    private static final String DATABASE = property("pg.database", "PG_DATABASE", "postgres");
    private static final String SCHEMA = "easyshell_pg_record_live";

    private static ShellPostgresqlClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(HOST, PORT));
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellPostgresqlColumnUtil.init();
        client = openClient();
        PostgresqlSchema schema = new PostgresqlSchema();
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
    public void recordScenariosPassOnRealPostgres() {
        PostgresqlRecordDriver driver = new PostgresqlRecordDriver(client, DATABASE, SCHEMA);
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
                new CompositeRecordScenario());
        for (RecordScenario scenario : scenarios) {
            runScenario(scenario, driver, matrix);
        }
        viewQueryAndFilter(driver, matrix);
        String report = matrix.render();
        System.out.println(report);
        assertFalse("存在失败的测试单元格:" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 视图记录查询与过滤（PG 合法 SQL，避免依赖可更新视图写入）。
     */
    private static void viewQueryAndFilter(PostgresqlRecordDriver driver, CoverageMatrix matrix) {
        String base = "QA_LIVE_VIEW_BASE";
        String view = "QA_LIVE_VIEW";
        driver.dropView(view);
        driver.dropTable(base);
        driver.createTable(base, "\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(64)");
        driver.exec("INSERT INTO " + driver.qualified(base)
                + " VALUES (1,'a'),(2,'b')");
        driver.createView(view, "SELECT \"ID\", \"NAME\" FROM " + driver.qualified(base));
        try {
            var target = driver.viewTarget(view);
            Paging<DBRecord> all = RecordOps.page(target, 0, 10, List.of());
            record(matrix, driver, "view-live", "view-page", () ->
                    org.junit.Assert.assertEquals(2L, all.count()));
            DBColumn name = RecordOps.column(target, "NAME");
            DBRecordFilter filter = driver.newFilter(name,
                    DBEqCondition.of(driver.db().dialect()), "b");
            Paging<DBRecord> filtered = RecordOps.page(target, 0, 10, List.of(filter));
            record(matrix, driver, "view-live", "view-filter", () ->
                    org.junit.Assert.assertEquals(1L, filtered.count()));
        } finally {
            driver.dropView(view);
            driver.dropTable(base);
        }
    }

    private static void runScenario(RecordScenario scenario, PostgresqlRecordDriver driver,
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

    private static void record(CoverageMatrix matrix, PostgresqlRecordDriver driver,
                               String scenario, String step, Runnable check) {
        try {
            check.run();
            matrix.record(scenario, driver.id(), CoverageMatrix.Status.PASS, step);
        } catch (Throwable ex) {
            matrix.record(scenario, driver.id(), CoverageMatrix.Status.FAIL,
                    step + " -> " + ex);
        }
    }

    private static ShellPostgresqlClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        ShellPostgresqlClient shellClient = new ShellPostgresqlClient(connect);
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
