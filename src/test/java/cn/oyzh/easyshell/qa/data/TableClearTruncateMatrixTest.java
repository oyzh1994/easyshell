package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.query.DBQueryResults;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 表清除 / 截断契约矩阵。
 *
 * <p>清除走 {@code DBClient.clearTable}，截断走 {@code DBClient.truncateTable}，
 * 两者都是 UI 表格树节点菜单最终调用的真实入口。覆盖：行清空、空表幂等、
 * 结构保留、不存在表报错、自增/IDENTITY 重置语义（方言能力差异显式建模）。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TableClearTruncateMatrixTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
    }

    @Test
    public void localClearTruncateMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver(), new HsqldbDriver(), new DerbyDriver())) {
            d.open();
            try {
                run(new Lane(d.id(), d.dialect(), d.dbName(), d.schema(),
                        (DBClient) d.client(), identityReset(d.id())), matrix, d);
            } finally {
                d.close();
            }
        }
        finish(matrix);
    }

    @Test
    public void postgresqlClearTruncate() throws Throwable {
        live("PG", "127.0.0.1", 15432, "postgres", "postgres", "public",
                ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new, true, "pg");
    }

    @Test
    public void kingbaseClearTruncate() throws Throwable {
        live("KINGBASE", "127.0.0.1", 15433, "system", "kingbase", "public",
                ShellPrototype.KINGBASE, ShellKingbaseClient::new, true, "kingbase");
    }

    @Test
    public void cockroachdbClearTruncate() throws Throwable {
        live("COCKROACHDB", "127.0.0.1", 26257, "root", "defaultdb", "public",
                ShellPrototype.COCKROACHDB, ShellCockroachDBClient::new, true, "cockroachdb");
    }

    @Test
    public void sqlServerClearTruncate() throws Throwable {
        live("SQLSERVER", "127.0.0.1", 14333, "sa", "master", "dbo",
                ShellPrototype.SQLSERVER, ShellSqlServerClient::new, true, "sqlserver");
    }

    @Test
    public void mysqlClearTruncate() throws Throwable {
        live("MYSQL", "127.0.0.1", 33306, "root", "mysql", null,
                ShellPrototype.MYSQL, ShellMysqlClient::new, true, "mysql");
    }

    @Test
    public void mariadbClearTruncate() throws Throwable {
        live("MARIADB", "127.0.0.1", 33307, "root", "mysql", null,
                ShellPrototype.MARIADB, ShellMariadbClient::new, true, "mariadb");
    }

    @Test
    public void tidbClearTruncate() throws Throwable {
        live("TIDB", "127.0.0.1", 14000, "root", "mysql", null,
                ShellPrototype.TIDB, ShellTidbClient::new, true, "tidb");
    }

    @Test
    public void doltClearTruncate() throws Throwable {
        live("DOLT", "127.0.0.1", 13309, "root", "demo", null,
                ShellPrototype.DOLT, ShellDoltClient::new, true, "dolt");
    }

    @Test
    public void irisClearTruncate() throws Throwable {
        live("IRIS", "127.0.0.1", 11972, "_SYSTEM", "USER", "IRS_QA_CT",
                ShellPrototype.IRIS, ShellIrisClient::new, true, "iris");
    }

    @Test
    public void greatsqlClearTruncate() throws Throwable {
        live("GREATSQL", "127.0.0.1", 13307, "root", "mysql", null,
                ShellPrototype.GREATSQL, ShellGreatsqlClient::new, true, "greatsql");
    }

    @Test
    public void oracleClearTruncate() throws Throwable {
        live("ORACLE", "127.0.0.1", 31521, "system", "FREEPDB1", "SYSTEM",
                ShellPrototype.ORACLE, ShellOracleClient::new, false, "oracle");
    }

    @Test
    public void db2ClearTruncate() throws Throwable {
        live("DB2", "127.0.0.1", 15000, "db2inst1", "testdb", "DB2INST1",
                ShellPrototype.DB2, ShellDb2Client::new, false, "db2");
    }

    @Test
    public void damengClearTruncate() throws Throwable {
        live("DAMENG", "127.0.0.1", 15237, "SYSDBA", "DAMENG",
                System.getProperty("dameng.schema", env("DAMENG_SCHEMA", "SYSDBA")),
                ShellPrototype.DAMENG, ShellDamengClient::new, true, "dameng");
    }

    private void live(String prefix, String host, int port, String user, String database, String schema,
                      String prototype, Function<ShellConnect, ? extends ShellBaseClient> factory,
                      boolean identityReset, String id) throws Throwable {
        String epUser = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user));
        String epDatabase = System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database", env(prefix + "_DATABASE", database));
        Endpoint ep = new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port", env(prefix + "_PORT", String.valueOf(port)))),
                epUser,
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
                epDatabase);
        Assume.assumeTrue("endpoint unreachable", reachable(ep.host, ep.port));
        String epSchema = schema == null ? null
                : ("oracle".equals(id) || "dameng".equals(id) ? epUser.toUpperCase(Locale.ROOT) : schema);
        ShellBaseClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            ShellConnect connect = new ShellConnect();
            connect.setType(prototype);
            connect.setHost(ep.host + ":" + ep.port);
            connect.setUser(ep.user);
            connect.setPassword(ep.password);
            connect.setDatabase(ep.database);
            connect.setConnectTimeOut(5);
            client = factory.apply(connect);
            client.start(5000);
            assertTrue("真库连接失败: " + prototype, client.isConnected());
            if ("iris".equals(id)) {
                ((DBClient) client).executeSql(ep.database, null, "DROP SCHEMA IF EXISTS \"" + epSchema + "\" CASCADE");
                ((DBClient) client).executeSql(ep.database, null, "CREATE SCHEMA \"" + epSchema + "\"");
            }
            DbDriver driver = new SimpleLiveDbDriver(id, dialectOf(id), (DBClient) client,
                    "oracle".equals(id) || "dameng".equals(id) ? null : ep.database,
                    epSchema, quoteOf(id));
            run(new Lane(id, dialectOf(id), driver.dbName(), driver.schema(), (DBClient) client,
                    identityReset), matrix, driver);
        } finally {
            if (client != null) {
                if ("iris".equals(id)) {
                    try {
                        ((DBClient) client).executeSql(ep.database, null, "DROP SCHEMA IF EXISTS \"" + epSchema + "\" CASCADE");
                    } catch (Exception ignored) {
                    }
                }
                try {
                    client.close();
                } catch (Exception ignored) {
                }
            }
        }
        finish(matrix);
    }

    private void run(Lane lane, CoverageMatrix matrix, DbDriver d) {
        String sfx = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        String table = "QA_TR_" + sfx;
        String identTable = "QA_TRI_" + sfx;
        String missing = "QA_TR_MISSING_" + sfx;
        String qt = DataExtremeSupport.qname(d, lane.schema, table);
        String qi = DataExtremeSupport.qname(d, lane.schema, identTable);
        String qm = DataExtremeSupport.qname(d, lane.schema, missing);
        try {
            d.execute("CREATE TABLE " + qt + " (" + q(lane, "ID") + " INT NOT NULL PRIMARY KEY, "
                    + q(lane, "NAME") + " VARCHAR(40))");
            d.execute("CREATE TABLE " + qi + " (" + identityColumn(lane) + ")");
        } catch (Exception ex) {
            throw new RuntimeException(lane.id + " 建表失败", ex);
        }

        ScenarioAssert.check(d, matrix, "clear-rows", "清除删除全部数据行", () -> {
            try {
                insertMulti(d, qt, lane.id, "1,'a'", "2,'b'", "3,'c'");
                assertRows(d, lane, qt, 3L);
                ((DBClient) lane.client).clearTable(((DBClient) lane.client).table(
                        lane.dbName, lane.schema, table));
                assertRows(d, lane, qt, 0L);
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "clear-idempotent", "清除空表幂等且保留结构", () -> {
            try {
                ((DBClient) lane.client).clearTable(((DBClient) lane.client).table(
                        lane.dbName, lane.schema, table));
                assertRows(d, lane, qt, 0L);
                d.execute("INSERT INTO " + qt + " VALUES (4,'d')");
                assertRows(d, lane, qt, 1L);
                ((DBClient) lane.client).clearTable(((DBClient) lane.client).table(
                        lane.dbName, lane.schema, table));
                assertRows(d, lane, qt, 0L);
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "clear-missing", "清除不存在表必须报错", () -> {
            boolean rejected = false;
            try {
                ((DBClient) lane.client).clearTable(((DBClient) lane.client).table(
                        lane.dbName, lane.schema, missing));
            } catch (Throwable expected) {
                rejected = true;
            }
            assertTrue("清除不存在表不应静默成功", rejected);
        });

        ScenarioAssert.check(d, matrix, "truncate-rows", "截断删除全部数据行", () -> {
            try {
                insertMulti(d, qt, lane.id, "5,'e'", "6,'f'");
                assertRows(d, lane, qt, 2L);
                ((DBClient) lane.client).truncateTable(((DBClient) lane.client).table(
                        lane.dbName, lane.schema, table));
                assertRows(d, lane, qt, 0L);
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "truncate-identity", "截断后 IDENTITY 重置语义", () -> {
            try {
                insertMulti(d, qi + " (" + q(lane, "NAME") + ")", lane.id, "'a'", "'b'");
                Object before = scalar(d, "SELECT MAX(" + q(lane, "ID") + ") AS " + q(lane, "V") + " FROM " + qi);
                assertTrue("自增列应产生有效值", before instanceof Number && ((Number) before).longValue() >= 1);
                ((DBClient) lane.client).truncateTable(((DBClient) lane.client).table(
                        lane.dbName, lane.schema, identTable));
                d.execute("INSERT INTO " + qi + " (" + q(lane, "NAME") + ") VALUES ('c')");
                Object after = scalar(d, "SELECT " + q(lane, "ID") + " AS " + q(lane, "V") + " FROM " + qi);
                long firstId = ((Number) after).longValue();
                if (lane.identityReset) {
                    assertTrue("截断应重置自增: " + lane.id + " id=" + firstId, firstId == 1L);
                } else {
                    assertTrue("该方言截断不重置自增，期望继续递增: id=" + firstId, firstId > 1L);
                }
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "truncate-idempotent", "截断空表幂等且保留结构", () -> {
            try {
                ((DBClient) lane.client).truncateTable(((DBClient) lane.client).table(
                        lane.dbName, lane.schema, table));
                assertRows(d, lane, qt, 0L);
                d.execute("INSERT INTO " + qt + " VALUES (7,'g')");
                assertRows(d, lane, qt, 1L);
            } catch (Throwable ex) {
                throw rethrow(ex);
            }
        });

        ScenarioAssert.check(d, matrix, "truncate-missing", "截断不存在表必须报错", () -> {
            boolean rejected = false;
            try {
                ((DBClient) lane.client).truncateTable(((DBClient) lane.client).table(
                        lane.dbName, lane.schema, missing));
            } catch (Throwable expected) {
                rejected = true;
            }
            assertTrue("截断不存在表不应静默成功", rejected);
        });

        try {
            d.execute("DROP TABLE IF EXISTS " + qt);
            d.execute("DROP TABLE IF EXISTS " + qi);
        } catch (Exception ignored) {
        }
    }

    private static String identityColumn(Lane lane) {
        String id = q(lane, "ID");
        String name = q(lane, "NAME") + " VARCHAR(40)";
        return switch (lane.id) {
            case "pg", "h2", "cockroachdb" -> id + " INT NOT NULL GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, " + name;
            case "hsqldb" -> id + " INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, " + name;
            case "mysql", "mariadb", "tidb", "greatsql", "dolt" -> id + " INT NOT NULL AUTO_INCREMENT PRIMARY KEY, " + name;
            case "sqlserver" -> id + " INT NOT NULL IDENTITY(1,1) PRIMARY KEY, " + name;
            case "oracle" -> id + " NUMBER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, " + name;
            case "db2" -> id + " INT NOT NULL GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, " + name;
            case "iris" -> id + " INT AUTO_INCREMENT PRIMARY KEY, " + name;
            case "dameng", "kingbase" -> id + " INT IDENTITY(1,1) NOT NULL, " + name + ", PRIMARY KEY (" + id + ")";
            case "sqlite" -> id + " INTEGER PRIMARY KEY AUTOINCREMENT, " + name;
            case "derby" -> id + " INT NOT NULL GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, " + name;
            default -> throw new IllegalStateException("unknown lane " + lane.id);
        };
    }

    private static void insertMulti(DbDriver d, String tableAndCols, String id, String... tuples) {
        if ("iris".equals(id)) {
            for (String tuple : tuples) {
                d.execute("INSERT INTO " + tableAndCols + " VALUES (" + tuple + ")");
            }
            return;
        }
        List<String> wrapped = new ArrayList<>();
        for (String tuple : tuples) {
            wrapped.add("(" + tuple + ")");
        }
        d.execute("INSERT INTO " + tableAndCols + " VALUES " + String.join(",", wrapped));
    }

    private static void assertRows(DbDriver d, Lane lane, String qtable, long expected) {
        Object value = scalar(d, "SELECT COUNT(*) AS " + q(lane, "V") + " FROM " + qtable);
        assertTrue("行数应为 " + expected + "，实际=" + value,
                value instanceof Number && ((Number) value).longValue() == expected);
    }

    private static String q(Lane lane, String name) {
        if (lane.dialect == DBDialect.MYSQL || lane.dialect == DBDialect.MARIADB || lane.dialect == DBDialect.TIDB || lane.dialect == DBDialect.GREATSQL || lane.dialect == DBDialect.DOLT) {
            return "`" + name + "`";
        }
        return "\"" + name + "\"";
    }

    private static boolean identityReset(String id) {
        return id.equals("pg") || id.equals("mysql") || id.equals("mariadb") || id.equals("tidb") || id.equals("greatsql") || id.equals("dolt")
                || id.equals("sqlserver") || id.equals("sqlite") || id.equals("dameng");
    }

    private static DBDialect dialectOf(String id) {
        return switch (id) {
            case "pg" -> DBDialect.POSTGRESQL;
            case "sqlserver" -> DBDialect.SQLSERVER;
            case "mysql" -> DBDialect.MYSQL;
            case "mariadb" -> DBDialect.MARIADB;
            case "tidb" -> DBDialect.TIDB;
            case "dolt" -> DBDialect.DOLT;
            case "iris" -> DBDialect.IRIS;
            case "greatsql" -> DBDialect.GREATSQL;
            case "oracle" -> DBDialect.ORACLE;
            case "db2" -> DBDialect.DB2;
            case "dameng" -> DBDialect.DAMENG;
            case "kingbase" -> DBDialect.KINGBASE;
            case "cockroachdb" -> DBDialect.COCKROACHDB;
            case "derby" -> DBDialect.DERBY;
            default -> throw new IllegalStateException("unknown dialect " + id);
        };
    }

    private static String quoteOf(String id) {
        return id.equals("mysql") || id.equals("mariadb") || id.equals("tidb") || id.equals("greatsql") || id.equals("dolt") ? "`" : "\"";
    }

    private static boolean reachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String env(String key, String def) {
        String v = System.getenv(key);
        return v == null || v.isEmpty() ? def : v;
    }

    private static void finish(CoverageMatrix matrix) {
        System.out.println(matrix.render());
        assertFalse("表清除/截断矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
    }

    private static final class Lane {
        final String id;
        final DBDialect dialect;
        final String dbName;
        final String schema;
        final DBClient client;
        final boolean identityReset;

        Lane(String id, DBDialect dialect, String dbName, String schema, DBClient client, boolean identityReset) {
            this.id = id;
            this.dialect = dialect;
            this.dbName = dbName;
            this.schema = schema;
            this.client = client;
            this.identityReset = identityReset;
        }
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
