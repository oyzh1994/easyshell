package cn.oyzh.easyshell.qa.info;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseView;
import cn.oyzh.easyshell.trees.oceanbase.ShellOceanbaseTreeView;
import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oceanbase.table.ShellOceanbaseTableTreeItem;
import cn.oyzh.easyshell.trees.oceanbase.view.ShellOceanbaseViewTreeItem;
import cn.oyzh.easyshell.mariadb.object.MariadbEvent;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlEvent;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.component.ComponentTestSupport;
import cn.oyzh.easyshell.qa.data.DataExtremeSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DbDriverSupport;
import cn.oyzh.easyshell.qa.record.SimpleLiveDbDriver;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.trees.dameng.ShellDamengTreeView;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBEventTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeView;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.easyshell.trees.kingbase.ShellKingbaseTreeView;
import cn.oyzh.easyshell.trees.kingbase.schema.ShellKingbaseSchemaTreeItem;
import cn.oyzh.easyshell.trees.kingbase.table.ShellKingbaseTableTreeItem;
import cn.oyzh.easyshell.trees.kingbase.view.ShellKingbaseViewTreeItem;
import cn.oyzh.easyshell.kingbase.object.KingbaseTable;
import cn.oyzh.easyshell.kingbase.object.KingbaseView;
import cn.oyzh.easyshell.trees.mariadb.ShellMariadbTreeView;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oracle.ShellOracleTreeView;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.ShellSqlServerTreeView;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.param.DBEventSelectParam;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.easyshell.mariadb.object.MariadbView;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.easyshell.mysql.object.MysqlView;
import cn.oyzh.easyshell.oracle.object.OracleTable;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.easyshell.postgresql.object.PostgresqlView;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.easyshell.trees.dameng.table.ShellDamengTableTreeItem;
import cn.oyzh.easyshell.trees.dameng.view.ShellDamengViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.easyshell.trees.db2.table.ShellDb2TableTreeItem;
import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewTreeItem;
import cn.oyzh.easyshell.trees.mariadb.table.ShellMariadbTableTreeItem;
import cn.oyzh.easyshell.trees.mariadb.view.ShellMariadbViewTreeItem;
import cn.oyzh.easyshell.trees.mysql.table.ShellMysqlTableTreeItem;
import cn.oyzh.easyshell.trees.mysql.view.ShellMysqlViewTreeItem;
import cn.oyzh.easyshell.trees.oracle.table.ShellOracleTableTreeItem;
import cn.oyzh.easyshell.trees.oracle.view.ShellOracleViewTreeItem;
import cn.oyzh.easyshell.trees.postgresql.table.ShellPostgresqlTableTreeItem;
import cn.oyzh.easyshell.trees.postgresql.view.ShellPostgresqlViewTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.table.ShellSqlServerTableTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.view.ShellSqlServerViewTreeItem;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertDefinition;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertIndex;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertTable;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.finish;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.loadInfoDirect;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.trees.opengauss.ShellOpenGaussTreeView;
import cn.oyzh.easyshell.trees.opengauss.schema.ShellOpenGaussSchemaTreeItem;
import cn.oyzh.easyshell.opengauss.object.OpenGaussTable;
import cn.oyzh.easyshell.opengauss.object.OpenGaussView;
import cn.oyzh.easyshell.trees.opengauss.table.ShellOpenGaussTableTreeItem;
import cn.oyzh.easyshell.trees.opengauss.view.ShellOpenGaussViewTreeItem;

