package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.kingbase.object.KingbaseTable;
import cn.oyzh.easyshell.trees.kingbase.ShellKingbaseTreeView;
import cn.oyzh.easyshell.trees.kingbase.table.ShellKingbaseTableTreeItem;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.dameng.table.ShellDamengTableTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeView;
import cn.oyzh.easyshell.trees.db2.table.ShellDb2TableTreeItem;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.oceanbase.ShellOceanbaseTreeView;
import cn.oyzh.easyshell.trees.oceanbase.table.ShellOceanbaseTableTreeItem;
import cn.oyzh.easyshell.trees.mariadb.table.ShellMariadbTableTreeItem;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.table.ShellMysqlTableTreeItem;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.oracle.table.ShellOracleTableTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.table.ShellPostgresqlTableTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.trees.sqlserver.table.ShellSqlServerTableTreeItem;
import cn.oyzh.easyshell.util.dameng.ShellDamengColumnUtil;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseColumnUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.easyshell.util.oracle.ShellOracleColumnUtil;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerColumnUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBCloneParam;
import cn.oyzh.fx.db.param.DBRenameParam;
import cn.oyzh.fx.db.table.DBTable;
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
import cn.oyzh.easyshell.opengauss.object.OpenGaussTable;
import cn.oyzh.easyshell.trees.opengauss.ShellOpenGaussTreeView;
import cn.oyzh.easyshell.trees.opengauss.table.ShellOpenGaussTableTreeItem;

