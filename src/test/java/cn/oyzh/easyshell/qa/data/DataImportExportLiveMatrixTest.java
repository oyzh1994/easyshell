package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseColumnUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;

/**
 * 数据导入 / 导出极端矩阵 · 七方言真库。
 *
 * <p>复用本地矩阵的全部场景，仅把执行入口换成真实 DBClient 与真实文件往返。
 * 库/模式使用随机后缀隔离；每个场景最终都在真实库逐列回读，能力差异显式 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class DataImportExportLiveMatrixTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
        ShellPostgresqlColumnUtil.init();
        ShellKingbaseColumnUtil.init();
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
    public void postgresqlImportExport() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        // PostgreSQL 未加引号的 DDL 会把标识符折叠为小写，模式名必须显式小写。
        String schema = ("easyshell_data_ie_live_" + randomSuffix()).toLowerCase(Locale.ROOT);
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("pg-live", DBDialect.POSTGRESQL, ep.database, schema, "\"", false));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void openGaussImportExport() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        // openGauss 未加引号的 DDL 会把标识符折叠为小写，模式名必须显式小写。
        String schema = ("easyshell_data_ie_live_" + randomSuffix()).toLowerCase(Locale.ROOT);
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("opengauss-live", DBDialect.OPENGAUSS, ep.database, schema, "\"", false));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void cockroachdbImportExport() throws Throwable {
        Endpoint ep = endpoint("COCKROACHDB", "127.0.0.1", 26257, "root", "defaultdb");
        Assume.assumeTrue("CockroachDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ("easyshell_crdb_data_ie_live_" + randomSuffix()).toLowerCase(Locale.ROOT);
        ShellCockroachDBClient client = null;
        try {
            client = open(ep, ShellPrototype.COCKROACHDB, ShellCockroachDBClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("cockroachdb-live", DBDialect.COCKROACHDB, ep.database, schema, "\"", false));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void kingbaseImportExport() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ("easyshell_kb_data_ie_live_" + randomSuffix()).toLowerCase(Locale.ROOT);
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("kingbase-live", DBDialect.KINGBASE, ep.database, schema, "\"", false));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void sqlServerImportExport() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_data_ie_live_" + randomSuffix();
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS " + schema,
                    "CREATE SCHEMA " + schema);
            run(client, new Lane("sqlserver-live", DBDialect.SQLSERVER, ep.database, schema, "\"", false));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema);
        }
    }

    @Test
    public void mysqlImportExport() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", "mysql");
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_ie_live_" + randomSuffix();
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("mysql-live", DBDialect.MYSQL, database, null, "`", true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void tidbImportExport() throws Throwable {
        Endpoint ep = endpoint("TIDB", "127.0.0.1", 14000, "root", "mysql");
        Assume.assumeTrue("TiDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_ie_live_" + randomSuffix();
        ShellTidbClient client = null;
        try {
            client = open(ep, ShellPrototype.TIDB, ShellTidbClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("tidb-live", DBDialect.TIDB, database, null, "`", true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void doltImportExport() throws Throwable {
        Endpoint ep = endpoint("DOLT", "127.0.0.1", 13309, "root", "demo");
        Assume.assumeTrue("Dolt endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_ie_live_" + randomSuffix();
        ShellDoltClient client = null;
        try {
            client = open(ep, ShellPrototype.DOLT, ShellDoltClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("dolt-live", DBDialect.DOLT, database, null, "`", true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void irisImportExport() throws Throwable {
        Endpoint ep = endpoint("IRIS", "127.0.0.1", 11972, "_SYSTEM", "USER");
        assertTrue("IRIS endpoint must be reachable: " + ep.host + ":" + ep.port, isReachable(ep.host, ep.port));
        String schema = "IRS_QA_IE_" + randomSuffix();
        ShellIrisClient client = null;
        try {
            client = open(ep, ShellPrototype.IRIS, ShellIrisClient::new);
            recreateSchema(client, ep.database,
                    "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE",
                    "CREATE SCHEMA \"" + schema + "\"");
            run(client, new Lane("iris-live", DBDialect.IRIS, ep.database, schema, "\"", false));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
        }
    }

    @Test
    public void mariadbImportExport() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", "mysql");
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_ie_live_" + randomSuffix();
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("mariadb-live", DBDialect.MARIADB, database, null, "`", true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void greatsqlImportExport() throws Throwable {
        Endpoint ep = endpoint("GREATSQL", "127.0.0.1", 13307, "root", "mysql");
        Assume.assumeTrue("GreatSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_ie_live_" + randomSuffix();
        ShellGreatsqlClient client = null;
        try {
            client = open(ep, ShellPrototype.GREATSQL, ShellGreatsqlClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("greatsql-live", DBDialect.GREATSQL, database, null, "`", true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void oceanbaseImportExport() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", "demo");
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_data_ie_live_" + randomSuffix();
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
            client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "`");
            run(client, new Lane("oceanbase-live", DBDialect.OCEANBASE, database, null, "`", true));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void db2ImportExport() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "QA_DATA_IE_" + randomSuffix();
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            client.executeSqlSimple(ep.database, null, "CREATE SCHEMA " + schema);
            run(client, new Lane("db2-live", DBDialect.DB2, ep.database, schema, "\"", false));
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(ep.database, null, "DROP SCHEMA " + schema + " RESTRICT");
                } catch (Exception ignored) {
                    // 清理不掩盖测试结论
                }
            }
            close(client, ep.database, null);
        }
    }

    @Test
    public void oracleImportExport() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            run(client, new Lane("oracle-live", DBDialect.ORACLE, ep.database, schema, "\"", false));
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void damengImportExport() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            run(client, new Lane("dameng-live", DBDialect.DAMENG, ep.database, schema, "\"", false));
        } finally {
            close(client, ep.database, null);
        }
    }

    private static void run(DBClient client, Lane lane) throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        Path work = Files.createTempDirectory("easyshell-data-ie-live-" + lane.id + "-");
        DbDriver driver = new SimpleLiveDbDriver(lane.id, lane.dialect, client,
                lane.database, lane.schema, lane.quote);
        ShellDataAdapter adapter = ShellDataAdapters.of(client);
        assertNotNull("data adapter is required: " + lane.id, adapter);
        String suffix = randomSuffix();
        try {
            ScenarioAssert.check(driver, matrix, "ui-default-scope", "数据页面可解析并选中默认作用域", () -> {
                String defaultScope = adapter.defaultScope(client);
                String scope = StringUtil.isNotBlank(defaultScope) ? defaultScope : lane.scope();
                ScenarioAssert.isTrue(StringUtil.isNotBlank(scope), "默认作用域不能为空: " + lane.id);
                // 下拉框按候选项忽略大小写匹配选中（如 db2inst1 → DB2INST1），断言与 UI 选中口径一致
                ScenarioAssert.isTrue(adapter.scopes(client).stream().anyMatch(s -> s.equalsIgnoreCase(scope)),
                        "默认作用域不在可选列表中: " + scope + ", 可选=" + adapter.scopes(client));
            });
            DataImportExportSupport.runMatrix(driver, adapter, matrix, work, lane.id,
                    lane.scope(), lane.schema, suffix, lane.escapeBackslash, 1000);
        } finally {
            for (String table : tableNames(adapter, suffix)) {
                dropTableQuietly(client, lane, table);
            }
            System.out.println(matrix.render());
            assertFalse(lane.id + " 导入导出矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
            deleteQuietly(work);
        }
    }

    private static List<String> tableNames(ShellDataAdapter adapter, String suffix) {
        List<String> names = new ArrayList<>();
        names.add(DataImportExportSupport.TABLE + "_" + suffix);
        names.add(DataImportExportSupport.OTHER_TABLE + "_" + suffix);
        for (String format : adapter.capabilities().importFormats()) {
            names.add("qa_ie_t_" + format + "_" + suffix);
        }
        names.add("qa_ie_xls_" + suffix);
        names.add("qa_ie_custom_csv_" + suffix);
        names.add("qa_ie_custom_txt_" + suffix);
        names.add("qa_ie_partial_" + suffix);
        names.add("qa_ie_batch1_" + suffix);
        names.add("qa_ie_batch2_" + suffix);
        names.add("qa_ie_stress_csv_" + suffix);
        names.add("qa_ie_stress_t_csv_" + suffix);
        names.add("qa_ie_stress_xlsx_" + suffix);
        names.add("qa_ie_stress_t_xlsx_" + suffix);
        names.add("qa_ie_stop_" + suffix);
        names.add("qa_ie_continue_" + suffix);
        return names;
    }

    private static void dropTableQuietly(DBClient client, Lane lane, String table) {
        try {
            String suffix = lane.dialect == DBDialect.POSTGRESQL || lane.dialect == DBDialect.OPENGAUSS || lane.dialect == DBDialect.KINGBASE ? " CASCADE" : "";
            client.executeSqlSimple(lane.database, lane.schema,
                    "DROP TABLE " + qname(lane, table) + suffix);
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论
        }
    }

    private static String qname(Lane lane, String name) {
        return lane.schema == null || lane.schema.isBlank()
                ? lane.quote + name + lane.quote
                : lane.quote + lane.schema + lane.quote + "." + lane.quote + name + lane.quote;
    }

    private static void recreateSchema(DBClient client, String database, String dropSql, String createSql) {
        try {
            client.executeSql(database, null, dropSql);
        } catch (Exception ignored) {
        }
        client.executeSql(database, null, createSql);
    }

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                  Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        int timeout = "Oceanbase".equalsIgnoreCase(prototype) ? 120 : 5;
        connect.setConnectTimeOut(timeout);
        T client = factory.apply(connect);
        client.start(timeout * 1000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void close(ShellBaseClient client, String database, String dropSql) {
        if (client == null) {
            return;
        }
        if (dropSql != null) {
            try {
                ((DBClient) client).executeSql(database, null, dropSql);
            } catch (Exception ignored) {
            }
        }
        try {
            client.close();
        } catch (Exception ignored) {
        }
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

    private static void deleteQuietly(Path root) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (java.util.stream.Stream<Path> paths = Files.walk(root)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (Exception ignored) {
        }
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

    private static final class Lane {
        private final String id;
        private final DBDialect dialect;
        private final String database;
        private final String schema;
        private final String quote;
        private final boolean escapeBackslash;

        private Lane(String id, DBDialect dialect, String database, String schema,
                     String quote, boolean escapeBackslash) {
            this.id = id;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.quote = quote;
            this.escapeBackslash = escapeBackslash;
        }

        private String scope() {
            if ("iris-live".equals(id) && database != null && schema != null) {
                return database + "." + schema;
            }
            return schema == null || schema.isBlank() ? database : schema;
        }
    }
}
