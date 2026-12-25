package cn.oyzh.easyshell.qa.scope;

import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleSchema;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DbDriverSupport;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSchema;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 数据库/模式生命周期矩阵 · 真库 lane。
 *
 * <p>按方言能力差异狠测：PG/SQLServer 库+模式都测；MySQL/MariaDB 以库为主（MySQL 模式=库别名）；
 * Oracle/DB2/达梦 以模式为主且库 CRUD 明确拒绝；SQLite/H2 见本地矩阵。
 * 每个方言从真实连接出发，调用真实 {@link DBClient} 契约入口并回读目录验证。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ScopeLifecycleLiveMatrixTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        DbDriverSupport.initializeDriverContext();
    }

    @Test
    public void postgresqlLifecycle() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres@2026", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellPostgresqlClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            final ShellPostgresqlClient fc = client;
            DbDriver driver = new SimpleLiveDbDriver("pg", DBDialect.POSTGRESQL, fc, ep.database, "public", "\"");
            ScopeAdapter adapter = new ScopeAdapter() {
                public ScopeCapability capability() { return ScopeCapability.postgresql(); }
                public DBClient client() { return fc; }
                public String dbName() { return ep.database; }
                public DBDatabase newDatabase(String name) { return fc.database(name); }
                public DBDatabase renameDatabase(String o, String n) {
                    DBDatabase d = fc.database(o);
                    d.setOriginalName(o);
                    d.setName(n);
                    return d;
                }
                public DBSchema newSchema(String name) { return fc.schema(ep.database, name); }
                public DBSchema renameSchema(String o, String n) {
                    DBSchema s = fc.schema(ep.database, n);
                    s.setOriginalName(o);
                    return s;
                }
                public List<String> databaseNames() {
                    return fc.selectDatabases().stream().map(d -> d.getName()).collect(Collectors.toList());
                }
                public List<String> schemaNames() {
                    return fc.selectSchemas(ep.database).stream().map(s -> s.getName()).collect(Collectors.toList());
                }
                public boolean supportsSchemaObjects() { return true; }
                public boolean createTableInSchema(String schema) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "CREATE TABLE \"" + schema + "\".\"QA_SCOPE_T\" (ID INTEGER)");
                        return true;
                    } catch (Exception ex) { return false; }
                }
                public void dropTableInSchema(String schema) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "DROP TABLE IF EXISTS \"" + schema + "\".\"QA_SCOPE_T\"");
                    } catch (Exception ignored) { }
                }
                public boolean tableExistsInSchema(String schema) {
                    try {
                        return fc.count(null, null,
                                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA=? AND TABLE_NAME='QA_SCOPE_T'",
                                schema) > 0;
                    } catch (Exception ex) { return false; }
                }
            };
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "qpg");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("PG 库/模式生命周期存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            closeQuietly(client);
        }
    }

    @Test
    public void kingbaseLifecycle() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "Kingbase@2026", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellKingbaseClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            final ShellKingbaseClient fc = client;
            DbDriver driver = new SimpleLiveDbDriver("kingbase", DBDialect.KINGBASE, fc, ep.database, "public", "\"");
            ScopeAdapter adapter = new ScopeAdapter() {
                public ScopeCapability capability() { return ScopeCapability.kingbase(); }
                public DBClient client() { return fc; }
                public String dbName() { return ep.database; }
                public DBDatabase newDatabase(String name) { return fc.database(name); }
                public DBDatabase renameDatabase(String o, String n) {
                    DBDatabase d = fc.database(o);
                    d.setOriginalName(o);
                    d.setName(n);
                    return d;
                }
                public DBSchema newSchema(String name) { return fc.schema(ep.database, name); }
                public DBSchema renameSchema(String o, String n) {
                    DBSchema s = fc.schema(ep.database, n);
                    s.setOriginalName(o);
                    return s;
                }
                public List<String> databaseNames() {
                    return fc.selectDatabases().stream().map(d -> d.getName()).collect(Collectors.toList());
                }
                public List<String> schemaNames() {
                    return fc.selectSchemas(ep.database).stream().map(s -> s.getName()).collect(Collectors.toList());
                }
                public boolean supportsSchemaObjects() { return true; }
                public boolean createTableInSchema(String schema) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "CREATE TABLE \"" + schema + "\".\"QA_SCOPE_T\" (ID INTEGER)");
                        return true;
                    } catch (Exception ex) { return false; }
                }
                public void dropTableInSchema(String schema) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "DROP TABLE IF EXISTS \"" + schema + "\".\"QA_SCOPE_T\"");
                    } catch (Exception ignored) { }
                }
                public boolean tableExistsInSchema(String schema) {
                    try {
                        return fc.count(null, null,
                                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA=? AND TABLE_NAME='QA_SCOPE_T'",
                                schema) > 0;
                    } catch (Exception ex) { return false; }
                }
            };
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "qkb");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("Kingbase 库/模式生命周期存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            closeQuietly(client);
        }
    }

    @Test
    public void mysqlLifecycle() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", "mysql@2026", "mysql");
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellMysqlClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            DbDriver driver = new SimpleLiveDbDriver("mysql", DBDialect.MYSQL, client, "mysql", null, "`");
            ScopeAdapter adapter = mysqlAdapter(client, ScopeCapability.mysql(false), "mysql");
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "mysql");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("MySQL 库/模式生命周期存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            closeQuietly(client);
        }
    }

    @Test
    public void mariadbLifecycle() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", "mariadb@2026", "mysql");
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellMariadbClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            DbDriver driver = new SimpleLiveDbDriver("mariadb", DBDialect.MARIADB, client, "mysql", null, "`");
            ScopeAdapter adapter = mysqlAdapter(client, ScopeCapability.mysql(true), "mariadb");
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "mariadb");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("MariaDB 库/模式生命周期存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            closeQuietly(client);
        }
    }

    @Test
    public void sqlServerLifecycle() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "easyshell@2026", "master");
        Assume.assumeTrue("SQL Server endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellSqlServerClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            final ShellSqlServerClient fc = client;
            String schema = "dbo";
            DbDriver driver = new SimpleLiveDbDriver("sqlserver", DBDialect.SQLSERVER, fc, ep.database, schema, "\"");
            ScopeAdapter adapter = new ScopeAdapter() {
                public ScopeCapability capability() { return ScopeCapability.sqlserver(); }
                public DBClient client() { return fc; }
                public String dbName() { return ep.database; }
                public DBDatabase newDatabase(String name) { return fc.database(name); }
                public DBDatabase renameDatabase(String o, String n) {
                    DBDatabase d = fc.database(o);
                    d.setOriginalName(o);
                    d.setName(n);
                    return d;
                }
                public DBSchema newSchema(String name) { return fc.schema(ep.database, name); }
                public DBSchema renameSchema(String o, String n) {
                    DBSchema s = fc.schema(ep.database, n);
                    s.setOriginalName(o);
                    return s;
                }
                public List<String> databaseNames() {
                    return fc.selectDatabases().stream().map(d -> d.getName()).collect(Collectors.toList());
                }
                public List<String> schemaNames() {
                    return fc.selectSchemas(ep.database).stream().map(s -> s.getName()).collect(Collectors.toList());
                }
                public boolean supportsSchemaObjects() { return true; }
                public boolean createTableInSchema(String s) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "CREATE TABLE [" + s + "].[QA_SCOPE_T] (ID INT)");
                        return true;
                    } catch (Exception ex) { return false; }
                }
                public void dropTableInSchema(String s) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "DROP TABLE IF EXISTS [" + s + "].[QA_SCOPE_T]");
                    } catch (Exception ignored) { }
                }
            };
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "sqlserver");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("SQLServer 库/模式生命周期存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            closeQuietly(client);
        }
    }

    @Test
    public void oracleLifecycle() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "easyshell@2026", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellOracleClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            final ShellOracleClient fc = client;
            DbDriver driver = new SimpleLiveDbDriver("oracle", DBDialect.ORACLE, fc,
                    ep.database, ep.user.toUpperCase(Locale.ROOT), "\"");
            ScopeAdapter adapter = new ScopeAdapter() {
                public ScopeCapability capability() { return ScopeCapability.oracle(); }
                public DBClient client() { return fc; }
                public String dbName() { return null; }
                public DBDatabase newDatabase(String name) { return null; }
                public DBDatabase renameDatabase(String o, String n) { return null; }
                public DBSchema newSchema(String name) {
                    OracleSchema s = fc.schema(null, name);
                    s.setPassword("QaPwd_12345");
                    return s;
                }
                public DBSchema renameSchema(String o, String n) {
                    OracleSchema s = fc.schema(null, n);
                    s.setOriginalName(o);
                    s.setPassword("QaPwd_67890");
                    return s;
                }
                public List<String> databaseNames() { return List.of(); }
                public List<String> schemaNames() {
                    return fc.selectSchemas(ep.user.toUpperCase(Locale.ROOT)).stream()
                            .map(s -> s.getName()).collect(Collectors.toList());
                }
                public boolean supportsSchemaObjects() { return true; }
                public boolean createTableInSchema(String s) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "CREATE TABLE \"" + s + "\".\"QA_SCOPE_T\" (ID NUMBER(10))");
                        return true;
                    } catch (Exception ex) { return false; }
                }
                public void dropTableInSchema(String s) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "DROP TABLE \"" + s + "\".\"QA_SCOPE_T\"");
                    } catch (Exception ignored) { }
                }
                public boolean tableExistsInSchema(String s) {
                    try {
                        return fc.count(null, null,
                                "SELECT COUNT(*) FROM ALL_TABLES WHERE UPPER(OWNER)=UPPER(?) AND TABLE_NAME='QA_SCOPE_T'",
                                s) > 0;
                    } catch (Exception ex) { return false; }
                }
            };
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "oracle");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("Oracle 库/模式生命周期存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            closeQuietly(client);
        }
    }

    @Test
    public void db2Lifecycle() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "easyshell", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellDb2Client client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            final ShellDb2Client fc = client;
            String schema = "DB2INST1";
            DbDriver driver = new SimpleLiveDbDriver("db2", DBDialect.DB2, fc, ep.database, schema, "\"");
            ScopeAdapter adapter = new ScopeAdapter() {
                public ScopeCapability capability() { return ScopeCapability.db2(); }
                public DBClient client() { return fc; }
                public String dbName() { return ep.database; }
                public DBDatabase newDatabase(String name) { return fc.database(name); }
                public DBDatabase renameDatabase(String o, String n) { return null; }
                public DBSchema newSchema(String name) { return new Db2Schema() {{ setName(name); }}; }
                public DBSchema renameSchema(String o, String n) { return null; }
                public List<String> databaseNames() {
                    return fc.selectDatabases().stream().map(d -> d.getName()).collect(Collectors.toList());
                }
                public List<String> schemaNames() {
                    return fc.selectSchemas(ep.database).stream().map(s -> s.getName()).collect(Collectors.toList());
                }
                public boolean supportsSchemaObjects() { return true; }
                public boolean createTableInSchema(String s) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "CREATE TABLE \"" + s + "\".\"QA_SCOPE_T\" (ID INTEGER)");
                        return true;
                    } catch (Exception ex) { return false; }
                }
                public void dropTableInSchema(String s) {
                    try {
                        fc.executeSqlSimple(null, null, "DROP TABLE \"" + s + "\".\"QA_SCOPE_T\"");
                    } catch (Exception ignored) { }
                }
                public boolean tableExistsInSchema(String s) {
                    return fc.existObject(s, "QA_SCOPE_T", "TABLE");
                }
            };
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "db2");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("DB2 库/模式生命周期存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            closeQuietly(client);
        }
    }

    @Test
    public void damengLifecycle() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", "SYSDBA001", "DAMENG");
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        ShellDamengClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            final ShellDamengClient fc = client;
            DbDriver driver = new SimpleLiveDbDriver("dameng", DBDialect.DAMENG, fc,
                    null, ep.user.toUpperCase(Locale.ROOT), "\"");
            ScopeAdapter adapter = new ScopeAdapter() {
                public ScopeCapability capability() { return ScopeCapability.dameng(); }
                public DBClient client() { return fc; }
                public String dbName() { return null; }
                public DBDatabase newDatabase(String name) { return null; }
                public DBDatabase renameDatabase(String o, String n) { return null; }
                public DBSchema newSchema(String name) { return fc.schema(null, name); }
                public DBSchema renameSchema(String o, String n) { return null; }
                public List<String> databaseNames() { return List.of(); }
                public List<String> schemaNames() {
                    return fc.selectSchemas(null).stream()
                            .map(s -> s.getName()).collect(Collectors.toList());
                }
                public boolean supportsSchemaObjects() { return true; }
                public boolean createTableInSchema(String s) {
                    try {
                        fc.executeSqlSimple(null, null,
                                "CREATE TABLE \"" + s + "\".\"QA_SCOPE_T\" (ID INTEGER)");
                        return true;
                    } catch (Exception ex) { return false; }
                }
                public void dropTableInSchema(String s) {
                    try {
                        fc.executeSqlSimple(null, null, "DROP TABLE \"" + s + "\".\"QA_SCOPE_T\"");
                    } catch (Exception ignored) { }
                }
                public boolean tableExistsInSchema(String s) {
                    try {
                        return fc.count(null, null,
                                "SELECT COUNT(*) FROM ALL_TABLES WHERE OWNER=? AND TABLE_NAME='QA_SCOPE_T'",
                                s.toUpperCase(Locale.ROOT)) > 0;
                    } catch (Exception ex) { return false; }
                }
            };
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "dameng");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("达梦 库/模式生命周期存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            closeQuietly(client);
        }
    }

    // ---- adapter for MySQL/MariaDB（以库为主）----
    private static ScopeAdapter mysqlAdapter(DBClient client, ScopeCapability cap, String tag) {
        return new ScopeAdapter() {
            public ScopeCapability capability() { return cap; }
            public DBClient client() { return client; }
            public String dbName() { return null; }
            public DBDatabase newDatabase(String name) { return client.database(name); }
            public DBDatabase renameDatabase(String o, String n) { return null; }
            public DBSchema newSchema(String name) { return client.database(name); }
            public DBSchema renameSchema(String o, String n) { return null; }
            public List<String> databaseNames() {
                return client.selectDatabases().stream().map(d -> d.getName()).collect(Collectors.toList());
            }
            public List<String> schemaNames() { return List.of(); }
        };
    }

    // ---- infra ----
    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                 Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(5);
        T client = factory.apply(connect);
        client.start(5000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void closeQuietly(DBClient client) {
        if (client instanceof ShellBaseClient) {
            try {
                ((ShellBaseClient) client).close();
            } catch (Exception ignored) {
            }
        }
    }

    private static Endpoint endpoint(String prefix, String host, int port, String user, String password, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", password)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".database", env(prefix + "_DATABASE", database)));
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