/**
 * 组件生命周期矩阵 · 表真库 clone lane（PG / SQLServer / DB2 / Oracle / 达梦）。
 *
 * <p>从真实表对象与树节点出发，重点验证结构克隆不带数据、带数据克隆保真、
 * 克隆表主键仍生效、重命名后数据保持、删除后目录与查询都消失。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TableCloneLiveMatrixTest {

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
    public void postgresqlTableScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_table_live",
                "DROP SCHEMA IF EXISTS easyshell_component_table_live CASCADE",
                "CREATE SCHEMA easyshell_component_table_live");
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("pg-live", DBDialect.POSTGRESQL, ep.database, schema.name, "\"",
                    ShellPostgresqlTreeView::new,
                    (table, tree) -> new ShellPostgresqlTableTreeItem((PostgresqlTable) table, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void openGaussTableScenarios() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_table_live",
                "DROP SCHEMA IF EXISTS easyshell_component_table_live CASCADE",
                "CREATE SCHEMA easyshell_component_table_live");
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("opengauss-live", DBDialect.OPENGAUSS, ep.database, schema.name, "\"",
                    ShellOpenGaussTreeView::new,
                    (table, tree) -> new ShellOpenGaussTableTreeItem((OpenGaussTable) table, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void kingbaseTableScenarios() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_table_live",
                "DROP SCHEMA IF EXISTS easyshell_component_table_live CASCADE",
                "CREATE SCHEMA easyshell_component_table_live");
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("kingbase-live", DBDialect.KINGBASE, ep.database, schema.name, "\"",
                    ShellKingbaseTreeView::new,
                    (table, tree) -> new ShellKingbaseTableTreeItem((KingbaseTable) table, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void sqlServerTableScenarios() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_table_live",
                "DROP SCHEMA IF EXISTS easyshell_component_table_live",
                "CREATE SCHEMA easyshell_component_table_live");
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("sqlserver-live", DBDialect.SQLSERVER, ep.database, schema.name, "\"",
                    ShellSqlServerTreeView::new,
                    (table, tree) -> new ShellSqlServerTableTreeItem((SqlServerTable) table, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void db2TableScenarios() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("EASYSHELL_COMP_TABLE_LIVE",
                "DROP SCHEMA EASYSHELL_COMP_TABLE_LIVE RESTRICT",
                "CREATE SCHEMA EASYSHELL_COMP_TABLE_LIVE");
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("db2-live", DBDialect.DB2, ep.database, schema.name, "\"",
                    ShellDb2TreeView::new,
                    (table, tree) -> new ShellDb2TableTreeItem((Db2Table) table, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void oracleTableScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            Lane lane = new Lane("oracle-live", DBDialect.ORACLE, ep.database, schema, "\"",
                    ShellOracleTreeView::new,
                    (table, tree) -> new ShellOracleTableTreeItem((OracleTable) table, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void mysqlTableScenarios() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 13306, "root", null);
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_table_live";
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("mysql-live", DBDialect.MYSQL, database, null, "`",
                    ShellMysqlTreeView::new,
                    (table, tree) -> new ShellMysqlTableTreeItem((MysqlTable) table, tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void mariadbTableScenarios() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33306, "root", null);
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_table_live";
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("mariadb-live", DBDialect.MARIADB, database, null, "`",
                    ShellMariadbTreeView::new,
                    (table, tree) -> new ShellMariadbTableTreeItem((MariadbTable) table, tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void oceanbaseTableScenarios() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", null);
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_table_live";
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("oceanbase-live", DBDialect.OCEANBASE, database, null, "`",
                    ShellOceanbaseTreeView::new,
                    (table, tree) -> new ShellOceanbaseTableTreeItem((OceanbaseTable) table, tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void damengTableScenarios() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            Lane lane = new Lane("dameng-live", DBDialect.DAMENG, null, schema, "\"",
                    ShellDamengTreeView::new,
                    (table, tree) -> new ShellDamengTableTreeItem((DamengTable) table, tree));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    private static <T extends ShellBaseClient & DBClient> void run(Lane lane, T client) {
        // Oracle 11g 标识符上限 30，夹具名含 _RENAMED/_STRUCT 后缀，必须缩短随机段。
        int suffixLen = lane.dialect == DBDialect.ORACLE ? 4 : 10;
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, suffixLen).toUpperCase(Locale.ROOT);
        String source = "QA_TABLE_SRC_" + suffix;
        String structureClone = source + "_STRUCT";
        String dataClone = source + "_DATA";
        String renamed = source + "_RENAMED";
        CoverageMatrix matrix = new CoverageMatrix();
        DbDriver driver = new SimpleLiveDbDriver(lane.driverId, lane.dialect, client,
                lane.database, lane.schema, lane.quote);
        try {
            ScenarioAssert.check(driver, matrix, "table-fixture", "源表与基线数据可查询", () -> {
                prepareSource(driver, lane, source);
                ScenarioAssert.equals(3L, rowCount(driver, lane, source), "源表行数不正确");
                ScenarioAssert.equals("alpha", nameValue(driver, lane, source, 1), "源表列值不正确");
                ScenarioAssert.equals(99.75, amountValue(driver, lane, source, 1), "源表小数值不正确");
            });

            ScenarioAssert.check(driver, matrix, "table-ui-menu-wiring", "真实表树节点包含设计/重命名/删除/克隆入口", () -> {
                try {
                    DBTable table = selectTable(client, lane, source);
                    assertNotNull("源表不存在，无法构建树节点", table);
                    int menuSize = ComponentTestSupport.runOnFx(() -> {
                        ShellDBTreeView tree = lane.treeView.get();
                        tree.setClient(client);
                        ShellDBTableTreeItem item = lane.treeItem.apply(table, (RichTreeView) tree);
                        return item.getMenuItems().size();
                    });
                    assertTrue("表节点菜单过少: " + menuSize, menuSize >= 5);
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "table-clone-structure", "结构克隆不携带记录", () -> {
                try {
                    client.cloneTable(new DBCloneParam(lane.database, lane.schema, source, structureClone, false));
                    assertNotNull("结构克隆表未回读", selectTable(client, lane, structureClone));
                    ScenarioAssert.equals(0L, rowCount(driver, lane, structureClone), "结构克隆带了记录");
                    driver.execute("INSERT INTO " + qualified(lane,structureClone)
                            + " (" + cols(lane) + ") VALUES (1, 'clone', 1.25)");
                    assertTrue("结构克隆表主键未生效", queryRejected(driver,
                            "INSERT INTO " + qualified(lane,structureClone)
                                    + " (" + cols(lane) + ") VALUES (1, 'dup', 2.5)"));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "table-clone-with-data", "带记录克隆保真", () -> {
                try {
                    client.cloneTable(new DBCloneParam(lane.database, lane.schema, source, dataClone, true));
                    assertNotNull("带数据克隆表未回读", selectTable(client, lane, dataClone));
                    ScenarioAssert.equals(3L, rowCount(driver, lane, dataClone), "克隆表行数不一致");
                    ScenarioAssert.equals("beta", nameValue(driver, lane, dataClone, 2), "克隆表列值不一致");
                    ScenarioAssert.equals(99.75, amountValue(driver, lane, dataClone, 1), "克隆表小数值不一致");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "table-clone-primary-key", "克隆表主键仍生效", () -> {
                assertTrue("克隆表主键未生效", queryRejected(driver,
                        "INSERT INTO " + qualified(lane,dataClone)
                                + " (" + cols(lane) + ") VALUES (1, 'dup', 2.5)"));
            });

            ScenarioAssert.check(driver, matrix, "table-rename", "重命名克隆表后数据保持", () -> {
                try {
                    client.renameTable(new DBRenameParam(lane.database, lane.schema, dataClone, renamed));
                    assertNull("重命名后旧表仍存在", selectTable(client, lane, dataClone));
                    assertNotNull("重命名后新表不存在", selectTable(client, lane, renamed));
                    ScenarioAssert.equals(3L, rowCount(driver, lane, renamed), "重命名后行数变化");
                    ScenarioAssert.equals("gamma", nameValue(driver, lane, renamed, 3), "重命名后列值变化");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "table-drop", "删除克隆表后目录与查询都消失", () -> {
                try {
                    DBTable table = selectTable(client, lane, renamed);
                    assertNotNull("删除前表不存在", table);
                    client.dropTable(table);
                    assertNull("删除后表仍存在", selectTable(client, lane, renamed));
                    assertTrue("删除后表仍可查询", queryRejected(driver,
                            "SELECT COUNT(*) AS \"V\" FROM " + qualified(lane,renamed)));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });
        } finally {
            for (String name : List.of(source, structureClone, dataClone, renamed)) {
                try {
                    client.dropTableIfExists(selectTable(client, lane, name));
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
            System.out.println(matrix.render());
            assertFalse("表克隆真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static void prepareSource(DbDriver driver, Lane lane, String source) {
        String q = lane.quote;
        driver.execute("CREATE TABLE " + qualified(lane, source)
                + " (" + q + "ID" + q + " INT NOT NULL PRIMARY KEY, "
                + q + "NAME" + q + " VARCHAR(60), " + q + "AMT" + q + " DECIMAL(12,2))");
        driver.execute("INSERT INTO " + qualified(lane, source)
                + " (" + q + "ID" + q + ", " + q + "NAME" + q + ", " + q + "AMT" + q
                + ") VALUES (1, 'alpha', 99.75)");
        driver.execute("INSERT INTO " + qualified(lane, source)
                + " (" + q + "ID" + q + ", " + q + "NAME" + q + ", " + q + "AMT" + q
                + ") VALUES (2, 'beta', 10.5)");
        driver.execute("INSERT INTO " + qualified(lane, source)
                + " (" + q + "ID" + q + ", " + q + "NAME" + q + ", " + q + "AMT" + q
                + ") VALUES (3, 'gamma', 0.25)");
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

    private static DBTable selectTable(DBClient client, Lane lane, String name) {
        return client.selectTable(client.tableParam(lane.database, lane.schema, name));
    }

    private static String cols(Lane lane) {
        String q = lane.quote;
        return q + "ID" + q + ", " + q + "NAME" + q + ", " + q + "AMT" + q;
    }

    private static long rowCount(DbDriver driver, Lane lane, String name) {
        String q = lane.quote;
        Object value = scalar(driver, "SELECT COUNT(*) AS " + q + "V" + q + " FROM " + qualified(lane, name));
        return ((Number) value).longValue();
    }

    private static Object nameValue(DbDriver driver, Lane lane, String name, int id) {
        String q = lane.quote;
        return scalar(driver, "SELECT " + q + "NAME" + q + " AS " + q + "V" + q + " FROM " + qualified(lane, name)
                + " WHERE " + q + "ID" + q + " = " + id);
    }

    private static double amountValue(DbDriver driver, Lane lane, String name, int id) {
        String q = lane.quote;
        Object value = scalar(driver, "SELECT " + q + "AMT" + q + " AS " + q + "V" + q + " FROM " + qualified(lane, name)
                + " WHERE " + q + "ID" + q + " = " + id);
        assertTrue("小数值为空", value instanceof Number);
        return ((Number) value).doubleValue();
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
        private final BiFunction<DBTable, RichTreeView, ShellDBTableTreeItem> treeItem;

        private Lane(String driverId, DBDialect dialect, String database, String schema, String quote,
                     Supplier<ShellDBTreeView> treeView,
                     BiFunction<DBTable, RichTreeView, ShellDBTableTreeItem> treeItem) {
            this.driverId = driverId;
            this.dialect = dialect;
            this.database = database;
            this.schema = schema;
            this.quote = quote;
            this.treeView = treeView;
            this.treeItem = treeItem;
        }
    }
}
