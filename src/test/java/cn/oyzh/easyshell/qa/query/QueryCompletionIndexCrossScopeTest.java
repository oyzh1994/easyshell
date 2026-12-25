package cn.oyzh.easyshell.qa.query;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db.data.adapter.PostgresqlDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.db.data.adapter.KingbaseDataAdapter;
import cn.oyzh.easyshell.query.kingbase.ShellKingbaseQueryUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.fx.db.DBClient;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryUtil;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryUtil;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryUtil;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryUtil;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryUtil;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryUtil;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryUtil;

import static org.junit.Assert.assertTrue;

/**
 * 查询补全索引跨作用域失效矩阵 · 七方言真库。
 *
 * <p>用户在查询页用 SQL 在「非当前库/模式」建表后，当前作用域的 refreshIndex 只刷当前作用域；
 * 若其它作用域缓存不清，切回该库/模式时补全会读到旧数据（表「不出现」）。本测试在每个方言的
 * 两个真实库/模式上验证：一个作用域建表并触发当前作用域刷新后，另一个作用域重新激活必须看到新表。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class QueryCompletionIndexCrossScopeTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void postgresql() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue(reachable(ep));
        String a = ("qci_a_" + suffix()).toLowerCase(Locale.ROOT);
        String b = ("qci_b_" + suffix()).toLowerCase(Locale.ROOT);
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            final ShellPostgresqlClient fc = client;
            ddl(client, "CREATE SCHEMA \"" + a + "\"");
            ddl(client, "CREATE SCHEMA \"" + b + "\"");
            String scopeA = PostgresqlDataAdapter.scopeName(ep.database, a);
            String scopeB = PostgresqlDataAdapter.scopeName(ep.database, b);
            run("pg", client, scopeA, scopeB,
                    (c, sc) -> ShellPostgresqlQueryUtil.useScope(fc, sc),
                    () -> ShellPostgresqlQueryUtil.refreshIndex(fc),
                    (cid, sc) -> QueryCompletionIndexSupport.names(
                            ShellPostgresqlQueryUtil.getTables(cid, sc)),
                    (cid, sc) -> ShellPostgresqlQueryUtil.index(cid).scopeOf(sc).isLoaded(),
                    () -> ddl(fc, ep.database, b, "\""));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS \"" + a + "\" CASCADE",
                    "DROP SCHEMA IF EXISTS \"" + b + "\" CASCADE");
        }
    }

    @Test
    public void kingbase() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue(reachable(ep));
        String a = ("qci_a_" + suffix()).toLowerCase(Locale.ROOT);
        String b = ("qci_b_" + suffix()).toLowerCase(Locale.ROOT);
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            final ShellKingbaseClient fc = client;
            ddl(client, "CREATE SCHEMA \"" + a + "\"");
            ddl(client, "CREATE SCHEMA \"" + b + "\"");
            String scopeA = KingbaseDataAdapter.scopeName(ep.database, a);
            String scopeB = KingbaseDataAdapter.scopeName(ep.database, b);
            run("kingbase", client, scopeA, scopeB,
                    (c, sc) -> ShellKingbaseQueryUtil.useScope(fc, sc),
                    () -> ShellKingbaseQueryUtil.refreshIndex(fc),
                    (cid, sc) -> QueryCompletionIndexSupport.names(
                            ShellKingbaseQueryUtil.getTables(cid, sc)),
                    (cid, sc) -> ShellKingbaseQueryUtil.index(cid).scopeOf(sc).isLoaded(),
                    () -> ddl(fc, ep.database, b, "\""));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS \"" + a + "\" CASCADE",
                    "DROP SCHEMA IF EXISTS \"" + b + "\" CASCADE");
        }
    }

    @Test
    public void sqlServer() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue(reachable(ep));
        String a = "qci_a_" + suffix();
        String b = "qci_b_" + suffix();
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            final ShellSqlServerClient fc = client;
            ddl(client, "CREATE SCHEMA [" + a + "]");
            ddl(client, "CREATE SCHEMA [" + b + "]");
            String scopeA = SqlServerDataAdapter.scopeName(ep.database, a);
            String scopeB = SqlServerDataAdapter.scopeName(ep.database, b);
            run("sqlserver", client, scopeA, scopeB,
                    (c, sc) -> ShellSqlServerQueryUtil.useScope(fc, sc),
                    () -> ShellSqlServerQueryUtil.refreshIndex(fc),
                    (cid, sc) -> QueryCompletionIndexSupport.names(
                            ShellSqlServerQueryUtil.getTables(cid, sc)),
                    (cid, sc) -> ShellSqlServerQueryUtil.index(cid).scopeOf(sc).isLoaded(),
                    () -> ddl(fc, ep.database, b, "\""));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS [" + a + "]", "DROP SCHEMA IF EXISTS [" + b + "]");
        }
    }

    @Test
    public void mysql() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", "mysql");
        Assume.assumeTrue(reachable(ep));
        String a = "qci_a_" + suffix();
        String b = "qci_b_" + suffix();
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            final ShellMysqlClient fc = client;
            ddl(client, "CREATE DATABASE `" + a + "`");
            ddl(client, "CREATE DATABASE `" + b + "`");
            run("mysql", client, a, b,
                    (c, sc) -> ShellMysqlQueryUtil.useScope(fc, sc),
                    () -> ShellMysqlQueryUtil.refreshIndex(fc),
                    (cid, sc) -> QueryCompletionIndexSupport.names(
                            ShellMysqlQueryUtil.getTables(cid, sc)),
                    (cid, sc) -> ShellMysqlQueryUtil.index(cid).scopeOf(sc).isLoaded(),
                    () -> ddl(fc, b, null, "`"));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + a + "`", "DROP DATABASE IF EXISTS `" + b + "`");
        }
    }

    @Test
    public void mariadb() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", "mysql");
        Assume.assumeTrue(reachable(ep));
        String a = "qci_a_" + suffix();
        String b = "qci_b_" + suffix();
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            final ShellMariadbClient fc = client;
            ddl(client, "CREATE DATABASE `" + a + "`");
            ddl(client, "CREATE DATABASE `" + b + "`");
            run("mariadb", client, a, b,
                    (c, sc) -> ShellMariadbQueryUtil.useScope(fc, sc),
                    () -> ShellMariadbQueryUtil.refreshIndex(fc),
                    (cid, sc) -> QueryCompletionIndexSupport.names(
                            ShellMariadbQueryUtil.getTables(cid, sc)),
                    (cid, sc) -> ShellMariadbQueryUtil.index(cid).scopeOf(sc).isLoaded(),
                    () -> ddl(fc, b, null, "`"));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + a + "`", "DROP DATABASE IF EXISTS `" + b + "`");
        }
    }

    @Test
    public void db2() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue(reachable(ep));
        String a = "QCI_A" + suffix();
        String b = "QCI_B" + suffix();
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            final ShellDb2Client fc = client;
            ddl(client, "CREATE SCHEMA " + a);
            ddl(client, "CREATE SCHEMA " + b);
            run("db2", client, a, b,
                    (c, sc) -> ShellDb2QueryUtil.useScope(fc, sc),
                    () -> ShellDb2QueryUtil.refreshIndex(fc),
                    (cid, sc) -> QueryCompletionIndexSupport.names(
                            ShellDb2QueryUtil.getTables(cid, sc)),
                    (cid, sc) -> ShellDb2QueryUtil.index(cid).scopeOf(sc).isLoaded(),
                    () -> ddl(fc, ep.database, b, "\""));
        } finally {
            close(client, ep.database, "DROP SCHEMA " + a + " RESTRICT", "DROP SCHEMA " + b + " RESTRICT");
        }
    }

    @Test
    public void dameng() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue(reachable(ep));
        String a = "QCI_A" + suffix();
        String b = "QCI_B" + suffix();
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            final ShellDamengClient fc = client;
            ddl(client, "CREATE SCHEMA \"" + a + "\"");
            ddl(client, "CREATE SCHEMA \"" + b + "\"");
            run("dameng", client, a, b,
                    (c, sc) -> ShellDamengQueryUtil.useScope(fc, sc),
                    () -> ShellDamengQueryUtil.refreshIndex(fc),
                    (cid, sc) -> QueryCompletionIndexSupport.names(
                            ShellDamengQueryUtil.getTables(cid, sc)),
                    (cid, sc) -> ShellDamengQueryUtil.index(cid).scopeOf(sc).isLoaded(),
                    () -> ddl(fc, ep.database, b, "\""));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS \"" + a + "\" CASCADE",
                    "DROP SCHEMA IF EXISTS \"" + b + "\" CASCADE");
        }
    }

    @Test
    public void oracle() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue(reachable(ep));
        String a = "QCI_A" + suffix();
        String b = "QCI_B" + suffix();
        createOracleSchema(ep, a);
        createOracleSchema(ep, b);
        ShellOracleClient client = null;
        try {
            ShellConnect connect = new ShellConnect();
            connect.setType(ShellPrototype.ORACLE);
            connect.setHost(ep.host + ":" + ep.port);
            connect.setDatabase(ep.database);
            connect.setUser(ep.user);
            connect.setPassword(ep.password);
            connect.setConnectTimeOut(10);
            client = new ShellOracleClient(connect);
            client.start(10000);
            final ShellOracleClient fc = client;
            run("oracle", client, a, b,
                    (c, sc) -> ShellOracleQueryUtil.useScope(fc, sc),
                    () -> ShellOracleQueryUtil.refreshIndex(fc),
                    (cid, sc) -> QueryCompletionIndexSupport.names(
                            ShellOracleQueryUtil.getTables(cid, sc)),
                    (cid, sc) -> ShellOracleQueryUtil.index(cid).scopeOf(sc).isLoaded(),
                    () -> ddl(fc, ep.database, b, "\""));
        } finally {
            dropOracleSchema(ep, a);
            dropOracleSchema(ep, b);
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 跨作用域失效通用流程。
     *
     * @param useScope   激活指定作用域
     * @param refresh    刷新当前作用域（模拟查询页 DDL 后的入口）
     * @param readTables 回读指定作用域表索引
     * @param createInB  在作用域 B 用 SQL DDL 建表
     */
    private void run(String id, ShellBaseClient client, String scopeA, String scopeB,
                     BiConsumer<ShellBaseClient, String> useScope,
                     Runnable refresh,
                     BiFunction<String, String, Set<String>> readTables,
                     BiFunction<String, String, Boolean> scopeLoaded,
                     Runnable createInB) {
        String connectId = client.iid();
        String table = "cross_scope_table";

        useScope.accept(client, scopeA);
        assertTrue(id + " scopeA 加载超时", QueryCompletionIndexSupport.waitUntil(
                () -> Boolean.TRUE.equals(scopeLoaded.apply(connectId, scopeA)), 8000));
        useScope.accept(client, scopeB);
        assertTrue(id + " scopeB 加载超时", QueryCompletionIndexSupport.waitUntil(
                () -> Boolean.TRUE.equals(scopeLoaded.apply(connectId, scopeB)), 8000));
        assertTrue(id + " 前置：scopeB 不应含目标表", !readTables.apply(connectId, scopeB).contains(table));

        // 当前作用域切回 A，在 B 用 SQL DDL 建表，只触发 A 的 refreshIndex
        useScope.accept(client, scopeA);
        createInB.run();
        refresh.run();

        // 重新激活 B：若 B 缓存未被失效，loaded 仍为 true 不重新加载，从而看不到新表
        useScope.accept(client, scopeB);
        boolean visible = QueryCompletionIndexSupport.waitUntil(
                () -> readTables.apply(connectId, scopeB).contains(table), 8000);
        assertTrue(id + " 跨库/模式 SQL DDL 后，重新激活该作用域必须能看到新表（补全索引不能陈旧）", visible);
    }

    // ---------- 设施 ----------

    private static void ddl(DBClient client, String sql) {
        client.executeSqlSimple(null, null, sql);
    }

    private static void ddl(DBClient client, String database, String schema, String quote) {
        client.executeSqlSimple(database, schema,
                "CREATE TABLE " + quote + "cross_scope_table" + quote + " (id INTEGER)");
    }

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                 Function<ShellConnect, T> factory) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(10);
        T client = factory.apply(connect);
        client.start(10000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void close(DBClient client, String database, String dropA, String dropB) {
        if (client == null) {
            return;
        }
        for (String drop : new String[]{dropA, dropB}) {
            try {
                client.executeSql(database, null, drop);
            } catch (Exception ignored) {
            }
        }
        if (client instanceof AutoCloseable closeable) {
            try {
                closeable.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static void createOracleSchema(Endpoint ep, String schema) throws Exception {
        try (java.sql.Connection connection = oracleConnection(ep);
             java.sql.Statement statement = connection.createStatement()) {
            statement.execute("CREATE USER \"" + schema + "\" IDENTIFIED BY \"QaQciPass123\""
                    + " DEFAULT TABLESPACE USERS TEMPORARY TABLESPACE TEMP QUOTA UNLIMITED ON USERS");
            statement.execute("GRANT CREATE SESSION, CREATE TABLE, CREATE VIEW TO \"" + schema + "\"");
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
        // 批内先跑隔离驱动用例后全局 DriverManager 只剩类加载器不匹配的隔离副本，先注册应用副本
        QaDefaults.loadDriver("ORACLE");
        java.util.Properties properties = new java.util.Properties();
        properties.setProperty("user", ep.user);
        properties.setProperty("password", ep.password);
        return java.sql.DriverManager.getConnection("jdbc:oracle:thin:@//" + ep.host + ":" + ep.port
                + "/" + ep.database, properties);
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

    private static boolean reachable(Endpoint ep) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(ep.host, ep.port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String suffix() {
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
