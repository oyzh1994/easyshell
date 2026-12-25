package cn.oyzh.easyshell.mysql;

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
import cn.oyzh.easyshell.qa.record.MysqlRecordDriver;
import cn.oyzh.easyshell.qa.record.PolardbxRecordDriver;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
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
 * MySQL / MariaDB 真库记录页 lane：真实连接 + 真实树节点 target。
 *
 * <p>会话打开 ANSI_QUOTES，使记录场景中的标准双引号标识符在 MySQL 家族同样生效。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class MysqlFamilyRecordLiveTest {

    private static final String MYSQL_HOST = property("mysql.host", "MYSQL_HOST", "127.0.0.1");
    private static final int MYSQL_PORT = Integer.parseInt(property("mysql.port", "MYSQL_PORT", "33306"));
    private static final String MYSQL_USER = property("mysql.user", "MYSQL_USER", "root");
    private static final String MYSQL_PASSWORD = property("mysql.password", "MYSQL_PASSWORD", QaDefaults.password("MYSQL"));
    private static final String MARIA_HOST = property("mariadb.host", "MARIADB_HOST", "127.0.0.1");
    private static final int MARIA_PORT = Integer.parseInt(property("mariadb.port", "MARIADB_PORT", "33307"));
    private static final String MARIA_USER = property("mariadb.user", "MARIADB_USER", "root");
    private static final String MARIA_PASSWORD = property("mariadb.password", "MARIADB_PASSWORD", QaDefaults.password("MARIADB"));
    private static final String POLAR_HOST = property("polardbx.host", "POLARDBX_HOST", "127.0.0.1");
    private static final int POLAR_PORT = Integer.parseInt(property("polardbx.port", "POLARDBX_PORT", "33308"));
    private static final String POLAR_USER = property("polardbx.user", "POLARDBX_USER", "polardbx_root");
    private static final String POLAR_PASSWORD = property("polardbx.password", "POLARDBX_PASSWORD", "123456");

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void mysqlRecordScenarios() throws Throwable {
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(MYSQL_HOST, MYSQL_PORT));
        String database = "easyshell_mysql_record_live";
        ShellMysqlClient client = null;
        try {
            client = openMysql();
            prepare(client, database);
            MysqlRecordDriver driver = new MysqlRecordDriver(client, database);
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

    @Test
    public void polardbxRecordScenarios() throws Throwable {
        Assume.assumeTrue("PolarDB-X endpoint is not reachable", isReachable(POLAR_HOST, POLAR_PORT));
        String database = "easyshell_polardbx_record_live";
        ShellPolardbxClient client = null;
        try {
            client = openPolardbx();
            prepare(client, database);
            PolardbxRecordDriver driver = new PolardbxRecordDriver(client, database);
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

    private static void prepare(ShellPolardbxClient client, String database) {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
        client.executeSqlSimple(null, null,
                "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4");
        // PolarDB-X 的 GLOBAL sql_mode 不可改，会话也不固定；ANSI_QUOTES 由驱动在执行前把双引号转成反引号处理
        client.executeSqlSimple(database, null,
                "SET SESSION sql_mode = CONCAT(@@sql_mode, ',ANSI_QUOTES')");
    }

    private static void prepare(ShellMysqlClient client, String database) {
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

    private static ShellMysqlClient openMysql() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MYSQL);
        connect.setHost(MYSQL_HOST + ":" + MYSQL_PORT);
        connect.setUser(MYSQL_USER);
        connect.setPassword(MYSQL_PASSWORD);
        connect.setDatabase("mysql");
        connect.setConnectTimeOut(5);
        ShellMysqlClient client = new ShellMysqlClient(connect);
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

    private static ShellPolardbxClient openPolardbx() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POLARDBX);
        connect.setHost(POLAR_HOST + ":" + POLAR_PORT);
        connect.setUser(POLAR_USER);
        connect.setPassword(POLAR_PASSWORD);
        connect.setDatabase("mysql");
        connect.setConnectTimeOut(Integer.getInteger("polardbx.timeout", 300));
        ShellPolardbxClient client = new ShellPolardbxClient(connect);
        client.start(Integer.getInteger("polardbx.timeout", 300) * 1000);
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
