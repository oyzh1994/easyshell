package cn.oyzh.easyshell.greatsql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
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
import cn.oyzh.easyshell.qa.record.MariadbRecordDriver;
import cn.oyzh.easyshell.qa.record.MultiDeleteFailureScenario;
import cn.oyzh.easyshell.qa.record.GreatsqlRecordDriver;
import cn.oyzh.easyshell.qa.record.NoPrimaryKeyScenario;
import cn.oyzh.easyshell.qa.record.PagingScenario;
import cn.oyzh.easyshell.qa.record.RecordScenario;
import cn.oyzh.easyshell.qa.record.TriggerEffectScenario;
import cn.oyzh.easyshell.qa.record.UpdateScenario;
import cn.oyzh.easyshell.qa.record.ViewScenario;
import cn.oyzh.fx.db.record.DBRecordFilter;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import cn.oyzh.easyshell.qa.record.RecordDriver;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * GreatSQL / MariaDB 真库记录页 lane：真实连接 + 真实树节点 target。
 *
 * <p>会话打开 ANSI_QUOTES，使记录场景中的标准双引号标识符在 GreatSQL 家族同样生效。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class GreatsqlFamilyRecordLiveTest {

    private static final String GREATSQL_HOST = property("greatsql.host", "GREATSQL_HOST", "127.0.0.1");
    private static final int GREATSQL_PORT = Integer.parseInt(property("greatsql.port", "GREATSQL_PORT", "13307"));
    private static final String GREATSQL_USER = property("greatsql.user", "GREATSQL_USER", "root");
    private static final String GREATSQL_PASSWORD = property("greatsql.password", "GREATSQL_PASSWORD", QaDefaults.password("GREATSQL"));
    private static final String MARIA_HOST = property("mariadb.host", "MARIADB_HOST", "127.0.0.1");
    private static final int MARIA_PORT = Integer.parseInt(property("mariadb.port", "MARIADB_PORT", "33306"));
    private static final String MARIA_USER = property("mariadb.user", "MARIADB_USER", "root");
    private static final String MARIA_PASSWORD = property("mariadb.password", "MARIADB_PASSWORD", QaDefaults.password("MARIADB"));

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void greatsqlRecordScenarios() throws Throwable {
        Assume.assumeTrue("GreatSQL endpoint is not reachable", isReachable(GREATSQL_HOST, GREATSQL_PORT));
        String database = "easyshell_greatsql_record_live";
        ShellGreatsqlClient client = null;
        try {
            client = openGreatsql();
            prepare(client, database);
            GreatsqlRecordDriver driver = new GreatsqlRecordDriver(client, database);
            CoverageMatrix matrix = new CoverageMatrix();
            runScenarios(driver, matrix);
            System.out.println(matrix.render());
            assertFalse("存在失败的测试单元格:" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论。
                }
                client.close();
            }
        }
    }

    @Test
    public void mariadbRecordScenarios() throws Throwable {
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(MARIA_HOST, MARIA_PORT));
        String database = "easyshell_mariadb_record_live";
        ShellMariadbClient client = null;
        try {
            client = openMariadb();
            prepare(client, database);
            MariadbRecordDriver driver = new MariadbRecordDriver(client, database);
            CoverageMatrix matrix = new CoverageMatrix();
            runScenarios(driver, matrix);
            System.out.println(matrix.render());
            assertFalse("存在失败的测试单元格:" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论。
                }
                client.close();
            }
        }
    }

    private static void prepare(ShellGreatsqlClient client, String database) {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
        client.executeSqlSimple(null, null,
                "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4");
        client.executeSqlSimple(database, null,
                "SET SESSION sql_mode = CONCAT(@@sql_mode, ',ANSI_QUOTES')");
    }

    private static void prepare(ShellMariadbClient client, String database) {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
        client.executeSqlSimple(null, null,
                "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4");
        client.executeSqlSimple(database, null,
                "SET SESSION sql_mode = CONCAT(@@sql_mode, ',ANSI_QUOTES')");
    }

    private static void runScenarios(RecordDriver driver,
                                     CoverageMatrix matrix) {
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
    }

    private static ShellGreatsqlClient openGreatsql() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.GREATSQL);
        connect.setHost(GREATSQL_HOST + ":" + GREATSQL_PORT);
        connect.setUser(GREATSQL_USER);
        connect.setPassword(GREATSQL_PASSWORD);
        connect.setDatabase("mysql");
        connect.setConnectTimeOut(5);
        ShellGreatsqlClient client = new ShellGreatsqlClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        return client;
    }

    private static ShellMariadbClient openMariadb() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MARIADB);
        connect.setHost(MARIA_HOST + ":" + MARIA_PORT);
        connect.setUser(MARIA_USER);
        connect.setPassword(MARIA_PASSWORD);
        connect.setDatabase("mysql");
        connect.setConnectTimeOut(5);
        ShellMariadbClient client = new ShellMariadbClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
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

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }
}
