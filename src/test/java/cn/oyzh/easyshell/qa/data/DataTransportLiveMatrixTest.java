package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.dolt.ShellDoltColumnUtil;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBColumnUtil;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbColumnUtil;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.easyshell.util.tidb.ShellTidbColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;

/**
 * 数据传输极端矩阵 · 七方言真库。
 *
 * <p>每种方言都在真实库的 source/target 作用域之间执行完整传输，断言逐值回读。
 * 覆盖范围、分页、压力、勾选、错误语义与本地矩阵一致。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class DataTransportLiveMatrixTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
        ShellPostgresqlColumnUtil.init();
        ShellMysqlColumnUtil.init();
        ShellMariadbColumnUtil.init();
        ShellTidbColumnUtil.init();
        ShellDoltColumnUtil.init();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
        ShellGreatsqlColumnUtil.init();
        ShellCockroachDBColumnUtil.init();
        ShellSqlServerColumnUtil.init();
        ShellOpenGaussColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellOracleColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOceanbaseColumnUtil.init();
    }

    @Test
    public void postgresqlTransport() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = ("easyshell_tr_s_" + suffix).toLowerCase(Locale.ROOT);
        String target = ("easyshell_tr_t_" + suffix).toLowerCase(Locale.ROOT);
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            execute(client, ep.database, "CREATE SCHEMA " + source);
            execute(client, ep.database, "CREATE SCHEMA " + target);
            run("pg-live", DBDialect.POSTGRESQL, client, client,
                    ep.database, ep.database, source, target,
                    ep.database + "." + source, ep.database + "." + target, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + source + " CASCADE",
                    "DROP SCHEMA IF EXISTS " + target + " CASCADE");
        }
    }

    @Test
    public void openGaussTransport() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = ("easyshell_tr_s_" + suffix).toLowerCase(Locale.ROOT);
        String target = ("easyshell_tr_t_" + suffix).toLowerCase(Locale.ROOT);
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            execute(client, ep.database, "CREATE SCHEMA " + source);
            execute(client, ep.database, "CREATE SCHEMA " + target);
            run("opengauss-live", DBDialect.OPENGAUSS, client, client,
                    ep.database, ep.database, source, target,
                    ep.database + "." + source, ep.database + "." + target, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + source + " CASCADE",
                    "DROP SCHEMA IF EXISTS " + target + " CASCADE");
        }
    }

    @Test
    public void cockroachdbTransport() throws Throwable {
        Endpoint ep = endpoint("COCKROACHDB", "127.0.0.1", 26257, "root", "defaultdb");
        Assume.assumeTrue("CockroachDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = ("easyshell_crdb_tr_s_" + suffix).toLowerCase(Locale.ROOT);
        String target = ("easyshell_crdb_tr_t_" + suffix).toLowerCase(Locale.ROOT);
        ShellCockroachDBClient client = null;
        try {
            client = open(ep, ShellPrototype.COCKROACHDB, ShellCockroachDBClient::new);
            execute(client, ep.database, "CREATE SCHEMA " + source);
            execute(client, ep.database, "CREATE SCHEMA " + target);
            run("cockroachdb-live", DBDialect.COCKROACHDB, client, client,
                    ep.database, ep.database, source, target,
                    ep.database + "." + source, ep.database + "." + target, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + source + " CASCADE",
                    "DROP SCHEMA IF EXISTS " + target + " CASCADE");
        }
    }

    @Test
    public void kingbaseTransport() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = ("easyshell_tr_s_" + suffix).toLowerCase(Locale.ROOT);
        String target = ("easyshell_tr_t_" + suffix).toLowerCase(Locale.ROOT);
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            execute(client, ep.database, "CREATE SCHEMA " + source);
            execute(client, ep.database, "CREATE SCHEMA " + target);
            run("kingbase-live", DBDialect.KINGBASE, client, client,
                    ep.database, ep.database, source, target,
                    ep.database + "." + source, ep.database + "." + target, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + source + " CASCADE",
                    "DROP SCHEMA IF EXISTS " + target + " CASCADE");
        }
    }

    @Test
    public void sqlServerTransport() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "easyshell_tr_s_" + suffix;
        String target = "easyshell_tr_t_" + suffix;
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            execute(client, ep.database, "CREATE SCHEMA [" + source + "]");
            execute(client, ep.database, "CREATE SCHEMA [" + target + "]");
            run("sqlserver-live", DBDialect.SQLSERVER, client, client,
                    ep.database, ep.database, source, target,
                    ep.database + "." + source, ep.database + "." + target, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS [" + source + "]",
                    "DROP SCHEMA IF EXISTS [" + target + "]");
        }
    }

    @Test
    public void mysqlTransport() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", "mysql");
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "easyshell_tr_s_" + suffix;
        String target = "easyshell_tr_t_" + suffix;
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            execute(client, null, "CREATE DATABASE `" + source + "`");
            execute(client, null, "CREATE DATABASE `" + target + "`");
            run("mysql-live", DBDialect.MYSQL, client, client,
                    source, target, null, null, source, target, true, "`");
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + source + "`",
                    "DROP DATABASE IF EXISTS `" + target + "`");
        }
    }

    @Test
    public void tidbTransport() throws Throwable {
        Endpoint ep = endpoint("TIDB", "127.0.0.1", 14000, "root", "mysql");
        Assume.assumeTrue("TiDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "easyshell_tr_s_" + suffix;
        String target = "easyshell_tr_t_" + suffix;
        ShellTidbClient client = null;
        try {
            client = open(ep, ShellPrototype.TIDB, ShellTidbClient::new);
            execute(client, null, "CREATE DATABASE `" + source + "`");
            execute(client, null, "CREATE DATABASE `" + target + "`");
            run("tidb-live", DBDialect.TIDB, client, client,
                    source, target, null, null, source, target, true, "`");
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + source + "`",
                    "DROP DATABASE IF EXISTS `" + target + "`");
        }
    }

    @Test
    public void doltTransport() throws Throwable {
        Endpoint ep = endpoint("DOLT", "127.0.0.1", 13309, "root", "demo");
        Assume.assumeTrue("Dolt endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "easyshell_tr_s_" + suffix;
        String target = "easyshell_tr_t_" + suffix;
        ShellDoltClient client = null;
        try {
            client = open(ep, ShellPrototype.DOLT, ShellDoltClient::new);
            execute(client, null, "CREATE DATABASE `" + source + "`");
            execute(client, null, "CREATE DATABASE `" + target + "`");
            run("dolt-live", DBDialect.DOLT, client, client,
                    source, target, null, null, source, target, true, "`");
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + source + "`",
                    "DROP DATABASE IF EXISTS `" + target + "`");
        }
    }

    @Test
    public void irisTransport() throws Throwable {
        Endpoint ep = endpoint("IRIS", "127.0.0.1", 11972, "_SYSTEM", "USER");
        assertTrue("IRIS endpoint must be reachable: " + ep.host + ":" + ep.port, isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "IRS_QA_TR_S_" + suffix;
        String target = "IRS_QA_TR_T_" + suffix;
        ShellIrisClient client = null;
        try {
            client = open(ep, ShellPrototype.IRIS, ShellIrisClient::new);
            execute(client, ep.database, "CREATE SCHEMA \"" + source + "\"");
            execute(client, ep.database, "CREATE SCHEMA \"" + target + "\"");
            run("iris-live", DBDialect.IRIS, client, client,
                    ep.database, ep.database, source, target,
                    ep.database + "." + source, ep.database + "." + target, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS \"" + source + "\" CASCADE",
                    "DROP SCHEMA IF EXISTS \"" + target + "\" CASCADE");
        }
    }

    @Test
    public void mariadbTransport() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", "mysql");
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "easyshell_tr_s_" + suffix;
        String target = "easyshell_tr_t_" + suffix;
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            execute(client, null, "CREATE DATABASE `" + source + "`");
            execute(client, null, "CREATE DATABASE `" + target + "`");
            run("mariadb-live", DBDialect.MARIADB, client, client,
                    source, target, null, null, source, target, true, "`");
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + source + "`",
                    "DROP DATABASE IF EXISTS `" + target + "`");
        }
    }

    @Test
    public void greatsqlTransport() throws Throwable {
        Endpoint ep = endpoint("GREATSQL", "127.0.0.1", 13307, "root", "mysql");
        Assume.assumeTrue("GreatSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "easyshell_tr_s_" + suffix;
        String target = "easyshell_tr_t_" + suffix;
        ShellGreatsqlClient client = null;
        try {
            client = open(ep, ShellPrototype.GREATSQL, ShellGreatsqlClient::new);
            execute(client, null, "CREATE DATABASE `" + source + "`");
            execute(client, null, "CREATE DATABASE `" + target + "`");
            run("greatsql-live", DBDialect.GREATSQL, client, client,
                    source, target, null, null, source, target, true, "`");
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + source + "`",
                    "DROP DATABASE IF EXISTS `" + target + "`");
        }
    }

    @Test
    public void oceanbaseTransport() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", "demo");
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix().toLowerCase(Locale.ROOT);
        String source = "easyshell_tr_s_" + suffix;
        String target = "easyshell_tr_t_" + suffix;
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            execute(client, null, "CREATE DATABASE `" + source + "`");
            execute(client, null, "CREATE DATABASE `" + target + "`");
            run("oceanbase-live", DBDialect.OCEANBASE, client, client,
                    source, target, null, null, source, target, true, "`");
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + source + "`",
                    "DROP DATABASE IF EXISTS `" + target + "`");
        }
    }

    @Test
    public void db2Transport() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "QA_TR_S_" + suffix;
        String target = "QA_TR_T_" + suffix;
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            execute(client, ep.database, "CREATE SCHEMA " + source);
            execute(client, ep.database, "CREATE SCHEMA " + target);
            run("db2-live", DBDialect.DB2, client, client,
                    ep.database, ep.database, source, target, source, target, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA " + source + " RESTRICT",
                    "DROP SCHEMA " + target + " RESTRICT");
        }
    }

    @Test
    public void damengTransport() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "QA_TR_S_" + suffix;
        String target = "QA_TR_T_" + suffix;
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            execute(client, null, "CREATE SCHEMA \"" + source + "\"");
            execute(client, null, "CREATE SCHEMA \"" + target + "\"");
            run("dameng-live", DBDialect.DAMENG, client, client,
                    ep.database, ep.database, source, target, source, target, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS \"" + source + "\" CASCADE",
                    "DROP SCHEMA IF EXISTS \"" + target + "\" CASCADE");
        }
    }

    @Test
    public void oracleTransport() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String suffix = randomSuffix();
        String source = "QATS" + suffix;
        String target = "QATT" + suffix;
        ShellOracleClient client = null;
        try {
            createOracleSchema(ep, source);
            createOracleSchema(ep, target);
            ShellConnect connect = new ShellConnect();
            connect.setType(ShellPrototype.ORACLE);
            connect.setHost(ep.host + ":" + ep.port);
            connect.setDatabase(ep.database);
            connect.setUser(ep.user);
            connect.setPassword(ep.password);
            connect.setConnectTimeOut(10);
            client = new ShellOracleClient(connect);
            client.start(10000);
            assertTrue("Oracle 真库连接失败", client.isConnected());
            run("oracle-live", DBDialect.ORACLE, client, client,
                    ep.database, ep.database, source, target, source, target, false);
        } finally {
            dropOracleSchema(ep, source);
            dropOracleSchema(ep, target);
            if (client != null) {
                client.close();
            }
        }
    }

    private static void run(String id, DBDialect dialect, DBClient source, DBClient target,
                            String sourceDb, String targetDb, String sourceSchema, String targetSchema,
                            String sourceScope, String targetScope, boolean escapeBackslash) throws Throwable {
        run(id, dialect, source, target, sourceDb, targetDb, sourceSchema, targetSchema,
                sourceScope, targetScope, escapeBackslash, "\"");
    }

    private static void run(String id, DBDialect dialect, DBClient source, DBClient target,
                            String sourceDb, String targetDb, String sourceSchema, String targetSchema,
                            String sourceScope, String targetScope, boolean escapeBackslash,
                            String quote) throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        SimpleLiveDbDriver driver = new SimpleLiveDbDriver(id, dialect, source, sourceDb, sourceSchema, quote);
        ShellDataAdapter adapter = ShellDataAdapters.of(source);
        assertNotNull("data adapter is required: " + id, adapter);
        String suffix = randomSuffix();
        try {
            ScenarioAssert.check(driver, matrix, "ui-default-scope", "数据传输页可解析并选中默认作用域", () -> {
                String defaultScope = adapter.defaultScope(source);
                String scope = StringUtil.isNotBlank(defaultScope) ? defaultScope : sourceScope;
                ScenarioAssert.isTrue(StringUtil.isNotBlank(scope), "默认作用域不能为空: " + id);
                // 下拉框按候选项忽略大小写匹配选中（如 db2inst1 → DB2INST1），断言与 UI 选中口径一致
                ScenarioAssert.isTrue(adapter.scopes(source).stream().anyMatch(s -> s.equalsIgnoreCase(scope)),
                        "默认作用域不在可选列表中: " + scope + ", 可选=" + adapter.scopes(source));
            });
            DataTransportSupport.Lane lane = new DataTransportSupport.Lane(id, driver, source, target,
                    sourceDb, targetDb, sourceSchema, targetSchema, sourceScope, targetScope, escapeBackslash);
            DataTransportSupport.runMatrix(lane, adapter, matrix, suffix, 150);
        } finally {
            System.out.println(matrix.render());
            assertFalse(id + " 传输矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static void execute(DBClient client, String database, String sql) {
        client.executeSqlSimple(database, null, sql);
    }

    private static void close(ShellBaseClient client, String database, String dropSource, String dropTarget) {
        if (client == null) {
            return;
        }
        for (String sql : new String[]{dropSource, dropTarget}) {
            if (sql == null) {
                continue;
            }
            try {
                ((DBClient) client).executeSql(database, null, sql);
            } catch (Exception ignored) {
                // 清理不掩盖测试结论
            }
        }
        try {
            client.close();
        } catch (Exception ignored) {
        }
    }

    private static void createOracleSchema(Endpoint ep, String schema) throws Exception {
        try (java.sql.Connection connection = oracleConnection(ep);
             java.sql.Statement statement = connection.createStatement()) {
            statement.execute("CREATE USER \"" + schema + "\" IDENTIFIED BY \"QaTrPass123\""
                    + " DEFAULT TABLESPACE USERS TEMPORARY TABLESPACE TEMP QUOTA UNLIMITED ON USERS");
            statement.execute("GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW, CREATE SEQUENCE,"
                    + " CREATE PROCEDURE, CREATE TRIGGER, CREATE TYPE TO \"" + schema + "\"");
        }
    }

    private static void dropOracleSchema(Endpoint ep, String schema) {
        try (java.sql.Connection connection = oracleConnection(ep);
             java.sql.Statement statement = connection.createStatement()) {
            statement.execute("DROP USER \"" + schema + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

    private static java.sql.Connection oracleConnection(Endpoint ep) throws Exception {
        // 批内先跑隔离驱动用例后，全局 DriverManager 只剩类加载器不匹配的隔离副本，
        // 必须先用应用类加载器把 oracle.jdbc.OracleDriver 注册进去
        QaDefaults.loadDriver("ORACLE");
        java.util.Properties properties = new java.util.Properties();
        properties.setProperty("user", ep.user);
        properties.setProperty("password", ep.password);
        return java.sql.DriverManager.getConnection("jdbc:oracle:thin:@//" + ep.host + ":" + ep.port
                + "/" + ep.database, properties);
    }

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                  Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        int timeout = "Oceanbase".equalsIgnoreCase(prototype) ? 120 : 10;
        connect.setConnectTimeOut(timeout);
        T client = factory.apply(connect);
        client.start(timeout * 1000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static Endpoint endpoint(String prefix, String defaultHost, int defaultPort,
                                     String defaultUser, String defaultDatabase) {
        String key = prefix.toLowerCase(Locale.ROOT);
        return new Endpoint(
                System.getProperty(key + ".host", env(prefix + "_HOST", defaultHost)),
                Integer.parseInt(System.getProperty(key + ".port",
                        env(prefix + "_PORT", String.valueOf(defaultPort)))),
                System.getProperty(key + ".user", env(prefix + "_USER", defaultUser)),
                System.getProperty(key + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
                System.getProperty(key + ".database", env(prefix + "_DATABASE", defaultDatabase)));
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String randomSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private static final class Endpoint {
        private final String host;
        private final int port;
        private final String user;
        private final String password;
        private final String database;

        private Endpoint(String host, int port, String user, String password, String database) {
            this.host = host;
            this.port = port;
            this.user = user;
            this.password = password;
            this.database = database;
        }
    }
}