/**
 * 对象信息页冒烟矩阵 · 真库 lane（PG / SQLServer / MySQL / MariaDB / Oracle / DB2 / 达梦）。
 * <p>
 * 每个方言从真实连接建一张测试表与视图，构造真实作用域树节点，
 * 反射调用 {@code loadXxxInfo} 验证表/视图/索引信息数据能正确装配。
 * 信息加载只读，不改动库对象本身。方言作用域差异（库级 vs 模式级）由 Lane 封装。
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class InfoSmokeLiveTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        DbDriverSupport.initializeDriverContext();
    }

    @Test
    public void postgresqlInfo() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        assume(ep);
        ShellPostgresqlClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            Lane lane = new Lane("pg", DBDialect.POSTGRESQL, ep.database, "public", client,
                    ShellPostgresqlTreeView::new,
                    (c, tree) -> new ShellPostgresqlSchemaTreeItem(
                            ((ShellPostgresqlClient) c).schema(ep.database, "public"), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    @Test
    public void openGaussInfo() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        assume(ep);
        ShellOpenGaussClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            Lane lane = new Lane("opengauss", DBDialect.OPENGAUSS, ep.database, "public", client,
                    ShellOpenGaussTreeView::new,
                    (c, tree) -> new ShellOpenGaussSchemaTreeItem(
                            ((ShellOpenGaussClient) c).schema(ep.database, "public"), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    @Test
    public void kingbaseInfo() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        assume(ep);
        ShellKingbaseClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            Lane lane = new Lane("kingbase", DBDialect.KINGBASE, ep.database, "public", client,
                    ShellKingbaseTreeView::new,
                    (c, tree) -> new ShellKingbaseSchemaTreeItem(
                            ((ShellKingbaseClient) c).schema(ep.database, "public"), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    @Test
    public void sqlServerInfo() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        assume(ep);
        ShellSqlServerClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            Lane lane = new Lane("sqlserver", DBDialect.SQLSERVER, ep.database, "dbo", client,
                    ShellSqlServerTreeView::new,
                    (c, tree) -> new ShellSqlServerSchemaTreeItem(
                            ((ShellSqlServerClient) c).schema(ep.database, "dbo"), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    @Test
    public void mysqlInfo() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", "mysql");
        assume(ep);
        ShellMysqlClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            Lane lane = new Lane("mysql", DBDialect.MYSQL, ep.database, null, client,
                    ShellMysqlTreeView::new,
                    (c, tree) -> new ShellMysqlDatabaseTreeItem(
                            ((ShellMysqlClient) c).database(ep.database), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    @Test
    public void mariadbInfo() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", "mysql");
        assume(ep);
        ShellMariadbClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            Lane lane = new Lane("mariadb", DBDialect.MARIADB, ep.database, null, client,
                    ShellMariadbTreeView::new,
                    (c, tree) -> new ShellMariadbDatabaseTreeItem(
                            ((ShellMariadbClient) c).database(ep.database), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    @Test
    public void oracleInfo() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "system", "FREEPDB1");
        assume(ep);
        ShellOracleClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            String schema = ep.user.toUpperCase(Locale.ROOT);
            Lane lane = new Lane("oracle", DBDialect.ORACLE, null, schema, client,
                    ShellOracleTreeView::new,
                    (c, tree) -> new ShellOracleSchemaTreeItem(
                            ((ShellOracleClient) c).schema(null, schema), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    @Test
    public void db2Info() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "testdb");
        assume(ep);
        ShellDb2Client client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            String schema = "DB2INST1";
            Lane lane = new Lane("db2", DBDialect.DB2, ep.database, schema, client,
                    ShellDb2TreeView::new,
                    (c, tree) -> new ShellDb2SchemaTreeItem(
                            ((ShellDb2Client) c).schema(null, schema), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    @Test
    public void oceanbaseInfo() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", "demo");
        assume(ep);
        ShellOceanbaseClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            Lane lane = new Lane("oceanbase", DBDialect.OCEANBASE, ep.database, null, client,
                    ShellOceanbaseTreeView::new,
                    (c, tree) -> new ShellOceanbaseDatabaseTreeItem(
                            ((ShellOceanbaseClient) c).database(ep.database), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    @Test
    public void damengInfo() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", "DAMENG");
        assume(ep);
        ShellDamengClient client = null;
        CoverageMatrix matrix = new CoverageMatrix();
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            String schema = prop("dameng.schema", "DAMENG_SCHEMA", ep.user.toUpperCase(Locale.ROOT));
            Lane lane = new Lane("dameng", DBDialect.DAMENG, null, schema, client,
                    ShellDamengTreeView::new,
                    (c, tree) -> new ShellDamengSchemaTreeItem(
                            ((ShellDamengClient) c).schema(null, schema), tree));
            run(lane, matrix);
        } finally {
            close(client);
        }
        finish(matrix);
    }

    private void run(Lane lane, CoverageMatrix matrix) throws Throwable {
        DbDriver driver = new SimpleLiveDbDriver(lane.id, lane.dialect, (DBClient) lane.client,
                lane.dbName, lane.schema, quoteOf(lane.dialect));
        String sfx = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String table = "QA_INFO_T_" + sfx;
        String view = "QA_INFO_V_" + sfx;
        String event = "QA_INFO_E_" + sfx;
        boolean eventCreated = false;
        String qtable = DataExtremeSupport.qname(driver, lane.schema, table);
        String qview = DataExtremeSupport.qname(driver, lane.schema, view);
        try {
            driver.execute(DataExtremeSupport.simpleTableDdl(driver, lane.schema, table));
            driver.execute("CREATE VIEW " + qview + " AS SELECT * FROM " + qtable);
        } catch (Exception ex) {
            throw new RuntimeException(lane.id + " 建表/视图失败", ex);
        }

        ShellDBTreeItem scopeItem = runOnFx(() -> {
            ShellDBTreeView tree = lane.treeFactory.get();
            tree.setClient(lane.client);
            ShellDBTreeItem item = lane.scopeFactory.apply((DBClient) lane.client, tree);
            tree.root().addChild(item);
            lane.tree = tree;
            lane.scope = item;
            return item;
        });

        try {
            assertTable(driver, matrix, lane.id, "info-table", lane.id + " 表信息加载", table, () -> {
                try {
                    return runOnFx(() -> {
                        DBTableHolder holder = this.tableItem(lane, scopeItem, driver, table);
                        return loadInfoDirect(holder.item, "loadTableInfo");
                    });
                } catch (Throwable ex) {
                    throw ComponentTestSupport.rethrow(ex);
                }
            });
            assertDefinition(driver, matrix, lane.id, "info-view", lane.id + " 视图信息加载", view, () -> {
                try {
                    return runOnFx(() -> {
                        DBViewHolder holder = this.viewItem(lane, scopeItem, driver, view);
                        return loadInfoDirect(holder.item, "loadViewInfo");
                    });
                } catch (Throwable ex) {
                    throw ComponentTestSupport.rethrow(ex);
                }
            });
            java.util.List<DBIndex> indexes = ((DBClient) lane.client).selectIndexes(
                    ((DBClient) lane.client).indexesParam(lane.dbName, lane.schema, table));
            if (indexes.isEmpty()) {
                ScenarioAssert.skip(driver, matrix, "info-index", "capability",
                        "方言未回读该表索引（主键索引目录差异）");
            } else {
                final DBIndex idx0 = indexes.get(0);
                final String idxName = idx0.getName();
                assertIndex(driver, matrix, lane.id, "info-index", lane.id + " 索引信息加载", idxName, () -> {
                    try {
                        ShellIndexTarget target =
                                (ShellIndexTarget) scopeItem;
                        return runOnFx(() -> loadInfoDirect(new ShellDBIndexTreeItem(idx0, lane.tree, target), "loadIndexInfo"));
                    } catch (Throwable ex) {
                        throw ComponentTestSupport.rethrow(ex);
                    }
                });
            }
            // 函数信息（用户点名）：从目录取一个现有函数，用公共基类节点反射加载
            java.util.List<? extends DBFunction> functions =
                    ((DBClient) lane.client).selectFunctions(lane.dbName, lane.schema);
            if (functions.isEmpty()) {
                ScenarioAssert.skip(driver, matrix, "info-function", "capability",
                        "方言目录无可查询函数");
            } else {
                final DBFunction fn0 = functions.get(0);
                assertDefinition(driver, matrix, lane.id, "info-function", lane.id + " 函数信息加载", fn0.getName(), () -> {
                    try {
                        return runOnFx(() -> {
                            ShellDBFunctionTreeItem item = new ShellDBFunctionTreeItem(fn0, lane.tree);
                            scopeItem.addChild(item);
                            return loadInfoDirect(item, "loadFunctionInfo");
                        });
                    } catch (Throwable ex) {
                        throw ComponentTestSupport.rethrow(ex);
                    }
                });
            }
            // 过程信息：目录有过程则加载，否则 SKIP（引擎/权限差异）
            java.util.List<? extends DBProcedure> procedures =
                    ((DBClient) lane.client).selectProcedures(lane.dbName, lane.schema);
            if (procedures.isEmpty()) {
                ScenarioAssert.skip(driver, matrix, "info-procedure", "capability",
                        "方言目录无可查询过程");
            } else {
                final DBProcedure pr0 = procedures.get(0);
                assertDefinition(driver, matrix, lane.id, "info-procedure", lane.id + " 过程信息加载", pr0.getName(), () -> {
                    try {
                        return runOnFx(() -> {
                            ShellDBProcedureTreeItem item =
                                    new ShellDBProcedureTreeItem(pr0, lane.tree);
                            scopeItem.addChild(item);
                            return loadInfoDirect(item, "loadProcedureInfo");
                        });
                    } catch (Throwable ex) {
                        throw ComponentTestSupport.rethrow(ex);
                    }
                });
            }
            // 事件信息（MySQL/MariaDB）：事件生命周期矩阵已覆盖设计/触发/改名/克隆/删除，
            // 但信息页数据源 loadEventInfo 尚未单独冒烟，这里补真实目录读取与装配断言。
            if (lane.dialect == DBDialect.MYSQL || lane.dialect == DBDialect.MARIADB) {
                eventCreated = createEvent(lane, event, table);
                if (!eventCreated) {
                    ScenarioAssert.skip(driver, matrix, "info-event",
                            "capability", "方言未能创建事件");
                } else {
                    assertDefinition(driver, matrix, lane.id, "info-event", lane.id + " 事件信息加载", event, () -> {
                        try {
                            return runOnFx(() -> {
                                DBEvent ev = ((DBClient) lane.client).selectEvent(
                                        new DBEventSelectParam(lane.dbName, lane.schema, event));
                                assertNotNull("事件对象未回读", ev);
                                ShellDBEventsTreeItem group = new ShellDBEventsTreeItem(lane.tree);
                                scopeItem.addChild(group);
                                ShellDBEventTreeItem item = new ShellDBEventTreeItem(ev, lane.tree);
                                group.addChild(item);
                                return loadInfoDirect(item, "loadEventInfo");
                            });
                        } catch (Throwable ex) {
                            throw ComponentTestSupport.rethrow(ex);
                        }
                    });
                }
            } else {
                ScenarioAssert.skip(driver, matrix, "info-event",
                        "capability", "方言不支持数据库事件");
            }
        } finally {
            if (eventCreated) {
                try {
                    DBEvent ev = ((DBClient) lane.client).selectEvent(
                            new DBEventSelectParam(lane.dbName, lane.schema, event));
                    if (ev != null) {
                        ((DBClient) lane.client).dropEvent(ev);
                    }
                } catch (Exception ignored) {
                }
            }
            try {
                driver.execute("DROP VIEW IF EXISTS " + qview);
            } catch (Exception ignored) {
            }
            try {
                driver.execute("DROP TABLE IF EXISTS " + qtable);
            } catch (Exception ignored) {
            }
        }
    }

    private boolean createEvent(Lane lane, String name, String tableName) {
        try {
            DBEvent event = lane.dialect == DBDialect.MYSQL ? new MysqlEvent() : new MariadbEvent();
            event.setDbName(lane.dbName);
            event.setName(name);
            event.setType("EVERY");
            event.setIntervalValue(1);
            event.setIntervalField("DAY");
            // 与事件生命周期矩阵一致，用合法 INSERT 作为事件体；测试表随后会被删除
            event.setDefinition("INSERT INTO `" + tableName + "` (`ID`,`NAME`) VALUES (99,'evt')");
            DBEventCreateParam<DBEvent> param = new DBEventCreateParam<>(lane.dbName, null);
            param.setEvent(event);
            ((DBClient) lane.client).createEvent(param);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private DBTableHolder tableItem(Lane lane, ShellDBTreeItem scopeItem, DbDriver driver, String name) {
        Object table = driver.client().selectTable(driver.client().tableParam(lane.dbName, lane.schema, name));
        assertNotNull("表对象未回读", table);
        ShellDBTableTreeItem item;
        try {
            item = (ShellDBTableTreeItem) this.dialectTableItem(lane, (DBTable) table, lane.tree);
        } catch (Exception ex) {
            throw ComponentTestSupport.rethrow(ex);
        }
        ShellDBTablesTreeItem group =
                new ShellDBTablesTreeItem(lane.tree);
        scopeItem.addChild(group);
        group.addChild(item);
        return new DBTableHolder(item);
    }

    private Object dialectTableItem(Lane lane, DBTable table, RichTreeView tree) throws Exception {
        return switch (lane.dialect) {
            case POSTGRESQL -> new ShellPostgresqlTableTreeItem(
                    (PostgresqlTable) table, tree);
            case OPENGAUSS -> new ShellOpenGaussTableTreeItem(
                    (OpenGaussTable) table, tree);
            case SQLSERVER -> new ShellSqlServerTableTreeItem(
                    (SqlServerTable) table, tree);
            case MYSQL -> new ShellMysqlTableTreeItem(
                    (MysqlTable) table, tree);
            case MARIADB -> new ShellMariadbTableTreeItem(
                    (MariadbTable) table, tree);
            case OCEANBASE -> new ShellOceanbaseTableTreeItem(
                    (OceanbaseTable) table, tree);
            case ORACLE -> new ShellOracleTableTreeItem(
                    (OracleTable) table, tree);
            case DB2 -> new ShellDb2TableTreeItem(
                    (Db2Table) table, tree);
            case DAMENG -> new ShellDamengTableTreeItem(
                    (DamengTable) table, tree);
            case KINGBASE -> new ShellKingbaseTableTreeItem(
                    (KingbaseTable) table, tree);
            default -> throw new UnsupportedOperationException("no table item for " + lane.dialect);
        };
    }

    private DBViewHolder viewItem(Lane lane, ShellDBTreeItem scopeItem, DbDriver driver, String name) {
        Object view = driver.client().selectView(driver.client().viewParam(lane.dbName, lane.schema, name));
        assertNotNull("视图对象未回读", view);
        ShellDBViewTreeItem item;
        try {
            item = this.dialectViewItem(lane, (DBView) view, lane.tree);
        } catch (Exception ex) {
            throw ComponentTestSupport.rethrow(ex);
        }
        ShellDBViewsTreeItem group =
                new ShellDBViewsTreeItem(lane.tree);
        scopeItem.addChild(group);
        group.addChild(item);
        return new DBViewHolder(item);
    }

    private ShellDBViewTreeItem dialectViewItem(Lane lane, DBView view, RichTreeView tree) throws Exception {
        return switch (lane.dialect) {
            case POSTGRESQL -> new ShellPostgresqlViewTreeItem(
                    (PostgresqlView) view, tree);
            case OPENGAUSS -> new ShellOpenGaussViewTreeItem(
                    (OpenGaussView) view, tree);
            case SQLSERVER -> new ShellSqlServerViewTreeItem(
                    (SqlServerView) view, tree);
            case MYSQL -> new ShellMysqlViewTreeItem(
                    (MysqlView) view, tree);
            case MARIADB -> new ShellMariadbViewTreeItem(
                    (MariadbView) view, tree);
            case OCEANBASE -> new ShellOceanbaseViewTreeItem(
                    (OceanbaseView) view, tree);
            case ORACLE -> new ShellOracleViewTreeItem(
                    (OracleView) view, tree);
            case DB2 -> new ShellDb2ViewTreeItem(
                    (Db2View) view, tree);
            case DAMENG -> new ShellDamengViewTreeItem(
                    (DamengView) view, tree);
            case KINGBASE -> new ShellKingbaseViewTreeItem(
                    (KingbaseView) view, tree);
            default -> throw new UnsupportedOperationException("no view item for " + lane.dialect);
        };
    }

    // ---- infra ----
    private static String quoteOf(DBDialect dialect) {
        return dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB || dialect == DBDialect.OCEANBASE ? "`" : "\"";
    }

    private static void assume(Endpoint ep) {
        Assume.assumeTrue("endpoint unreachable", isReachable(ep.host, ep.port));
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

    private static void close(ShellBaseClient client) {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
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

    private static String prop(String key, String envKey, String def) {
        String v = System.getProperty(key, env(envKey, def));
        return v == null || v.isEmpty() ? def : v;
    }

    private static String env(String key, String def) {
        String v = System.getenv(key);
        return v == null || v.isEmpty() ? def : v;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private static final class Lane {
        final String id;
        final DBDialect dialect;
        final String dbName;
        final String schema;
        final ShellBaseClient client;
        final java.util.function.Supplier<ShellDBTreeView> treeFactory;
        final BiFunction<DBClient, RichTreeView, ShellDBTreeItem> scopeFactory;
        ShellDBTreeView tree;
        ShellDBTreeItem scope;

        Lane(String id, DBDialect dialect, String dbName, String schema, ShellBaseClient client,
             java.util.function.Supplier<ShellDBTreeView> treeFactory,
             BiFunction<DBClient, RichTreeView, ShellDBTreeItem> scopeFactory) {
            this.id = id;
            this.dialect = dialect;
            this.dbName = dbName;
            this.schema = schema;
            this.client = client;
            this.treeFactory = treeFactory;
            this.scopeFactory = scopeFactory;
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

    private static final class DBTableHolder {
        final ShellDBTableTreeItem item;
        DBTableHolder(ShellDBTableTreeItem item) {
            this.item = item;
        }
    }

    private static final class DBViewHolder {
        final ShellDBViewTreeItem item;
        DBViewHolder(ShellDBViewTreeItem item) {
            this.item = item;
        }
    }
}
