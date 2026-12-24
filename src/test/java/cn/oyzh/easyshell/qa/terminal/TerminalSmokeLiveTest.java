package cn.oyzh.easyshell.qa.terminal;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.terminal.db2.Db2TerminalManager;
import cn.oyzh.easyshell.terminal.dameng.DamengTerminalManager;
import cn.oyzh.easyshell.terminal.mariadb.MariadbTerminalManager;
import cn.oyzh.easyshell.terminal.oceanbase.OceanbaseTerminalManager;
import cn.oyzh.easyshell.terminal.mysql.MysqlTerminalManager;
import cn.oyzh.easyshell.terminal.oracle.OracleTerminalManager;
import cn.oyzh.easyshell.terminal.postgresql.PostgresqlTerminalManager;
import cn.oyzh.easyshell.terminal.sqlserver.SqlServerTerminalManager;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.util.TerminalManager;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Supplier;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeView;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oceanbase.ShellOceanbaseTreeView;
import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.terminal.opengauss.OpenGaussTerminalManager;
import cn.oyzh.easyshell.trees.opengauss.ShellOpenGaussTreeView;
import cn.oyzh.easyshell.trees.opengauss.schema.ShellOpenGaussSchemaTreeItem;

/**
 * 数据库终端冒烟 · 七方言真库。
 *
 * <p>每种方言都在真实库上从真实树作用域构造方言终端面板，执行真实命令处理器
 * （show tables / show databases / use）与 eval 真实 SQL，断言输出来自真实库。
 * 与本地冒烟一起覆盖「终端打开即可用」的完整链路。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TerminalSmokeLiveTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void postgresqlTerminal() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ("easyshell_term_" + randomSuffix()).toLowerCase(Locale.ROOT);
        PostgresqlTerminalManager.registerHandlers();
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            execute(client, ep.database, "CREATE SCHEMA " + schema);
            run("pg", DBDialect.POSTGRESQL, ep.database, schema, client,
                    () -> new ShellPostgresqlTreeView(),
                    (v, c) -> new ShellPostgresqlSchemaTreeItem(
                            ((ShellPostgresqlClient) c).schema(ep.database, schema),
                            (ShellPostgresqlTreeView) v));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void openGaussTerminal() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ("easyshell_term_" + randomSuffix()).toLowerCase(Locale.ROOT);
        OpenGaussTerminalManager.registerHandlers();
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            execute(client, ep.database, "CREATE SCHEMA " + schema);
            run("opengauss", DBDialect.OPENGAUSS, ep.database, schema, client,
                    () -> new ShellOpenGaussTreeView(),
                    (v, c) -> new ShellOpenGaussSchemaTreeItem(
                            ((ShellOpenGaussClient) c).schema(ep.database, schema),
                            (ShellOpenGaussTreeView) v));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void sqlServerTerminal() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "EASYSHELL_SQLSERVER");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "term" + randomSuffix();
        SqlServerTerminalManager.registerHandlers();
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            execute(client, ep.database, "CREATE SCHEMA [" + schema + "]");
            run("sqlserver", DBDialect.SQLSERVER, ep.database, schema, client,
                    () -> new ShellSqlServerTreeView(),
                    (v, c) -> new ShellSqlServerSchemaTreeItem(
                            ((ShellSqlServerClient) c).schema(ep.database, schema),
                            (ShellSqlServerTreeView) v));
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS [" + schema + "]");
        }
    }

    @Test
    public void mysqlTerminal() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 13306, "root", "mysql");
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_term_" + randomSuffix();
        MysqlTerminalManager.registerHandlers();
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            execute(client, null, "CREATE DATABASE `" + database + "`");
            run("mysql", DBDialect.MYSQL, database, null, client,
                    () -> new ShellMysqlTreeView(),
                    (v, c) -> new ShellMysqlDatabaseTreeItem(
                            ((ShellMysqlClient) c).database(database),
                            (ShellMysqlTreeView) v));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void mariadbTerminal() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33306, "root", "mysql");
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_term_" + randomSuffix();
        MariadbTerminalManager.registerHandlers();
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            execute(client, null, "CREATE DATABASE `" + database + "`");
            run("mariadb", DBDialect.MARIADB, database, null, client,
                    () -> new ShellMariadbTreeView(),
                    (v, c) -> new ShellMariadbDatabaseTreeItem(
                            ((ShellMariadbClient) c).database(database),
                            (ShellMariadbTreeView) v));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void oceanbaseTerminal() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", "demo");
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_ob_term_" + randomSuffix();
        OceanbaseTerminalManager.registerHandlers();
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new, 120);
            execute(client, null, "CREATE DATABASE `" + database + "`");
            run("oceanbase", DBDialect.OCEANBASE, database, null, client,
                    () -> new ShellOceanbaseTreeView(),
                    (v, c) -> new ShellOceanbaseDatabaseTreeItem(
                            ((ShellOceanbaseClient) c).database(database),
                            (ShellOceanbaseTreeView) v));
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void db2Terminal() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "TERM" + randomSuffix();
        Db2TerminalManager.registerHandlers();
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            execute(client, ep.database, "CREATE SCHEMA " + schema);
            run("db2", DBDialect.DB2, ep.database, schema, client,
                    () -> new ShellDb2TreeView(),
                    (v, c) -> new ShellDb2SchemaTreeItem(
                            ((ShellDb2Client) c).schema(ep.database, schema),
                            (ShellDb2TreeView) v));
        } finally {
            close(client, ep.database, "DROP SCHEMA " + schema + " RESTRICT");
        }
    }

    @Test
    public void damengTerminal() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "TERM" + randomSuffix();
        DamengTerminalManager.registerHandlers();
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            execute(client, null, "CREATE SCHEMA \"" + schema + "\"");
            run("dameng", DBDialect.DAMENG, null, schema, client,
                    () -> new ShellDamengTreeView(),
                    (v, c) -> new ShellDamengSchemaTreeItem(
                            ((ShellDamengClient) c).schema(null, schema),
                            (ShellDamengTreeView) v));
        } finally {
            close(client, null, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
        }
    }

    @Test
    public void oracleTerminal() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "TERM" + randomSuffix();
        OracleTerminalManager.registerHandlers();
        createOracleSchema(ep, schema);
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
            assertTrue("Oracle 真库连接失败", client.isConnected());
            run("oracle", DBDialect.ORACLE, ep.database, schema, client,
                    () -> new ShellOracleTreeView(),
                    (v, c) -> new ShellOracleSchemaTreeItem(
                            ((ShellOracleClient) c).schema(ep.database, schema),
                            (ShellOracleTreeView) v));
        } finally {
            dropOracleSchema(ep, schema);
            if (client != null) {
                client.close();
            }
        }
    }

    private void run(String id, DBDialect dialect, String database, String schema,
                     ShellBaseClient client, Supplier<ShellDBTreeView> treeView,
                     BiFunction<ShellDBTreeView, ShellBaseClient, ShellDBTreeItem> scopeItem) throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        DBClient dbClient = (DBClient) client;
        String quote = ("mysql".equals(id) || "mariadb".equals(id) || "oceanbase".equals(id)) ? "`" : "\"";
        String tableName = "QA_TERM_" + randomSuffix();
        String qt = (schema != null ? quote + schema + quote + "." : "") + quote + tableName + quote;
        String qv = quote + "V" + quote;
        try {
            dbClient.executeSqlSimple(database, schema, "CREATE TABLE " + qt + " (" + qv + " INT)");
            dbClient.executeSqlSimple(database, schema, "INSERT INTO " + qt + " (" + qv + ") VALUES (42)");

            DBTerminalPane pane = runOnFx(() -> {
                ShellDBTreeView view = treeView.get();
                view.setClient(client);
                ShellDBTreeItem root = scopeItem.apply(view, client);
                view.root().addChild(root);
                ShellTerminalTarget target = ShellTerminalTargets.of(root);
                assertTrue("终端目标不应为 null", target != null);
                DBTerminalPane p = target.newTerminalPane();
                assertTrue("方言终端面板不应为 null", p != null);
                return p;
            });

            ScenarioAssert.check(id, matrix, "term-open-and-prompt",
                    "真实终端面板从树作用域构造且提示符含作用域", () -> {
                        String prompt = runOnFx(pane::prompt);
                        assertTrue("提示符不应为空: " + prompt, prompt != null && !prompt.isBlank());
                        assertTrue("提示符应含作用域 " + schema + ": " + prompt,
                                schema != null ? prompt.contains(schema) : prompt.contains(database));
                    });

            ScenarioAssert.check(id, matrix, "term-eval-select",
                    "终端执行 SELECT 返回结果文本含真实数据", () -> {
                        String out = runOnFx(() -> {
                            TerminalExecuteResult result = pane.eval("SELECT " + quote + "V" + quote + " FROM " + qt);
                            if (result.getException() != null) {
                                throw new AssertionError("eval 异常", result.getException());
                            }
                            return String.valueOf(result.getResult());
                        });
                        assertTrue("终端 SELECT 输出应含 42: " + out, out.contains("42"));
                    });

            ScenarioAssert.check(id, matrix, "term-show-tables",
                    "show tables 命令处理器返回真实表名", () -> {
                        String out = runOnFx(() -> exec(pane, "show tables;"));
                        // OceanBase MySQL 模式默认小写存储表名，show tables 返回小写形式
                        boolean shown = out != null && ("oceanbase".equals(id)
                                ? out.toLowerCase(Locale.ROOT).contains(tableName.toLowerCase(Locale.ROOT))
                                : out.contains(tableName));
                        assertTrue("show tables 应含新建表 " + tableName + ": " + out, shown);
                    });

            // Oracle/达梦的单实例连接没有可列举的「数据库」维度，终端 show databases 为空；
            // 这类方言用 show schemas 验证元数据命令链路，避免在库维度上误判为缺陷。
            String metadataCmd = ("oracle".equals(id) || "dameng".equals(id))
                    ? "show schemas;" : "show databases;";
            ScenarioAssert.check(id, matrix, "term-show-databases",
                    "元数据命令处理器返回非空库/模式列表", () -> {
                        String out = runOnFx(() -> exec(pane, metadataCmd));
                        assertTrue(metadataCmd + " 输出不应为空", out != null && !out.isBlank());
                    });

            ScenarioAssert.check(id, matrix, "term-use-scope",
                    "use 命令切换到有效作用域后报告成功", () -> {
                        String out = runOnFx(() -> exec(pane, "use " + (schema != null ? schema : database) + ";"));
                        assertTrue("use 应报告切换: " + out,
                                out.contains("changed") || out.contains("CHANGED"));
                    });
        } finally {
            try {
                dbClient.executeSqlSimple(database, schema, "DROP TABLE " + qt);
            } catch (Exception ignored) {
            }
            System.out.println(matrix.render());
            assertFalse(id + " 终端冒烟存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static String exec(DBTerminalPane pane, String input) throws Exception {
        TerminalCommandHandler handler = TerminalManager.findHandler(pane.terminalName(), input);
        if (handler == null) {
            throw new AssertionError("未找到终端命令处理器: " + input);
        }
        TerminalCommand command = handler.parseCommand(input);
        TerminalExecuteResult result = handler.execute(command, pane);
        if (result.getException() != null) {
            throw new AssertionError("终端命令执行异常: " + input, result.getException());
        }
        return String.valueOf(result.getResult());
    }

    private static void execute(DBClient client, String database, String sql) {
        client.executeSqlSimple(database, null, sql);
    }

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                 java.util.function.Function<ShellConnect, T> factory) throws Throwable {
        return open(ep, prototype, factory, 10);
    }

    private static <T extends ShellBaseClient & DBClient> T open(Endpoint ep, String prototype,
                                                                 java.util.function.Function<ShellConnect, T> factory,
                                                                 int timeoutSeconds) throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(prototype);
        connect.setHost(ep.host + ":" + ep.port);
        connect.setUser(ep.user);
        connect.setPassword(ep.password);
        connect.setDatabase(ep.database);
        connect.setConnectTimeOut(timeoutSeconds);
        T client = factory.apply(connect);
        client.start(timeoutSeconds * 1000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
    }

    private static void close(DBClient client, String database, String dropSql) {
        if (client == null) {
            return;
        }
        if (dropSql != null) {
            try {
                client.executeSql(database, null, dropSql);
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
            statement.execute("CREATE USER \"" + schema + "\" IDENTIFIED BY \"QaQePass123\""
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
