package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.store.ShellQueryStore;
import cn.oyzh.easyshell.store.ShellStoreUtil;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.tdsql.ShellTdsqlTreeView;
import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.scene.control.MenuItem;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.getField;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.invoke;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 组件生命周期矩阵 · 查询对象真库 lane（PostgreSQL / MySQL）。
 *
 * <p>查询对象本身保存在本地 store，但从真实方言树视图出发，保存后的 SQL 用真库执行，
 * 验证「保存的查询内容」在真实数据库上确实可运行且产生副作用，而不是只回读文本。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class QueryLiveMatrixTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellStoreUtil.init();
    }

    @Test
    public void postgresqlQueryScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = "easyshell_component_query_live";
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE",
                    "CREATE SCHEMA " + schema);
            DbDriver driver = new SimpleLiveDbDriver("pg-live", DBDialect.POSTGRESQL,
                    client, ep.database, schema, "\"");
            Lane lane = new Lane("pg-live", ep.database, schema, "\"",
                    () -> new ShellPostgresqlTreeView(),
                    (v, c) -> {
                        ShellPostgresqlTreeView pgView = (ShellPostgresqlTreeView) v;
                        pgView.setClient((ShellPostgresqlClient) c);
                        return new ShellPostgresqlSchemaTreeItem(
                                ((ShellPostgresqlClient) c).schema(ep.database, schema), pgView);
                    });
            run(lane, driver, client);
        } finally {
            close(client, ep.database, "DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    public void mysqlQueryScenarios() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 13306, "root", "mysql");
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_query_live";
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            client.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            DbDriver driver = new SimpleLiveDbDriver("mysql-live", DBDialect.MYSQL,
                    client, database, null, "`");
            Lane lane = new Lane("mysql-live", database, null, "`",
                    () -> new ShellMysqlTreeView(),
                    (v, c) -> {
                        ShellMysqlTreeView myView = (ShellMysqlTreeView) v;
                        myView.setClient((ShellMysqlClient) c);
                        return new ShellMysqlDatabaseTreeItem(((ShellMysqlClient) c).database(database), myView);
                    });
            run(lane, driver, client);
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
            close(client, ep.database, null);
        }
    }

    @Test
    public void tdsqlQueryScenarios() throws Throwable {
        Endpoint ep = endpoint("TDSQL", "127.0.0.1", 13307, "root", "mysql");
        Assume.assumeTrue("TDSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_query_live";
        ShellTdsqlClient client = null;
        try {
            client = open(ep, ShellPrototype.TDSQL, ShellTdsqlClient::new);
            client.executeSqlSimple(null, null, "CREATE DATABASE IF NOT EXISTS `" + database + "`");
            DbDriver driver = new SimpleLiveDbDriver("tdsql-live", DBDialect.TDSQL,
                    client, database, null, "`");
            Lane lane = new Lane("tdsql-live", database, null, "`",
                    () -> new ShellTdsqlTreeView(),
                    (v, c) -> {
                        ShellTdsqlTreeView tdsqlView = (ShellTdsqlTreeView) v;
                        tdsqlView.setClient((ShellTdsqlClient) c);
                        return new ShellTdsqlDatabaseTreeItem(((ShellTdsqlClient) c).database(database), tdsqlView);
                    });
            run(lane, driver, client);
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
            close(client, ep.database, null);
        }
    }

    private void run(Lane lane, DbDriver driver, DBClient client) throws Throwable {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase(Locale.ROOT);
        String iid = "qa-comp-query-live-" + lane.id + "-" + suffix;
        String table = "QA_QUERY_LIVE_T_" + suffix;
        String name = "QA_QUERY_LIVE_" + suffix;
        String renamed = name + "_RENAMED";
        String createSql = "INSERT INTO " + lane.q + table + lane.q + " (" + lane.q + "NAME" + lane.q
                + ") VALUES ('created')";
        String editSql = "INSERT INTO " + lane.q + table + lane.q + " (" + lane.q + "NAME" + lane.q
                + ") VALUES ('edited')";
        final QueryUiContext[] uiRef = new QueryUiContext[1];
        try {
            driver.execute("CREATE TABLE " + lane.q + table + lane.q + " (" + lane.q + "NAME" + lane.q + " VARCHAR(20))");
            // 真库 client 的 ShellConnect.id 默认为空；save() 会把它写入 query.iid，
            // 因此先设置一个本轮唯一 id，保证 store 可按 iid 回读。
            ShellConnect connect = (ShellConnect) getField(client, "shellConnect");
            connect.setId(iid);

            CoverageMatrix matrix = new CoverageMatrix();
            uiRef[0] = newQueryUi(driver, client, lane);

            ScenarioAssert.check(driver, matrix, "query-create-from-main-tab", "查询页编辑器新建并真库执行", () -> {
                try {
                    ShellQuery query = newQuery(iid, name, "SELECT 1");
                    saveFromMainTab(uiRef[0], query, createSql);
                    ShellQuery stored = findQuery(iid, name);
                    assertNotNull("新建查询未回读", stored);
                    assertEquals("查询页编辑器内容未保存", createSql, stored.getContent());
                    driver.execute(stored.getContent());
                    assertEquals("保存的 SQL 未真库执行", 1L, rowCount(driver, lane.q + table + lane.q));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-ui-menu-wiring", "查询树节点暴露打开/重命名/删除/克隆菜单", () -> {
                try {
                    ShellDBQueryTreeItem item = addQueryItem(uiRef[0], findQuery(iid, name));
                    List<MenuItem> items = runOnFx(item::getMenuItems);
                    assertEquals("查询节点菜单数量不正确", 6, items.size());
                    assertFalse("查询菜单没有可触发动作",
                            items.stream().limit(4).noneMatch(menuItem -> menuItem.getOnAction() != null));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-clone", "查询树节点克隆并保留内容", () -> {
                try {
                    ShellQuery source = findQuery(iid, name);
                    assertNotNull("克隆前源查询不存在", source);
                    ShellDBQueryTreeItem item = addQueryItem(uiRef[0], source);
                    runOnFx(() -> {
                        invoke(item, "cloneQuery");
                        return null;
                    });
                    ShellQuery clone = ShellQueryStore.INSTANCE.list(iid).stream()
                            .filter(q -> q.getName() != null && q.getName().startsWith(name + "_clone_"))
                            .findFirst().orElse(null);
                    assertNotNull("克隆查询未回读", clone);
                    assertEquals("克隆查询未保留 SQL 内容", source.getContent(), clone.getContent());
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-rename", "查询重命名后按新名称回读", () -> {
                try {
                    ShellQuery query = findQuery(iid, name);
                    assertNotNull("重命名前查询不存在", query);
                    ShellDBQueryTreeItem item = addQueryItem(uiRef[0], query);
                    runOnFx(() -> {
                        String oldName = item.value().getName();
                        item.value().setName(renamed);
                        ShellQueryStore.INSTANCE.update(item.value());
                        invoke(item, "onRenamed", oldName);
                        item.refresh();
                        return null;
                    });
                    assertNotNull("重命名后新名称未回读", findQuery(iid, renamed));
                    assertEquals("重命名后旧名称仍存在", null, findQuery(iid, name));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-edit-content-from-main-tab", "查询页编辑 SQL 并真库执行", () -> {
                try {
                    ShellQuery query = findQuery(iid, renamed);
                    assertNotNull("编辑前查询不存在", query);
                    saveFromMainTab(uiRef[0], query, editSql);
                    ShellQuery stored = findQuery(iid, renamed);
                    assertNotNull("编辑后查询丢失", stored);
                    assertEquals("查询页编辑内容未保存", editSql, stored.getContent());
                    driver.execute(stored.getContent());
                    assertEquals("编辑后的 SQL 未真库执行", 2L, rowCount(driver, lane.q + table + lane.q));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "query-drop", "删除查询后本地 store 不再回读", () -> {
                try {
                    ShellQuery query = findQuery(iid, renamed);
                    assertNotNull("删除前查询不存在", query);
                    assertFalse("删除查询失败", !ShellQueryStore.INSTANCE.delete(query));
                    assertEquals("删除后查询仍存在", null, findQuery(iid, renamed));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            System.out.println(matrix.render());
            assertFalse("查询真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            if (uiRef[0] != null) {
                ShellQueryStore.INSTANCE.list(iid).stream()
                        .filter(q -> q.getName() != null && q.getName().startsWith(name))
                        .forEach(q -> ShellQueryStore.INSTANCE.delete(q));
            }
            try {
                driver.execute("DROP TABLE " + lane.q + table + lane.q);
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
        }
    }

    private static long rowCount(DbDriver driver, String table) {
        Object value = scalar(driver, "SELECT COUNT(*) AS \"V\" FROM " + table);
        return value == null ? -1L : ((Number) value).longValue();
    }

    private static QueryUiContext newQueryUi(DbDriver driver, DBClient client, Lane lane) throws Throwable {
        return runOnFx(() -> {
            ShellDBTreeView view = lane.treeView.get();
            ShellDBTreeItem scope = lane.scopeItem.apply(view, client);
            view.root().addChild(scope);
            ShellDBQueriesTreeItem queries = new ShellDBQueriesTreeItem(view);
            scope.addChild(queries);
            ShellQueryTarget target = ShellQueryTargets.of(scope);
            return new QueryUiContext(view, scope, queries, target);
        });
    }

    private static void saveFromMainTab(QueryUiContext ui, ShellQuery query, String sql) throws Throwable {
        ShellDBQueryMainTabController controller = runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/query/shellDBQueryMainTab.fxml");
            ShellDBQueryMainTabController loaded = (ShellDBQueryMainTabController) result.getController();
            loaded.init(query, ui.target);
            return loaded;
        });
        runOnFx(() -> {
            Object queryArea = getField(controller, "queryArea");
            invoke(queryArea, "text", sql);
            invoke(controller, "save");
            return null;
        });
    }

    private static ShellDBQueryTreeItem addQueryItem(QueryUiContext ui, ShellQuery query) throws Throwable {
        return runOnFx(() -> {
            ShellDBQueryTreeItem item = new ShellDBQueryTreeItem(query, ui.treeView);
            ui.queries.addChild(item);
            return item;
        });
    }

    private static ShellQuery newQuery(String iid, String name, String content) {
        ShellQuery query = new ShellQuery();
        query.setIid(iid);
        query.setName(name);
        query.setContent(content);
        return query;
    }

    private static ShellQuery findQuery(String iid, String name) {
        if (name == null) {
            return null;
        }
        return ShellQueryStore.INSTANCE.list(iid).stream()
                .filter(query -> name.equalsIgnoreCase(query.getName()))
                .findFirst().orElse(null);
    }

    // ---------- 设施 ----------

    private static final class Lane {
        private final String id;
        private final String database;
        private final String schema;
        private final String q;
        private final Supplier<ShellDBTreeView> treeView;
        private final java.util.function.BiFunction<ShellDBTreeView, DBClient, ShellDBTreeItem> scopeItem;

        private Lane(String id, String database, String schema, String q,
                     Supplier<ShellDBTreeView> treeView,
                     java.util.function.BiFunction<ShellDBTreeView, DBClient, ShellDBTreeItem> scopeItem) {
            this.id = id;
            this.database = database;
            this.schema = schema;
            this.q = q;
            this.treeView = treeView;
            this.scopeItem = scopeItem;
        }
    }

    private static final class QueryUiContext {
        private final ShellDBTreeView treeView;
        private final ShellDBTreeItem root;
        private final ShellDBQueriesTreeItem queries;
        private final ShellQueryTarget target;

        private QueryUiContext(ShellDBTreeView treeView, ShellDBTreeItem root,
                               ShellDBQueriesTreeItem queries, ShellQueryTarget target) {
            this.treeView = treeView;
            this.root = root;
            this.queries = queries;
            this.target = target;
        }
    }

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

    private static void recreateSchema(DBClient client, String database, String dropSql, String createSql) {
        try {
            client.executeSql(database, null, dropSql);
        } catch (Exception ignored) {
            // 首次执行时 schema 不存在
        }
        client.executeSql(database, null, createSql);
    }

    private static <T extends ShellBaseClient & DBClient> void close(T client, String database, String dropSchemaSql) {
        if (client == null) {
            return;
        }
        if (dropSchemaSql != null) {
            try {
                client.executeSql(database, null, dropSchemaSql);
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
        }
        try {
            client.close();
        } catch (Exception ignored) {
            // 清理失败不掩盖测试结论
        }
    }

    private static Endpoint endpoint(String prefix, String host, int port, String user, String database) {
        return new Endpoint(
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".host", env(prefix + "_HOST", host)),
                Integer.parseInt(System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".port",
                        env(prefix + "_PORT", String.valueOf(port)))),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".user", env(prefix + "_USER", user)),
                System.getProperty(prefix.toLowerCase(Locale.ROOT) + ".password", env(prefix + "_PASSWORD", QaDefaults.password(prefix))),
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
