package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseView;
import cn.oyzh.easyshell.mariadb.object.MariadbView;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlView;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlView;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.kingbase.object.KingbaseView;
import cn.oyzh.easyshell.trees.kingbase.ShellKingbaseTreeView;
import cn.oyzh.easyshell.trees.kingbase.view.ShellKingbaseViewTreeItem;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.dameng.view.ShellDamengViewTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeView;
import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewTreeItem;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.oceanbase.ShellOceanbaseTreeView;
import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oceanbase.view.ShellOceanbaseViewTreeItem;
import cn.oyzh.easyshell.trees.mariadb.view.ShellMariadbViewTreeItem;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.view.ShellMysqlViewTreeItem;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.oracle.view.ShellOracleViewTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.view.ShellPostgresqlViewTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.trees.sqlserver.view.ShellSqlServerViewTreeItem;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;
import cn.oyzh.easyshell.opengauss.object.OpenGaussView;
import cn.oyzh.easyshell.trees.opengauss.ShellOpenGaussTreeView;
import cn.oyzh.easyshell.trees.opengauss.view.ShellOpenGaussViewTreeItem;

/**
 * 组件生命周期矩阵 · 视图真库 lane（PG / SQLServer / DB2 / Oracle / 达梦）。
 *
 * <p>覆盖新增、树菜单、克隆、改定义、重命名、删除；用真实视图查询结果验证定义生效，
 * 不能只回读目录文本。密码只从环境变量注入。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ViewLiveMatrixTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellSqlServerColumnUtil.init();
        ShellOpenGaussColumnUtil.init();
        ShellDb2ColumnUtil.init();
        ShellDamengColumnUtil.init();
        ShellOceanbaseColumnUtil.init();
        ShellOracleColumnUtil.init();
    }

    @Test
    public void postgresqlViewScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_view_live",
                "DROP SCHEMA IF EXISTS easyshell_component_view_live CASCADE",
                "CREATE SCHEMA easyshell_component_view_live");
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("pg-live", DBDialect.POSTGRESQL, ep.database, schema.name, "\"",
                    ShellPostgresqlTreeView::new,
                    ViewLiveMatrixTest::pgView,
                    (view, tree) -> new ShellPostgresqlViewTreeItem((PostgresqlView) view, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void openGaussViewScenarios() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_view_live",
                "DROP SCHEMA IF EXISTS easyshell_component_view_live CASCADE",
                "CREATE SCHEMA easyshell_component_view_live");
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("opengauss-live", DBDialect.OPENGAUSS, ep.database, schema.name, "\"",
                    ShellOpenGaussTreeView::new,
                    ViewLiveMatrixTest::openGaussView,
                    (view, tree) -> new ShellOpenGaussViewTreeItem((OpenGaussView) view, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void kingbaseViewScenarios() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_view_live",
                "DROP SCHEMA IF EXISTS easyshell_component_view_live CASCADE",
                "CREATE SCHEMA easyshell_component_view_live");
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("kingbase-live", DBDialect.KINGBASE, ep.database, schema.name, "\"",
                    ShellKingbaseTreeView::new,
                    ViewLiveMatrixTest::kingbaseView,
                    (view, tree) -> new ShellKingbaseViewTreeItem((KingbaseView) view, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void sqlServerViewScenarios() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_view_live",
                "DROP SCHEMA IF EXISTS easyshell_component_view_live",
                "CREATE SCHEMA easyshell_component_view_live");
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("sqlserver-live", DBDialect.SQLSERVER, ep.database, schema.name, "\"",
                    ShellSqlServerTreeView::new,
                    ViewLiveMatrixTest::sqlServerView,
                    (view, tree) -> new ShellSqlServerViewTreeItem((SqlServerView) view, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void db2ViewScenarios() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("EASYSHELL_COMP_VIEW_LIVE",
                "DROP SCHEMA EASYSHELL_COMP_VIEW_LIVE RESTRICT",
                "CREATE SCHEMA EASYSHELL_COMP_VIEW_LIVE");
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("db2-live", DBDialect.DB2, ep.database, schema.name, "\"",
                    ShellDb2TreeView::new,
                    ViewLiveMatrixTest::db2View,
                    (view, tree) -> new ShellDb2ViewTreeItem((Db2View) view, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void oracleViewScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            Lane lane = new Lane("oracle-live", DBDialect.ORACLE, ep.database, schema, "\"",
                    ShellOracleTreeView::new,
                    ViewLiveMatrixTest::oracleView,
                    (view, tree) -> new ShellOracleViewTreeItem((OracleView) view, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void mysqlViewScenarios() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", null);
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_view_live";
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("mysql-live", DBDialect.MYSQL, database, null, "`",
                    ShellMysqlTreeView::new,
                    ViewLiveMatrixTest::mysqlView,
                    (view, tree) -> new ShellMysqlViewTreeItem((MysqlView) view, tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void mariadbViewScenarios() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", null);
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_view_live";
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("mariadb-live", DBDialect.MARIADB, database, null, "`",
                    ShellMariadbTreeView::new,
                    ViewLiveMatrixTest::mariadbView,
                    (view, tree) -> new ShellMariadbViewTreeItem((MariadbView) view, tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void oceanbaseViewScenarios() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", null);
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_view_live";
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("oceanbase-live", DBDialect.OCEANBASE, database, null, "`",
                    ShellOceanbaseTreeView::new,
                    ViewLiveMatrixTest::oceanbaseView,
                    (view, tree) -> new ShellOceanbaseViewTreeItem((OceanbaseView) view, tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void damengViewScenarios() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            Lane lane = new Lane("dameng-live", DBDialect.DAMENG, null, schema, "\"",
                    ShellDamengTreeView::new,
                    ViewLiveMatrixTest::damengView,
                    (view, tree) -> new ShellDamengViewTreeItem((DamengView) view, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    private static <T extends ShellBaseClient & DBClient> void run(Lane lane, T client) {
        // Oracle 11g 标识符上限 30，夹具名含 _RENAMED/_CLONE 后缀，必须缩短随机段；
        // 其它方言沿用 10 位随机段，避免碰撞。
        int suffixLen = lane.dialect == DBDialect.ORACLE ? 4 : 10;
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, suffixLen).toUpperCase(Locale.ROOT);
        String base = "QA_VIEW_BASE_" + suffix;
        String source = "QA_COMP_VIEW_" + suffix;
        String clone = source + "_CLONE";
        String renamed = source + "_RENAMED";
        String definition = definition(lane, base, false);
        String alteredDefinition = definition(lane, base, true);
        CoverageMatrix matrix = new CoverageMatrix();
        DbDriver driver = new SimpleLiveDbDriver(lane.driverId, lane.dialect, client,
                lane.database, lane.schema, lane.quote);
        try {
            prepareBase(driver, lane, base);

            ScenarioAssert.check(driver, matrix, "view-create-and-query", "新建视图并查询真实数据", () -> {
                try {
                    createView(client, lane, source, definition);
                    assertNotNull("新建视图未回读", selectView(client, lane, source));
                    ScenarioAssert.equals(3L, viewCount(driver, lane, source), "新建视图行数不正确");
                    ScenarioAssert.equals("alpha", viewName(driver, lane, source, 1), "新建视图列值不正确");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "view-ui-menu-wiring", "真实视图树节点包含设计/重命名/删除/克隆入口", () -> {
                try {
                    DBView view = selectView(client, lane, source);
                    assertNotNull("视图不存在，无法构建树节点", view);
                    int menuSize = ComponentTestSupport.runOnFx(() -> {
                        ShellDBTreeView tree = lane.treeView.get();
                        tree.setClient(client);
                        ShellDBViewTreeItem item = lane.treeItem.apply(view, (RichTreeView) tree);
                        return item.getMenuItems().size();
                    });
                    assertTrue("视图节点菜单过少: " + menuSize, menuSize >= 4);
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "view-clone", "克隆视图保留定义与数据", () -> {
                try {
                    client.cloneView(new DBCloneParam(lane.database, lane.schema, source, clone, false));
                    assertNotNull("克隆视图未回读", selectView(client, lane, clone));
                    ScenarioAssert.equals(3L, viewCount(driver, lane, clone), "克隆视图行数不一致");
                    ScenarioAssert.equals("alpha", viewName(driver, lane, clone, 1), "克隆视图列值不一致");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "view-alter-content", "修改视图定义后查询结果变化", () -> {
                try {
                    DBView changed = lane.newView(source, alteredDefinition);
                    DBViewAlertParam<DBView> param = new DBViewAlertParam<>(changed);
                    client.applyScope(param, lane.database, lane.schema);
                    client.alertView(param);
                    ScenarioAssert.equals(1L, viewCount(driver, lane, source), "改视图定义后行数未变化");
                    ScenarioAssert.equals("beta", viewName(driver, lane, source, 2), "改视图定义后列值不正确");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "view-invalid-definition-keeps-old", "错误定义被拒绝且旧视图仍可查询", () -> {
                try {
                    String invalidDefinition = definition(lane, "QA_VIEW_MISSING_" + suffix, false);
                    DBView invalidView = lane.newView(source, invalidDefinition);
                    DBViewAlertParam<DBView> param = new DBViewAlertParam<>(invalidView);
                    client.applyScope(param, lane.database, lane.schema);
                    boolean rejected = false;
                    try {
                        client.alertView(param);
                    } catch (Throwable expected) {
                        rejected = true;
                    }
                    assertTrue("错误视图定义不应保存成功", rejected);
                    assertNotNull("错误定义后旧视图丢失", selectView(client, lane, source));
                    ScenarioAssert.equals(1L, viewCount(driver, lane, source), "错误定义后旧视图行数变化");
                    ScenarioAssert.equals("beta", viewName(driver, lane, source, 2), "错误定义后旧视图内容变化");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "view-retry-valid-definition", "错误定义后仍可正常修改视图", () -> {
                try {
                    DBView changed = lane.newView(source, alteredDefinition);
                    DBViewAlertParam<DBView> param = new DBViewAlertParam<>(changed);
                    client.applyScope(param, lane.database, lane.schema);
                    client.alertView(param);
                    ScenarioAssert.equals(1L, viewCount(driver, lane, source), "重试修改后视图行数变化");
                    ScenarioAssert.equals("beta", viewName(driver, lane, source, 2), "重试修改后视图内容错误");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "view-rename", "重命名视图后查询正常", () -> {
                try {
                    client.renameView(new DBRenameParam(lane.database, lane.schema, source, renamed));
                    assertNull("重命名后旧视图仍存在", selectView(client, lane, source));
                    assertNotNull("重命名后新视图不存在", selectView(client, lane, renamed));
                    ScenarioAssert.equals(1L, viewCount(driver, lane, renamed), "重命名后行数变化");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "view-drop", "删除视图后目录与查询都消失", () -> {
                try {
                    client.dropView(lane.newView(renamed, alteredDefinition));
                    assertNull("删除后视图仍存在", selectView(client, lane, renamed));
                    assertTrue("删除后视图仍可查询",
                            queryRejected(driver, "SELECT COUNT(*) AS \"V\" FROM " + qualified(lane,renamed)));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });
        } finally {
            for (String name : List.of(source, clone, renamed)) {
                try {
                    client.dropView(lane.newView(name, definition));
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
            try {
                driver.execute("DROP TABLE " + qualified(lane,base));
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
            System.out.println(matrix.render());
            assertFalse("视图真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static void prepareBase(DbDriver driver, Lane lane, String base) {
        String q = lane.quote;
        driver.execute("CREATE TABLE " + qualified(lane, base)
                + " (" + q + "ID" + q + " INT NOT NULL PRIMARY KEY, " + q + "NAME" + q + " VARCHAR(60))");
        driver.execute("INSERT INTO " + qualified(lane, base)
                + " (" + q + "ID" + q + ", " + q + "NAME" + q + ") VALUES (1, 'alpha')");
        driver.execute("INSERT INTO " + qualified(lane, base)
                + " (" + q + "ID" + q + ", " + q + "NAME" + q + ") VALUES (2, 'beta')");
        driver.execute("INSERT INTO " + qualified(lane, base)
                + " (" + q + "ID" + q + ", " + q + "NAME" + q + ") VALUES (3, 'gamma')");
    }

    private static String definition(Lane lane, String base, boolean altered) {
        String q = lane.quote;
        return "SELECT " + q + "ID" + q + ", " + q + "NAME" + q + " FROM " + qualified(lane, base)
                + " WHERE " + q + "ID" + q + " " + (altered ? "= 2" : ">= 1");
    }

    private static String qualified(Lane lane, String name) {
        String q = lane.quote;
        if (lane.schema == null || lane.schema.isEmpty()) {
            return q + name + q;
        }
        return q + lane.schema + q + "." + q + name + q;
    }

    private static String bt(String value) {
        return "`" + value + "`";
    }

    private static void recreateDatabase(DBClient client, String database) {
        client.executeSql(null, null, "DROP DATABASE IF EXISTS " + bt(database));
        client.executeSql(null, null, "CREATE DATABASE " + bt(database));
    }

    private static <T extends ShellBaseClient & DBClient> void createView(T client, Lane lane,
                                                                          String name, String definition) {
        DBViewCreateParam<DBView> param = new DBViewCreateParam<>(lane.newView(name, definition));
        client.applyScope(param, lane.database, lane.schema);
        client.createView(param);
    }

    private static DBView selectView(DBClient client, Lane lane, String name) {
        return client.selectView(client.viewParam(lane.database, lane.schema, name));
    }

    private static long viewCount(DbDriver driver, Lane lane, String name) {
        String q = lane.quote;
        Object value = scalar(driver, "SELECT COUNT(*) AS " + q + "V" + q + " FROM " + qualified(lane, name));
        return ((Number) value).longValue();
    }

    private static Object viewName(DbDriver driver, Lane lane, String name, int id) {
        String q = lane.quote;
        return scalar(driver, "SELECT " + q + "NAME" + q + " AS " + q + "V" + q + " FROM " + qualified(lane, name)
                + " WHERE " + q + "ID" + q + " = " + id);
    }

    private static boolean queryRejected(DbDriver driver, String sql) {
        try {
            DBQueryResults<?> results = driver.executeResult(sql);
            if (results == null || !results.isSuccess()) {
                return true;
            }
            if (results.getErrMsg() != null && !results.getErrMsg().trim().isEmpty()) {
                return true;
            }
            if (results.getResults() == null || results.getResults().isEmpty()) {
                return true;
            }
            for (DBQueryResult result : results.getResults()) {
                if (!result.isSuccess()
                        || result.getMsg() != null && !result.getMsg().trim().isEmpty()
                        || result.getRecords() == null
                        || result.getRecords().isEmpty()) {
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            return true;
        }
    }

    private static DBView configure(DBView view, Lane lane, String name, String definition) {
        view.setDbName(lane.database);
        view.setSchema(lane.schema);
        view.setName(name);
        view.setDefinition(definition);
        return view;
    }

    private static DBView pgView(Lane lane, String name) {
        return configure(new PostgresqlView(), lane, name, null);
    }

    private static DBView openGaussView(Lane lane, String name) {
        return configure(new OpenGaussView(), lane, name, null);
    }

    private static DBView kingbaseView(Lane lane, String name) {
        return configure(new KingbaseView(), lane, name, null);
    }

    private static DBView sqlServerView(Lane lane, String name) {
        return configure(new SqlServerView(), lane, name, null);
    }

    private static DBView db2View(Lane lane, String name) {
        return configure(new Db2View(), lane, name, null);
    }

    private static DBView oracleView(Lane lane, String name) {
        return configure(new OracleView(), lane, name, null);
    }

    private static DBView damengView(Lane lane, String name) {
        return configure(new DamengView(), lane, name, null);
    }

    private static DBView mysqlView(Lane lane, String name) {
        return configure(new MysqlView(), lane, name, null);
    }

    private static DBView mariadbView(Lane lane, String name) {
        return configure(new MariadbView(), lane, name, null);
    }

    private static DBView oceanbaseView(Lane lane, String name) {
        return configure(new OceanbaseView(), lane, name, null);
    }

    private static void recreateSchema(DBClient client, String database, Schema schema) {
        try {
            client.executeSql(database, null, schema.dropSql);
        } catch (Exception ignored) {
            // 首次执行时 schema 不存在
        }
        client.executeSql(database, null, schema.createSql);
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
            // 关闭失败不掩盖测试结论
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
        int timeout = "Oceanbase".equalsIgnoreCase(prototype) ? 120 : 5;
        connect.setConnectTimeOut(timeout);
        T client = factory.apply(connect);
        client.start(timeout * 1000);
        assertTrue("真库连接失败: " + prototype, client.isConnected());
        return client;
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

    private static final class Schema {
        private final String name;
        private final String dropSql;
        private final String createSql;

        private Schema(String name, String dropSql, String createSql) {
            this.name = name;
            this.dropSql = dropSql;
            this.createSql = createSql;
        }
    }

    private static final class Lane {
        private final String driverId;
        private final DBDialect dialect;
        private final String database;
        private final String schema;
        private final String quote;
        private final Supplier<ShellDBTreeView> treeView;
        private final BiFunction<Lane, String, DBView> viewFactory;
        private final BiFunction<DBView, RichTreeView, ShellDBViewTreeItem> treeItem;

        private Lane(String driverId, DBDialect dialect, String database, String schema, String quote,
                     Supplier<ShellDBTreeView> treeView,
                     BiFunction<Lane, String, DBView> viewFactory,
                     BiFunction<DBView, RichTreeView, ShellDBViewTreeItem> treeItem) {
            this.driverId = driverId;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.quote = quote;
            this.treeView = treeView;
            this.viewFactory = viewFactory;
            this.treeItem = treeItem;
        }

        private DBView newView(String name, String definition) {
            DBView view = this.viewFactory.apply(this, name);
            view.setDefinition(definition);
            return view;
        }
    }
}
