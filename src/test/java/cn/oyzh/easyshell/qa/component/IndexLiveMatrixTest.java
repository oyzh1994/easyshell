package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.trees.kingbase.ShellKingbaseTreeView;
import cn.oyzh.easyshell.trees.kingbase.schema.ShellKingbaseSchemaTreeItem;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeView;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.oceanbase.ShellOceanbaseTreeView;
import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndex;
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
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;
import cn.oyzh.easyshell.trees.opengauss.ShellOpenGaussTreeView;
import cn.oyzh.easyshell.trees.opengauss.schema.ShellOpenGaussSchemaTreeItem;

/**
 * 组件生命周期矩阵 · 索引真库 lane（PG / SQLServer / DB2 / Oracle / 达梦 / MySQL / MariaDB）。
 *
 * <p>从真实作用域树节点与索引树节点出发，执行定义落库、菜单入口、重建改列、
 * 克隆、重命名、删除。除目录回读外，用唯一索引约束真实拦截重复写入来验证定义生效。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class IndexLiveMatrixTest {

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
    public void postgresqlIndexScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_index_live",
                "DROP SCHEMA IF EXISTS easyshell_component_index_live CASCADE",
                "CREATE SCHEMA easyshell_component_index_live");
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("pg-live", "pg", DBDialect.POSTGRESQL, ep.database, schema.name,
                    IndexLiveMatrixTest::dq,
                    ShellPostgresqlTreeView::new,
                    (c, tree) -> new ShellPostgresqlSchemaTreeItem(
                            ((ShellPostgresqlClient) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void openGaussIndexScenarios() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_index_live",
                "DROP SCHEMA IF EXISTS easyshell_component_index_live CASCADE",
                "CREATE SCHEMA easyshell_component_index_live");
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("opengauss-live", "opengauss", DBDialect.OPENGAUSS, ep.database, schema.name,
                    IndexLiveMatrixTest::dq,
                    ShellOpenGaussTreeView::new,
                    (c, tree) -> new ShellOpenGaussSchemaTreeItem(
                            ((ShellOpenGaussClient) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void kingbaseIndexScenarios() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_index_live",
                "DROP SCHEMA IF EXISTS easyshell_component_index_live CASCADE",
                "CREATE SCHEMA easyshell_component_index_live");
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("kingbase-live", "kingbase", DBDialect.KINGBASE, ep.database, schema.name,
                    IndexLiveMatrixTest::dq,
                    ShellKingbaseTreeView::new,
                    (c, tree) -> new ShellKingbaseSchemaTreeItem(
                            ((ShellKingbaseClient) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void sqlServerIndexScenarios() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_index_live",
                "DROP SCHEMA IF EXISTS easyshell_component_index_live",
                "CREATE SCHEMA easyshell_component_index_live");
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("sqlserver-live", "sqlserver", DBDialect.SQLSERVER, ep.database, schema.name,
                    IndexLiveMatrixTest::bq,
                    ShellSqlServerTreeView::new,
                    (c, tree) -> new ShellSqlServerSchemaTreeItem(
                            ((ShellSqlServerClient) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void db2IndexScenarios() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("EASYSHELL_COMP_INDEX_LIVE",
                "DROP SCHEMA EASYSHELL_COMP_INDEX_LIVE RESTRICT",
                "CREATE SCHEMA EASYSHELL_COMP_INDEX_LIVE");
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("db2-live", "db2", DBDialect.DB2, ep.database, schema.name,
                    IndexLiveMatrixTest::dq,
                    ShellDb2TreeView::new,
                    (c, tree) -> new ShellDb2SchemaTreeItem(
                            ((ShellDb2Client) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void oracleIndexScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            Lane lane = new Lane("oracle-live", "oracle", DBDialect.ORACLE, ep.database, schema,
                    IndexLiveMatrixTest::dq,
                    ShellOracleTreeView::new,
                    (c, tree) -> new ShellOracleSchemaTreeItem(
                            ((ShellOracleClient) c).schema(null, schema), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void damengIndexScenarios() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            Lane lane = new Lane("dameng-live", "dameng", DBDialect.DAMENG, null, schema,
                    IndexLiveMatrixTest::dq,
                    ShellDamengTreeView::new,
                    (c, tree) -> new ShellDamengSchemaTreeItem(
                            ((ShellDamengClient) c).schema(null, schema), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void mysqlIndexScenarios() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", null);
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_index_live";
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("mysql-live", "mysql", DBDialect.MYSQL, database, null,
                    IndexLiveMatrixTest::bt,
                    ShellMysqlTreeView::new,
                    (c, tree) -> new ShellMysqlDatabaseTreeItem(
                            ((ShellMysqlClient) c).database(database), tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void mariadbIndexScenarios() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", null);
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_index_live";
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("mariadb-live", "mariadb", DBDialect.MARIADB, database, null,
                    IndexLiveMatrixTest::bt,
                    ShellMariadbTreeView::new,
                    (c, tree) -> new ShellMariadbDatabaseTreeItem(
                            ((ShellMariadbClient) c).database(database), tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void oceanbaseIndexScenarios() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", null);
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_index_live";
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("oceanbase-live", "oceanbase", DBDialect.OCEANBASE, database, null,
                    IndexLiveMatrixTest::bt,
                    ShellOceanbaseTreeView::new,
                    (c, tree) -> new ShellOceanbaseDatabaseTreeItem(
                            ((ShellOceanbaseClient) c).database(database), tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    private static <T extends ShellBaseClient & DBClient> void run(Lane lane, T client) {
        // Oracle 11g 标识符上限 30，夹具名含 _RENAMED/_CLONE 后缀，必须缩短随机段；
        // 其它方言沿用 10 位随机段，避免碰撞。
        int suffixLen = lane.dialect == DBDialect.ORACLE ? 4 : 10;
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, suffixLen).toUpperCase(Locale.ROOT);
        String table = "QA_COMP_IDX_TBL_" + suffix;
        String source = "QA_COMP_IDX_OBJ_" + suffix;
        String clone = source + "_CLONE";
        String renamed = source + "_RENAMED";
        CoverageMatrix matrix = new CoverageMatrix();
        DbDriver driver = new SimpleLiveDbDriver(lane.driverId, lane.dialect, client,
                lane.database, lane.schema, lane.quote());
        try {
            driver.execute("CREATE TABLE " + tableRef(lane, table) + " ("
                    + lane.q.apply("ID") + " INT NOT NULL PRIMARY KEY, "
                    + lane.q.apply("NAME") + " VARCHAR(60), "
                    + lane.q.apply("QTY") + " INT)");
            driver.execute(insertSql(lane, table, 1, "alpha", 10));
            driver.execute(insertSql(lane, table, 2, "beta", 20));
            driver.execute(insertSql(lane, table, 3, "gamma", 30));

            ShellDBTreeView tree = runOnFx(() -> {
                ShellDBTreeView view = lane.treeView.get();
                view.setClient(client);
                return view;
            });
            ShellIndexTarget target = (ShellIndexTarget) runOnFx(() -> lane.targetFactory.apply(client, tree));

            ScenarioAssert.check(driver, matrix, "index-create-and-unique-behavior", "定义落库且唯一约束真实生效", () -> {
                try {
                    target.executeIndexSql(ShellIndexHelper.parseSqlList(
                            indexDefinition(lane, table, source, "NAME"), lane.dialect));
                    DBIndex index = findIndex(target, source);
                    assertNotNull("新建索引未回读", index);
                    String definition = target.selectIndexDefinition(index);
                    assertNotNull("索引定义未回读", definition);
                    assertTrue("索引定义未回读列名: " + definition, definition.contains("NAME"));
                    assertTrue("唯一索引未拦截重复 NAME", queryRejected(driver, insertSql(lane, table, 91, "alpha", 91)));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            if (lane.dialect == DBDialect.POSTGRESQL || lane.dialect == DBDialect.SQLITE) {
                ScenarioAssert.check(driver, matrix, "index-where-roundtrip", "部分索引条件落库后可回显", () -> {
                    try {
                        String whereIndex = source + "_WHERE";
                        driver.execute("CREATE INDEX " + lane.q.apply(whereIndex)
                                + " ON " + tableRef(lane, table)
                                + " (" + lane.q.apply("QTY") + ") WHERE " + lane.q.apply("QTY") + " > 10");
                        DBIndex index = findIndex(target, whereIndex);
                        assertNotNull("部分索引未回读", index);
                        String where = index.getWhere();
                        assertTrue("索引条件未回显: " + where,
                                where != null && where.toUpperCase(Locale.ROOT).contains("> 10"));
                    } catch (Throwable ex) {
                        throw rethrow(ex);
                    }
                });
            } else {
                ScenarioAssert.skip(driver, matrix, "index-where-roundtrip", "capability",
                        "该方言不支持部分索引条件");
            }

            ScenarioAssert.check(driver, matrix, "index-ui-menu-wiring", "真实索引树节点包含设计/重命名/删除/克隆入口", () -> {
                try {
                    DBIndex index = findIndex(target, source);
                    assertNotNull("索引不存在，无法构建树节点", index);
                    int menuSize = runOnFx(() -> {
                        ShellDBIndexTreeItem item = new ShellDBIndexTreeItem(index, tree, target);
                        return item.getMenuItems().size();
                    });
                    assertTrue("索引节点菜单过少: " + menuSize, menuSize >= 5);
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "index-alter-content", "重建索引后约束列变化并真实生效", () -> {
                try {
                    DBIndex before = findIndex(target, source);
                    assertNotNull("改索引前不存在", before);
                    client.rebuildIndex(before, source, indexDefinition(lane, table, source, "QTY"));
                    DBIndex after = findIndex(target, source);
                    assertNotNull("重建后索引消失", after);
                    String definition = target.selectIndexDefinition(after);
                    assertTrue("重建后列名未变化: " + definition, definition.contains("QTY"));
                    assertTrue("新索引未拦截重复 QTY", queryRejected(driver, insertSql(lane, table, 92, "alpha", 10)));
                    // 旧 NAME 约束应已被释放：同名但 QTY 不同必须能写入
                    driver.execute(insertSql(lane, table, 93, "alpha", 93));
                    driver.execute("DELETE FROM " + tableRef(lane, table) + " WHERE " + lane.q.apply("ID") + " = 93");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "index-invalid-definition-keeps-old", "错误定义被拒绝且旧索引仍生效", () -> {
                try {
                    DBIndex before = findIndex(target, source);
                    assertNotNull("改索引前不存在", before);
                    String invalidDefinition = indexDefinition(lane, table, source, "NO_SUCH_COLUMN");
                    boolean rejected = false;
                    try {
                        client.rebuildIndex(before, source, invalidDefinition);
                    } catch (Throwable expected) {
                        rejected = true;
                    }
                    assertTrue("错误索引定义不应保存成功", rejected);
                    DBIndex after = findIndex(target, source);
                    assertNotNull("错误定义后旧索引丢失", after);
                    String definition = target.selectIndexDefinition(after);
                    assertTrue("旧索引定义未保留: " + definition, definition.contains("QTY"));
                    assertTrue("旧唯一约束未保留", queryRejected(driver, insertSql(lane, table, 97, "alpha", 10)));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "index-retry-valid-definition", "错误定义后仍可正常重建索引", () -> {
                try {
                    DBIndex before = findIndex(target, source);
                    assertNotNull("重试重建前索引不存在", before);
                    client.rebuildIndex(before, source, indexDefinition(lane, table, source, "QTY"));
                    DBIndex after = findIndex(target, source);
                    assertNotNull("重试重建后索引丢失", after);
                    assertTrue("重试后列定义不正确", target.selectIndexDefinition(after).contains("QTY"));
                    assertTrue("重试后唯一约束未生效", queryRejected(driver, insertSql(lane, table, 98, "alpha", 20)));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            if (List.of("db2", "oracle", "dameng").contains(lane.dialectId)) {
                // 这些方言禁止同一列组合重复建索引，克隆必然被服务端拒绝，属于产品能力边界。
                ScenarioAssert.skip(driver, matrix, "index-clone", "clone",
                        "方言禁止同一列重复索引，索引克隆属于预期能力缺口");
            } else {
                ScenarioAssert.check(driver, matrix, "index-clone", "克隆索引后两个唯一约束同时生效", () -> {
                    try {
                        DBIndex index = findIndex(target, source);
                        assertNotNull("克隆前源索引不存在", index);
                        target.cloneIndex(index, clone);
                        DBIndex cloned = findIndex(target, clone);
                        assertNotNull("克隆索引未回读", cloned);
                        assertTrue("克隆索引定义不正确", target.selectIndexDefinition(cloned).contains("QTY"));
                        assertTrue("克隆后约束未生效", queryRejected(driver, insertSql(lane, table, 94, "delta", 20)));
                        // 清理克隆，确保后续重命名/删除场景只观察源索引的行为
                        target.dropIndex(cloned);
                        assertNull("克隆索引删除失败", findIndex(target, clone));
                    } catch (Throwable ex) {
                        throw rethrow(ex);
                    }
                });
            }

            ScenarioAssert.check(driver, matrix, "index-rename", "重命名索引后旧名消失且约束保持", () -> {
                try {
                    DBIndex index = findIndex(target, source);
                    assertNotNull("重命名前源索引不存在", index);
                    target.renameIndex(index, renamed);
                    assertNull("重命名后旧索引仍存在", findIndex(target, source));
                    assertNotNull("重命名后新索引不存在", findIndex(target, renamed));
                    assertTrue("重命名后约束未保持", queryRejected(driver, insertSql(lane, table, 95, "epsilon", 30)));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "index-drop", "删除索引后目录消失且约束解除", () -> {
                try {
                    DBIndex index = findIndex(target, renamed);
                    assertNotNull("删除前索引不存在", index);
                    target.dropIndex(index);
                    assertNull("删除后索引仍存在", findIndex(target, renamed));
                    // 克隆索引已在上一场景清理；重复 QTY 能写入说明重命名后的索引确实被删除
                    driver.execute(insertSql(lane, table, 96, "zeta", 10));
                    driver.execute("DELETE FROM " + tableRef(lane, table) + " WHERE " + lane.q.apply("ID") + " = 96");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });
        } finally {
            for (String name : List.of(source, clone, renamed)) {
                try {
                    client.dropIndexIfExists(client.index(lane.database, lane.schema, name));
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
            try {
                client.dropTableIfExists(client.table(lane.database, lane.schema, table));
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
            System.out.println(matrix.render());
            assertFalse("索引真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static DBIndex findIndex(ShellIndexTarget target, String name) {
        return target.selectIndexes().stream()
                .filter(index -> name.equalsIgnoreCase(index.getName()))
                .findFirst()
                .map(index -> {
                    // selectIndexes 只回填名称与所属表；删除/重建必须带库与模式，
                    // 否则 SQLServer 会拼出 [table].[index] 而 MySQL 会报 No database selected。
                    target.applyIndexScope(index);
                    return index;
                })
                .orElse(null);
    }

    private static String indexDefinition(Lane lane, String table, String name, String column) {
        String index = lane.q.apply(name);
        String tableRef = tableRef(lane, table);
        return switch (lane.dialectId) {
            // PostgreSQL 的 CREATE INDEX 名称不能带模式前缀，模式由表决定
            case "db2", "oracle", "dameng" ->
                    "CREATE UNIQUE INDEX " + lane.q.apply(lane.schema) + "." + index
                            + " ON " + tableRef + " (" + lane.q.apply(column) + ")";
            default -> "CREATE UNIQUE INDEX " + index
                    + " ON " + tableRef + " (" + lane.q.apply(column) + ")";
        };
    }

    private static String insertSql(Lane lane, String table, int id, String name, int qty) {
        return "INSERT INTO " + tableRef(lane, table)
                + " (" + lane.q.apply("ID") + ", " + lane.q.apply("NAME") + ", " + lane.q.apply("QTY")
                + ") VALUES (" + id + ", '" + name + "', " + qty + ")";
    }

    private static String tableRef(Lane lane, String table) {
        String scope = "mysql".equals(lane.dialectId) || "mariadb".equals(lane.dialectId) || "oceanbase".equals(lane.dialectId)
                ? lane.database : lane.schema;
        return lane.q.apply(scope) + "." + lane.q.apply(table);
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

    private static String dq(String value) {
        return "\"" + value + "\"";
    }

    private static String bq(String value) {
        return "[" + value + "]";
    }

    private static String bt(String value) {
        return "`" + value + "`";
    }

    private static void recreateSchema(DBClient client, String database, Schema schema) {
        try {
            client.executeSql(database, null, schema.dropSql);
        } catch (Exception ignored) {
            // 首次执行时 schema 不存在
        }
        client.executeSql(database, null, schema.createSql);
    }

    private static void recreateDatabase(DBClient client, String database) {
        client.executeSql(null, null, "DROP DATABASE IF EXISTS " + bt(database));
        client.executeSql(null, null, "CREATE DATABASE " + bt(database));
    }

    private static <T extends ShellBaseClient & DBClient> void close(T client, String database, String dropSql) {
        if (client == null) {
            return;
        }
        if (dropSql != null) {
            try {
                client.executeSql(database, null, dropSql);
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
        private final String dialectId;
        private final DBDialect dialect;
        private final String database;
        private final String schema;
        private final Function<String, String> q;
        private final Supplier<ShellDBTreeView> treeView;
        private final BiFunction<DBClient, RichTreeView, Object> targetFactory;

        private Lane(String driverId, String dialectId, DBDialect dialect, String database, String schema,
                     Function<String, String> q, Supplier<ShellDBTreeView> treeView,
                     BiFunction<DBClient, RichTreeView, Object> targetFactory) {
            this.driverId = driverId;
            this.dialectId = dialectId;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.q = q;
            this.treeView = treeView;
            this.targetFactory = targetFactory;
        }

        private String quote() {
            return "mysql".equals(this.dialectId) || "mariadb".equals(this.dialectId) || "oceanbase".equals(this.dialectId) ? "`" : "\"";
        }
    }
}
