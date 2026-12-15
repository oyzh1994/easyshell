package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.record.DBRecord;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * SQLServer / DB2 / 达梦 / Oracle 真库记录页 lane。
 *
 * <p>凭据全部从环境变量注入（由连接导出文件在外部读取），源码不保存密码。
 * 视图写入与纯 SQL 触发器按方言能力显式 SKIP，避免把方言限制误判为产品缺陷。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class MultiDialectRecordLiveTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOracleColumnUtil.init();
    }

    @Test
    public void sqlServerRecordScenarios() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "EASYSHELL_SQLSERVER");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellSqlServerClient client = null;
        String schema = "easyshell_record_live";
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            exec(client, ep.database, null, "DROP SCHEMA IF EXISTS " + schema);
            exec(client, ep.database, null, "CREATE SCHEMA " + schema);
            ReflectiveRecordDriver driver = new ReflectiveRecordDriver(
                    "sqlserver-live", DBDialect.SQLSERVER, client, ep.database, schema, "\"",
                    "sqlserver", "SqlServer",
                    "cn.oyzh.easyshell.sqlserver.object.SqlServerRecordFilter",
                    "\"ID\" INT IDENTITY(1,1) PRIMARY KEY", true, DialectProfile.sqlServer());
            run(driver);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema);
        }
    }

    @Test
    public void db2RecordScenarios() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellDb2Client client = null;
        String schema = "EASYSHELL_RECORD_LIVE";
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            exec(client, ep.database, null, "DROP SCHEMA " + schema + " RESTRICT");
            exec(client, ep.database, null, "CREATE SCHEMA " + schema);
            ReflectiveRecordDriver driver = new ReflectiveRecordDriver(
                    "db2-live", DBDialect.DB2, client, ep.database, schema, "\"",
                    "db2", "Db2",
                    "cn.oyzh.easyshell.db2.object.Db2RecordFilter",
                    "\"ID\" INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY", true, DialectProfile.db2());
            run(driver);
        } finally {
            close(client, ep.database, "DROP SCHEMA " + schema + " RESTRICT");
        }
    }

    @Test
    public void damengRecordScenarios() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellDamengClient client = null;
        String schema = ep.user.toUpperCase(java.util.Locale.ROOT);
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            ReflectiveRecordDriver driver = new ReflectiveRecordDriver(
                    "dameng-live", DBDialect.DAMENG, client, null, schema, "\"",
                    "dameng", "Dameng",
                    "cn.oyzh.easyshell.dameng.object.DamengRecordFilter",
                    "\"ID\" INT IDENTITY(1,1) PRIMARY KEY", false, DialectProfile.dameng());
            run(driver);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void oracleRecordScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellOracleClient client = null;
        String schema = ep.user.toUpperCase(java.util.Locale.ROOT);
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            ReflectiveRecordDriver driver = new ReflectiveRecordDriver(
                    "oracle-live", DBDialect.ORACLE, client, ep.database, schema, "\"",
                    "oracle", "Oracle",
                    "cn.oyzh.easyshell.oracle.object.OracleRecordFilter",
                    "\"ID\" NUMBER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY", false, DialectProfile.oracle());
            run(driver);
        } finally {
            close(client, ep.database, null);
        }
    }

    private static void run(RecordDriver driver) {
        CoverageMatrix matrix = new CoverageMatrix();
        // 单场景调试：-Dqa.record.scenario=insert-record。DB2 元数据查询慢时用于逐场景定位。
        String onlyScenario = System.getProperty("qa.record.scenario");
        List<RecordScenario> scenarios = List.of(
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
        for (RecordScenario scenario : scenarios) {
            if (onlyScenario != null && !onlyScenario.isEmpty()
                    && !onlyScenario.equals(scenario.name())) {
                continue;
            }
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
        if (onlyScenario == null || onlyScenario.isEmpty()) {
            viewQuery(driver, matrix);
        }
        System.out.println(matrix.render());
        if (matrix.hasFailure()) {
            System.out.println("FAILURE_DETAIL " + driver.id() + ":\n" + matrix.failureSummary());
        }
        assertFalse("存在失败的测试单元格:" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 视图查询/过滤：所有方言都应支持，不依赖视图写入能力。
     */
    private static void viewQuery(RecordDriver driver, CoverageMatrix matrix) {
        String base = "QA_LIVE_VIEW_BASE";
        String view = "QA_LIVE_VIEW";
        driver.dropView(view);
        driver.dropTable(base);
        driver.createTable(base, driver.primaryKeyColumnDdl() + ", \"NAME\" VARCHAR(64)");
        driver.exec("INSERT INTO " + driver.qualified(base) + " VALUES (1,'a'),(2,'b')");
        driver.createView(view, "SELECT \"ID\", \"NAME\" FROM " + driver.qualified(base));
        try {
            ShellRecordTarget target = driver.viewTarget(view);
            Paging<DBRecord> page = RecordOps.page(target, 0, 10, List.of());
            matrix.record("view-live", driver.id(), CoverageMatrix.Status.PASS,
                    "view-page:" + page.count());
        } catch (Throwable ex) {
            matrix.record("view-live", driver.id(), CoverageMatrix.Status.FAIL, "view:" + ex);
        } finally {
            driver.dropView(view);
            driver.dropTable(base);
        }
    }

    private static Endpoint endpoint(String prefix, String host, int port, String user, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase() + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase() + ".port", env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase() + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase() + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
                System.getProperty(prefix.toLowerCase() + ".database", env(prefix + "_DATABASE", database)));
    }

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                java.util.function.Function<ShellConnect, T> factory)
            throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        T client = factory.apply(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static void exec(DBClient client, String database, String schema, String sql) {
        if (sql == null) {
            return;
        }
        try {
            client.executeSql(database, schema, sql);
        } catch (Exception ignored) {
            // 清理阶段的 DROP 失败不掩盖测试结论。
        }
    }

    private static <T extends ShellBaseClient & DBClient> void close(T client, String database, String cleanupSql) throws Exception {
        if (client == null) {
            return;
        }
        exec(client, database, null, cleanupSql);
        client.close();
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static final class Endpoint {
        final String host;
        final int port;
        final String user;
        final String password;
        final String database;

        Endpoint(String host, int port, String user, String password, String database) {
            this.host = host;
            this.port = port;
            this.user = user;
            this.password = password;
            this.database = database;
        }
    }
}
