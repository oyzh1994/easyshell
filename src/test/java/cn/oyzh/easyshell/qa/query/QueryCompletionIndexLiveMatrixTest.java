package cn.oyzh.easyshell.qa.query;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.query.kingbase.ShellKingbaseQueryUtil;
import cn.oyzh.easyshell.trees.kingbase.ShellKingbaseTreeView;
import cn.oyzh.easyshell.trees.kingbase.schema.ShellKingbaseSchemaTreeItem;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.query.oceanbase.ShellOceanbaseQueryUtil;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryUtil;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryUtil;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryUtil;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryUtil;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryUtil;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryUtil;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryUtil;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeView;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.oceanbase.ShellOceanbaseTreeView;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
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
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.query.opengauss.ShellOpenGaussQueryUtil;
import cn.oyzh.easyshell.trees.opengauss.ShellOpenGaussTreeView;
import cn.oyzh.easyshell.trees.opengauss.schema.ShellOpenGaussSchemaTreeItem;

/**
 * 查询补全索引组合矩阵 · 七方言真库。
 *
 * <p>从真实树节点构造查询页目标，通过 target 的索引入口激活/刷新，
 * 回读各方言 QueryUtil 的补全索引，断言真实库 DDL 后对象出现/消失。
 * 覆盖新增删除表/视图、SQL DDL 全量刷新、重复激活、连接隔离与并发压力。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class QueryCompletionIndexLiveMatrixTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void postgresqlCompletionIndex() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ("easyshell_qci_" + randomSuffix()).toLowerCase(Locale.ROOT);
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            final ShellPostgresqlClient fc = client;
            execute(client, ep.database, "CREATE SCHEMA " + schema);
            run("pg-live", DBDialect.POSTGRESQL, client, ep.database, schema, "\"",
                    () -> new ShellPostgresqlTreeView(),
                    (v, c) -> new ShellPostgresqlSchemaTreeItem(
                            ((ShellPostgresqlClient) c).schema(ep.database, schema),
                            (ShellPostgresqlTreeView) v),
                    () -> ShellPostgresqlQueryUtil.refreshTables(fc),
                    () -> ShellPostgresqlQueryUtil.refreshViews(fc),
                    () -> ShellPostgresqlQueryUtil.refreshIndex(fc),
                    () -> ShellPostgresqlQueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellPostgresqlQueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellPostgresqlQueryUtil.getViews(cid, scope)),
                    true, false, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void openGaussCompletionIndex() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ("easyshell_qci_" + randomSuffix()).toLowerCase(Locale.ROOT);
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            final ShellOpenGaussClient fc = client;
            execute(client, ep.database, "CREATE SCHEMA " + schema);
            run("opengauss-live", DBDialect.OPENGAUSS, client, ep.database, schema, "\"",
                    () -> new ShellOpenGaussTreeView(),
                    (v, c) -> new ShellOpenGaussSchemaTreeItem(
                            ((ShellOpenGaussClient) c).schema(ep.database, schema),
                            (ShellOpenGaussTreeView) v),
                    () -> ShellOpenGaussQueryUtil.refreshTables(fc),
                    () -> ShellOpenGaussQueryUtil.refreshViews(fc),
                    () -> ShellOpenGaussQueryUtil.refreshIndex(fc),
                    () -> ShellOpenGaussQueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellOpenGaussQueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellOpenGaussQueryUtil.getViews(cid, scope)),
                    true, false, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void kingbaseCompletionIndex() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ("easyshell_qci_" + randomSuffix()).toLowerCase(Locale.ROOT);
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            final ShellKingbaseClient fc = client;
            execute(client, ep.database, "CREATE SCHEMA " + schema);
            run("kingbase-live", DBDialect.KINGBASE, client, ep.database, schema, "\"",
                    () -> new ShellKingbaseTreeView(),
                    (v, c) -> new ShellKingbaseSchemaTreeItem(
                            ((ShellKingbaseClient) c).schema(ep.database, schema),
                            (ShellKingbaseTreeView) v),
                    () -> ShellKingbaseQueryUtil.refreshTables(fc),
                    () -> ShellKingbaseQueryUtil.refreshViews(fc),
                    () -> ShellKingbaseQueryUtil.refreshIndex(fc),
                    () -> ShellKingbaseQueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellKingbaseQueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellKingbaseQueryUtil.getViews(cid, scope)),
                    true, false, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void sqlServerCompletionIndex() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_qci_" + randomSuffix();
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            final ShellSqlServerClient fc = client;
            execute(client, ep.database, "CREATE SCHEMA [" + schema + "]");
            run("sqlserver-live", DBDialect.SQLSERVER, client, ep.database, schema, "\"",
                    () -> new ShellSqlServerTreeView(),
                    (v, c) -> new ShellSqlServerSchemaTreeItem(
                            ((ShellSqlServerClient) c).schema(ep.database, schema),
                            (ShellSqlServerTreeView) v),
                    () -> ShellSqlServerQueryUtil.refreshTables(fc),
                    () -> ShellSqlServerQueryUtil.refreshViews(fc),
                    () -> ShellSqlServerQueryUtil.refreshIndex(fc),
                    () -> ShellSqlServerQueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellSqlServerQueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellSqlServerQueryUtil.getViews(cid, scope)),
                    true, true, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS [" + schema + "]");
        }
    }

    @Test
    public void mysqlCompletionIndex() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 13306, "root", "mysql");
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_qci_" + randomSuffix();
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            final ShellMysqlClient fc = client;
            execute(client, null, "CREATE DATABASE `" + database + "`");
            run("mysql-live", DBDialect.MYSQL, client, database, null, "`",
                    () -> new ShellMysqlTreeView(),
                    (v, c) -> new ShellMysqlDatabaseTreeItem(
                            ((ShellMysqlClient) c).database(database),
                            (ShellMysqlTreeView) v),
                    () -> ShellMysqlQueryUtil.refreshTables(fc),
                    () -> ShellMysqlQueryUtil.refreshViews(fc),
                    () -> ShellMysqlQueryUtil.refreshIndex(fc),
                    () -> ShellMysqlQueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellMysqlQueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellMysqlQueryUtil.getViews(cid, scope)),
                    true, false, true);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void mariadbCompletionIndex() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33306, "root", "mysql");
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_qci_" + randomSuffix();
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            final ShellMariadbClient fc = client;
            execute(client, null, "CREATE DATABASE `" + database + "`");
            run("mariadb-live", DBDialect.MARIADB, client, database, null, "`",
                    () -> new ShellMariadbTreeView(),
                    (v, c) -> new ShellMariadbDatabaseTreeItem(
                            ((ShellMariadbClient) c).database(database),
                            (ShellMariadbTreeView) v),
                    () -> ShellMariadbQueryUtil.refreshTables(fc),
                    () -> ShellMariadbQueryUtil.refreshViews(fc),
                    () -> ShellMariadbQueryUtil.refreshIndex(fc),
                    () -> ShellMariadbQueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellMariadbQueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellMariadbQueryUtil.getViews(cid, scope)),
                    true, false, true);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void oceanbaseCompletionIndex() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", "demo");
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_qci_" + randomSuffix();
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            final ShellOceanbaseClient fc = client;
            execute(client, null, "CREATE DATABASE `" + database + "`");
            run("oceanbase-live", DBDialect.OCEANBASE, client, database, null, "`",
                    () -> new ShellOceanbaseTreeView(),
                    (v, c) -> new ShellOceanbaseDatabaseTreeItem(
                            ((ShellOceanbaseClient) c).database(database),
                            (ShellOceanbaseTreeView) v),
                    () -> ShellOceanbaseQueryUtil.refreshTables(fc),
                    () -> ShellOceanbaseQueryUtil.refreshViews(fc),
                    () -> ShellOceanbaseQueryUtil.refreshIndex(fc),
                    () -> ShellOceanbaseQueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellOceanbaseQueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellOceanbaseQueryUtil.getViews(cid, scope)),
                    true, false, true);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS `" + database + "`");
        }
    }

    @Test
    public void db2CompletionIndex() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "QCI" + randomSuffix();
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            final ShellDb2Client fc = client;
            execute(client, ep.database, "CREATE SCHEMA " + schema);
            run("db2-live", DBDialect.DB2, client, ep.database, schema, "\"",
                    () -> new ShellDb2TreeView(),
                    (v, c) -> new ShellDb2SchemaTreeItem(
                            ((ShellDb2Client) c).schema(ep.database, schema),
                            (ShellDb2TreeView) v),
                    () -> ShellDb2QueryUtil.refreshTables(fc),
                    () -> ShellDb2QueryUtil.refreshViews(fc),
                    () -> ShellDb2QueryUtil.refreshIndex(fc),
                    () -> ShellDb2QueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellDb2QueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellDb2QueryUtil.getViews(cid, scope)),
                    true, true, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA " + schema + " RESTRICT");
        }
    }

    @Test
    public void damengCompletionIndex() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "QCI" + randomSuffix();
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            final ShellDamengClient fc = client;
            execute(client, null, "CREATE SCHEMA \"" + schema + "\"");
            run("dameng-live", DBDialect.DAMENG, client, ep.database, schema, "\"",
                    () -> new ShellDamengTreeView(),
                    (v, c) -> new ShellDamengSchemaTreeItem(
                            ((ShellDamengClient) c).schema(ep.database, schema),
                            (ShellDamengTreeView) v),
                    () -> ShellDamengQueryUtil.refreshTables(fc),
                    () -> ShellDamengQueryUtil.refreshViews(fc),
                    () -> ShellDamengQueryUtil.refreshIndex(fc),
                    () -> ShellDamengQueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellDamengQueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellDamengQueryUtil.getViews(cid, scope)),
                    true, true, false);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS \"" + schema + "\" CASCADE");
        }
    }

    @Test
    public void oracleCompletionIndex() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "QCI" + randomSuffix();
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
            final ShellOracleClient fc = client;
            run("oracle-live", DBDialect.ORACLE, client, ep.database, schema, "\"",
                    () -> new ShellOracleTreeView(),
                    (v, c) -> new ShellOracleSchemaTreeItem(
                            ((ShellOracleClient) c).schema(ep.database, schema),
                            (ShellOracleTreeView) v),
                    () -> ShellOracleQueryUtil.refreshTables(fc),
                    () -> ShellOracleQueryUtil.refreshViews(fc),
                    () -> ShellOracleQueryUtil.refreshIndex(fc),
                    () -> ShellOracleQueryUtil.invalidateOtherScopes(fc),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellOracleQueryUtil.getTables(cid, scope)),
                    (cid, scope) -> QueryCompletionIndexSupport.names(
                            ShellOracleQueryUtil.getViews(cid, scope)),
                    true, true, false);
        } finally {
            dropOracleSchema(ep, schema);
            if (client != null) {
                client.close();
            }
        }
    }

    /**
     * 运行一套真库补全索引场景。
     *
     * @param supportsFunction 该方言补全索引是否含函数（当前夹具统一不建函数，仅决定 SKIP/PASS 记录）
     */
    private void run(String id, DBDialect dialect, ShellBaseClient client, String database, String schema,
                     String quote, Supplier<ShellDBTreeView> treeView,
                     BiFunction<ShellDBTreeView, ShellBaseClient, ShellDBTreeItem> scopeItem,
                     Runnable refreshTables,
                     Runnable refreshViews,
                     Runnable refreshIndex,
                     Runnable invalidateOtherScopes,
                     BiFunction<String, String, Set<String>> readTables,
                     BiFunction<String, String, Set<String>> readViews,
                     boolean supportsFunction, boolean supportsSequence, boolean supportsEvent) throws Throwable {
        SimpleLiveDbDriver driver = new SimpleLiveDbDriver(id, dialect, (DBClient) client, database, schema, quote);
        CoverageMatrix matrix = new CoverageMatrix();
        String connectId = client.iid();
        try {
            ShellQueryTarget target = runOnFx(() -> {
                ShellDBTreeView view = treeView.get();
                view.setClient(client);
                ShellDBTreeItem root = scopeItem.apply(view, client);
                view.root().addChild(root);
                return ShellQueryTargets.of(root);
            });
            String scope = target.indexScope();
            String suffix = "oceanbase-live".equals(id) ? randomSuffix().toLowerCase(Locale.ROOT) : randomSuffix();
            String seedTable = "qa_qci_" + suffix;
            String seedView = "qa_qci_v_" + suffix;
            QueryCompletionIndexSupport.Lane lane = this.lane(driver, connectId, scope, target,
                    refreshTables, refreshViews, refreshIndex, invalidateOtherScopes,
                    readTables, readViews);
            QueryCompletionIndexSupport.run(driver, lane, matrix, suffix, seedTable, seedView);
        } finally {
            System.out.println(matrix.render());
            assertFalse(id + " 补全索引矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private QueryCompletionIndexSupport.Lane lane(SimpleLiveDbDriver driver, String connectId, String scope,
                                                  ShellQueryTarget target,
                                                  Runnable refreshTables,
                                                  Runnable refreshViews,
                                                  Runnable refreshIndex,
                                                  Runnable invalidateOtherScopes,
                                                  BiFunction<String, String, Set<String>> readTables,
                                                  BiFunction<String, String, Set<String>> readViews) {
        DBClient client = driver.client();
        return new QueryCompletionIndexSupport.Lane() {
            @Override
            public String id() {
                return driver.id();
            }

            @Override
            public void activate() {
                target.activateIndex();
            }

            @Override
            public void refreshIndex() {
                target.refreshIndex();
            }

            @Override
            public void refreshTables() {
                refreshTables.run();
            }

            @Override
            public void refreshViews() {
                refreshViews.run();
            }

            @Override
            public void invalidateOtherScopes() {
                invalidateOtherScopes.run();
            }

            @Override
            public boolean loaded() {
                return target.isIndexReady();
            }

            @Override
            public Set<String> tables() {
                return readTables.apply(connectId, scope);
            }

            @Override
            public Set<String> views() {
                return readViews.apply(connectId, scope);
            }

            @Override
            public void execute(String sql) {
                driver.execute(sql);
            }

            @Override
            public String qname(String name) {
                return driver.quote(name);
            }

            @Override
            public Set<String> tablesForIsolatedConnect() {
                return readTables.apply("qa-isolated-" + connectId, scope);
            }
        };
    }

    // ---------- 设施 ----------

    private static void execute(DBClient client, String database, String sql) {
        client.executeSqlSimple(database, null, sql);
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
        org.junit.Assert.assertTrue("真库连接失败: " + prototype, client.isConnected());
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
