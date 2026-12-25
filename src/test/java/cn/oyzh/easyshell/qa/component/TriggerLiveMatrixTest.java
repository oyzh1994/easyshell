package cn.oyzh.easyshell.qa.component;

import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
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
import cn.oyzh.easyshell.trees.db.object.ShellDBTriggerTreeItem;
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
import cn.oyzh.fx.db.sql.DBSqlParser;
import cn.oyzh.fx.db.trigger.DBTrigger;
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

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.rethrow;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.scalar;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussColumnUtil;
import cn.oyzh.easyshell.trees.opengauss.ShellOpenGaussTreeView;
import cn.oyzh.easyshell.trees.opengauss.schema.ShellOpenGaussSchemaTreeItem;

/**
 * 组件生命周期矩阵 · 触发器真库 lane（PG / SQLServer / DB2 / Oracle / 达梦 / MySQL / MariaDB）。
 *
 * <p>从真实作用域树节点与触发器树节点出发，覆盖新增、菜单入口、改实际动作、
 * 克隆、重命名、删除。每一步都向基表 INSERT 并用审计表计数验证触发器真正执行。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TriggerLiveMatrixTest {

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
    public void postgresqlTriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("PG", "127.0.0.1", 15432, "postgres", "postgres");
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_trigger_live",
                "DROP SCHEMA IF EXISTS easyshell_component_trigger_live CASCADE",
                "CREATE SCHEMA easyshell_component_trigger_live");
        ShellPostgresqlClient client = null;
        try {
            client = open(ep, ShellPrototype.POSTGRESQL, ShellPostgresqlClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("pg-live", "pg", DBDialect.POSTGRESQL, ep.database, schema.name,
                    TriggerLiveMatrixTest::dq,
                    ShellPostgresqlTreeView::new,
                    (c, tree) -> new ShellPostgresqlSchemaTreeItem(
                            ((ShellPostgresqlClient) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void openGaussTriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("OPENGUASS", "127.0.0.1", 15434, "gaussdb", "gaussdb");
        Assume.assumeTrue("openGauss endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_trigger_live",
                "DROP SCHEMA IF EXISTS easyshell_component_trigger_live CASCADE",
                "CREATE SCHEMA easyshell_component_trigger_live");
        ShellOpenGaussClient client = null;
        try {
            client = open(ep, ShellPrototype.OPENGAUSS, ShellOpenGaussClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("opengauss-live", "opengauss", DBDialect.OPENGAUSS, ep.database, schema.name,
                    TriggerLiveMatrixTest::dq,
                    ShellOpenGaussTreeView::new,
                    (c, tree) -> new ShellOpenGaussSchemaTreeItem(
                            ((ShellOpenGaussClient) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void kingbaseTriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("KINGBASE", "127.0.0.1", 15433, "system", "kingbase");
        Assume.assumeTrue("Kingbase endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_trigger_live",
                "DROP SCHEMA IF EXISTS easyshell_component_trigger_live CASCADE",
                "CREATE SCHEMA easyshell_component_trigger_live");
        ShellKingbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.KINGBASE, ShellKingbaseClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("kingbase-live", "pg", DBDialect.KINGBASE, ep.database, schema.name,
                    TriggerLiveMatrixTest::dq,
                    ShellKingbaseTreeView::new,
                    (c, tree) -> new ShellKingbaseSchemaTreeItem(
                            ((ShellKingbaseClient) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void sqlServerTriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("SQLSERVER", "127.0.0.1", 14333, "sa", "master");
        Assume.assumeTrue("SQLServer endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("easyshell_component_trigger_live",
                "DROP SCHEMA IF EXISTS easyshell_component_trigger_live",
                "CREATE SCHEMA easyshell_component_trigger_live");
        ShellSqlServerClient client = null;
        try {
            client = open(ep, ShellPrototype.SQLSERVER, ShellSqlServerClient::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("sqlserver-live", "sqlserver", DBDialect.SQLSERVER, ep.database, schema.name,
                    TriggerLiveMatrixTest::bq,
                    ShellSqlServerTreeView::new,
                    (c, tree) -> new ShellSqlServerSchemaTreeItem(
                            ((ShellSqlServerClient) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void db2TriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("DB2", "127.0.0.1", 15000, "db2inst1", "TESTDB");
        Assume.assumeTrue("DB2 endpoint is not reachable", isReachable(ep.host, ep.port));
        Schema schema = new Schema("EASYSHELL_COMP_TRG_LIVE",
                "DROP SCHEMA EASYSHELL_COMP_TRG_LIVE RESTRICT",
                "CREATE SCHEMA EASYSHELL_COMP_TRG_LIVE");
        ShellDb2Client client = null;
        try {
            client = open(ep, ShellPrototype.DB2, ShellDb2Client::new);
            recreateSchema(client, ep.database, schema);
            Lane lane = new Lane("db2-live", "db2", DBDialect.DB2, ep.database, schema.name,
                    TriggerLiveMatrixTest::dq,
                    ShellDb2TreeView::new,
                    (c, tree) -> new ShellDb2SchemaTreeItem(
                            ((ShellDb2Client) c).schema(null, schema.name), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, schema.dropSql);
        }
    }

    @Test
    public void oracleTriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("ORACLE", "127.0.0.1", 31521, "SYSTEM", "FREEPDB1");
        Assume.assumeTrue("Oracle endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellOracleClient client = null;
        try {
            client = open(ep, ShellPrototype.ORACLE, ShellOracleClient::new);
            Lane lane = new Lane("oracle-live", "oracle", DBDialect.ORACLE, ep.database, schema,
                    TriggerLiveMatrixTest::dq,
                    ShellOracleTreeView::new,
                    (c, tree) -> new ShellOracleSchemaTreeItem(
                            ((ShellOracleClient) c).schema(null, schema), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void damengTriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("DAMENG", "127.0.0.1", 15237, "SYSDBA", null);
        Assume.assumeTrue("达梦 endpoint is not reachable", isReachable(ep.host, ep.port));
        String schema = ep.user.toUpperCase(Locale.ROOT);
        ShellDamengClient client = null;
        try {
            client = open(ep, ShellPrototype.DAMENG, ShellDamengClient::new);
            Lane lane = new Lane("dameng-live", "dameng", DBDialect.DAMENG, null, schema,
                    TriggerLiveMatrixTest::dq,
                    ShellDamengTreeView::new,
                    (c, tree) -> new ShellDamengSchemaTreeItem(
                            ((ShellDamengClient) c).schema(null, schema), tree));
            run(lane, client);
        } finally {
            close(client, ep.database, null);
        }
    }

    @Test
    public void mysqlTriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("MYSQL", "127.0.0.1", 33306, "root", null);
        Assume.assumeTrue("MySQL endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_trigger_live";
        ShellMysqlClient client = null;
        try {
            client = open(ep, ShellPrototype.MYSQL, ShellMysqlClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("mysql-live", "mysql", DBDialect.MYSQL, database, null,
                    TriggerLiveMatrixTest::bt,
                    ShellMysqlTreeView::new,
                    (c, tree) -> new ShellMysqlDatabaseTreeItem(
                            ((ShellMysqlClient) c).database(database), tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void mariadbTriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("MARIADB", "127.0.0.1", 33307, "root", null);
        Assume.assumeTrue("MariaDB endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_trigger_live";
        ShellMariadbClient client = null;
        try {
            client = open(ep, ShellPrototype.MARIADB, ShellMariadbClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("mariadb-live", "mariadb", DBDialect.MARIADB, database, null,
                    TriggerLiveMatrixTest::bt,
                    ShellMariadbTreeView::new,
                    (c, tree) -> new ShellMariadbDatabaseTreeItem(
                            ((ShellMariadbClient) c).database(database), tree));
            run(lane, client);
        } finally {
            close(client, null, "DROP DATABASE IF EXISTS " + bt(database));
        }
    }

    @Test
    public void oceanbaseTriggerScenarios() throws Throwable {
        Endpoint ep = endpoint("OCEANBASE", "127.0.0.1", 2881, "root@test", null);
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(ep.host, ep.port));
        String database = "easyshell_component_trigger_live";
        ShellOceanbaseClient client = null;
        try {
            client = open(ep, ShellPrototype.OCEANBASE, ShellOceanbaseClient::new);
            recreateDatabase(client, database);
            Lane lane = new Lane("oceanbase-live", "oceanbase", DBDialect.OCEANBASE, database, null,
                    TriggerLiveMatrixTest::bt,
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
        String base = "QA_COMP_TRG_TBL_" + suffix;
        String audit = "QA_COMP_TRG_AUD_" + suffix;
        String source = "QA_COMP_TRG_OBJ_" + suffix;
        String clone = source + "_CLONE";
        String renamed = source + "_RENAMED";
        String fnV1 = "QA_COMP_TRG_FN_V1_" + suffix;
        String fnV2 = "QA_COMP_TRG_FN_V2_" + suffix;
        CoverageMatrix matrix = new CoverageMatrix();
        DbDriver driver = new SimpleLiveDbDriver(lane.driverId, lane.dialect, client,
                lane.database, lane.schema, lane.quote());
        try {
            driver.execute("CREATE TABLE " + tableRef(lane, base) + " ("
                    + lane.q.apply("ID") + " INT NOT NULL PRIMARY KEY, "
                    + lane.q.apply("NAME") + " VARCHAR(60))");
            driver.execute("CREATE TABLE " + tableRef(lane, audit) + " ("
                    + lane.q.apply("V") + " VARCHAR(60))");
            if ("pg".equals(lane.dialectId) || "opengauss".equals(lane.dialectId)) {
                createPgFunctions(client, lane, fnV1, fnV2, audit);
            }

            ShellDBTreeView tree = runOnFx(() -> {
                ShellDBTreeView view = lane.treeView.get();
                view.setClient(client);
                return view;
            });
            ShellTriggerTarget target = (ShellTriggerTarget) runOnFx(() -> lane.targetFactory.apply(client, tree));

            ScenarioAssert.check(driver, matrix, "trigger-create-and-fire", "定义落库且触发动作真实执行", () -> {
                try {
                    executeTrigger(target, lane,
                            triggerDefinition(lane, base, audit, source, "v1", fnV1));
                    DBTrigger trigger = findTrigger(target, source);
                    assertNotNull("新建触发器未回读", trigger);
                    driver.execute(insertBase(lane, base, 1));
                    ScenarioAssert.equals(1L, auditCount(driver, lane, audit, "v1"), "触发器未写入审计表");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "trigger-ui-menu-wiring", "真实触发器树节点包含设计/重命名/删除/克隆入口", () -> {
                try {
                    DBTrigger trigger = findTrigger(target, source);
                    assertNotNull("触发器不存在，无法构建树节点", trigger);
                    int menuSize = runOnFx(() -> {
                        ShellDBTriggerTreeItem item = new ShellDBTriggerTreeItem(trigger, tree, target);
                        return item.getMenuItems().size();
                    });
                    assertTrue("触发器节点菜单过少: " + menuSize, menuSize >= 4);
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "trigger-alter-content", "重建触发器后实际动作变化", () -> {
                try {
                    DBTrigger before = findTrigger(target, source);
                    assertNotNull("改触发器前不存在", before);
                    client.rebuildTrigger(before, source,
                            triggerDefinition(lane, base, audit, source, "v2", fnV2));
                    DBTrigger after = findTrigger(target, source);
                    assertNotNull("重建后触发器消失", after);
                    String definition = target.triggerDefinition(after);
                    assertTrue("重建后定义未变化: " + definition,
                            definition.toLowerCase(Locale.ROOT).contains("v2"));
                    driver.execute(insertBase(lane, base, 2));
                    ScenarioAssert.equals(1L, auditCount(driver, lane, audit, "v2"), "重建后动作未生效");
                    ScenarioAssert.equals(1L, auditCount(driver, lane, audit, "v1"), "旧动作仍在生效");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "trigger-invalid-definition-keeps-old", "错误定义被拒绝且旧触发器仍生效", () -> {
                try {
                    DBTrigger before = findTrigger(target, source);
                    assertNotNull("改触发器前不存在", before);
                    // 触发器体引用尚未存在的表在部分方言允许延迟解析；
                    // 挂到不存在的基础表则在所有方言 CREATE TRIGGER 时必然失败。
                    String missingBase = base + "_MISSING";
                    String invalidDefinition = triggerDefinition(lane, missingBase, audit, source, "v3", fnV2);
                    boolean rejected = false;
                    try {
                        client.rebuildTrigger(before, source, invalidDefinition);
                    } catch (Throwable expected) {
                        rejected = true;
                    }
                    assertTrue("错误触发器定义不应保存成功", rejected);
                    DBTrigger after = findTrigger(target, source);
                    assertNotNull("错误定义后旧触发器丢失", after);
                    long beforeCount = auditCount(driver, lane, audit, "v2");
                    driver.execute(insertBase(lane, base, 6));
                    ScenarioAssert.equals(beforeCount + 1, auditCount(driver, lane, audit, "v2"),
                            "错误定义后旧触发器停止工作");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "trigger-retry-valid-definition", "错误定义后仍可正常重建触发器", () -> {
                try {
                    DBTrigger before = findTrigger(target, source);
                    assertNotNull("重试重建前触发器不存在", before);
                    client.rebuildTrigger(before, source,
                            triggerDefinition(lane, base, audit, source, "v2", fnV2));
                    DBTrigger after = findTrigger(target, source);
                    assertNotNull("重试重建后触发器丢失", after);
                    long beforeCount = auditCount(driver, lane, audit, "v2");
                    driver.execute(insertBase(lane, base, 7));
                    ScenarioAssert.equals(beforeCount + 1, auditCount(driver, lane, audit, "v2"),
                            "重试重建后触发器未生效");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "trigger-clone", "克隆触发器后两个副本同时生效", () -> {
                try {
                    DBTrigger sourceTrigger = findTrigger(target, source);
                    assertNotNull("克隆前源触发器不存在", sourceTrigger);
                    long before = auditCount(driver, lane, audit, "v2");
                    target.cloneTrigger(sourceTrigger, clone);
                    DBTrigger cloned = findTrigger(target, clone);
                    assertNotNull("克隆触发器未回读", cloned);
                    driver.execute(insertBase(lane, base, 3));
                    ScenarioAssert.equals(before + 2, auditCount(driver, lane, audit, "v2"),
                            "克隆触发器未同时执行");
                    // 清理克隆，确保后续只观察源触发器的重命名与删除
                    target.dropTrigger(cloned);
                    assertNull("克隆触发器删除失败", findTrigger(target, clone));
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "trigger-rename", "重命名触发器后旧名消失且动作保持", () -> {
                try {
                    DBTrigger trigger = findTrigger(target, source);
                    assertNotNull("重命名前源触发器不存在", trigger);
                    long before = auditCount(driver, lane, audit, "v2");
                    target.renameTrigger(trigger, renamed);
                    assertNull("重命名后旧触发器仍存在", findTrigger(target, source));
                    assertNotNull("重命名后新触发器不存在", findTrigger(target, renamed));
                    driver.execute(insertBase(lane, base, 4));
                    ScenarioAssert.equals(before + 1, auditCount(driver, lane, audit, "v2"),
                            "重命名后动作未保持");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });

            ScenarioAssert.check(driver, matrix, "trigger-drop", "删除触发器后目录消失且动作停止", () -> {
                try {
                    DBTrigger trigger = findTrigger(target, renamed);
                    assertNotNull("删除前触发器不存在", trigger);
                    long before = auditCount(driver, lane, audit, "v2");
                    target.dropTrigger(trigger);
                    assertNull("删除后触发器仍存在", findTrigger(target, renamed));
                    driver.execute(insertBase(lane, base, 5));
                    ScenarioAssert.equals(before, auditCount(driver, lane, audit, "v2"),
                            "删除后触发器仍在动作");
                } catch (Throwable ex) {
                    throw rethrow(ex);
                }
            });
        } finally {
            for (String name : List.of(source, clone, renamed)) {
                try {
                    client.dropTriggerIfExists(client.trigger(lane.database, lane.schema, name));
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论
                }
            }
            if ("pg".equals(lane.dialectId) || "opengauss".equals(lane.dialectId)) {
                for (String fn : List.of(fnV1, fnV2)) {
                    try {
                        client.executeSql(lane.database, lane.schema,
                                "DROP FUNCTION IF EXISTS " + lane.q.apply(lane.schema) + "."
                                        + lane.q.apply(fn) + "()");
                    } catch (Exception ignored) {
                        // 清理失败不掩盖测试结论
                    }
                }
            }
            try {
                client.dropTableIfExists(client.table(lane.database, lane.schema, audit));
                client.dropTableIfExists(client.table(lane.database, lane.schema, base));
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
            System.out.println(matrix.render());
            assertFalse("触发器真库矩阵存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        }
    }

    private static void createPgFunctions(DBClient client, Lane lane, String fnV1, String fnV2, String audit) {
        client.executeSql(lane.database, lane.schema, pgFunction(lane, fnV1, audit, "v1"));
        client.executeSql(lane.database, lane.schema, pgFunction(lane, fnV2, audit, "v2"));
    }

    private static String pgFunction(Lane lane, String function, String audit, String value) {
        return "CREATE FUNCTION " + lane.q.apply(lane.schema) + "." + lane.q.apply(function)
                + "() RETURNS trigger AS $$ BEGIN INSERT INTO " + tableRef(lane, audit)
                + " (" + lane.q.apply("V") + ") VALUES ('" + value + "'); RETURN NEW; END; $$ LANGUAGE plpgsql";
    }

    private static void executeTrigger(ShellTriggerTarget target, Lane lane, String definition) {
        List<String> sqlList = DBSqlParser.getParser(definition, lane.dialect).parseSql().stream()
                .filter(sql -> sql != null && !sql.isBlank()).toList();
        target.executeTriggerSql(sqlList);
    }

    private static DBTrigger findTrigger(ShellTriggerTarget target, String name) {
        return target.selectTriggers().stream()
                .filter(trigger -> name.equalsIgnoreCase(trigger.getName()))
                .findFirst()
                .map(trigger -> {
                    // selectTriggers 只回填名称与所属表；定义查询/删除/改名都需要库与模式。
                    target.applyTriggerScope(trigger);
                    return trigger;
                })
                .orElse(null);
    }

    private static String triggerDefinition(Lane lane, String base, String audit,
                                            String name, String value, String pgFunction) {
        String trigger = lane.q.apply(name);
        String table = tableRef(lane, base);
        String auditRef = tableRef(lane, audit);
        String column = lane.q.apply("V");
        return switch (lane.dialectId) {
            case "pg" -> "CREATE TRIGGER " + trigger + " AFTER INSERT ON " + table
                    + " FOR EACH ROW EXECUTE FUNCTION " + lane.q.apply(lane.schema) + "."
                    + lane.q.apply(pgFunction) + "()";
            case "opengauss" -> "CREATE TRIGGER " + trigger + " AFTER INSERT ON " + table
                    + " FOR EACH ROW EXECUTE PROCEDURE " + lane.q.apply(lane.schema) + "."
                    + lane.q.apply(pgFunction) + "()";
            case "sqlserver" -> "CREATE TRIGGER " + lane.q.apply(lane.schema) + "." + trigger
                    + " ON " + table + " AFTER INSERT AS BEGIN INSERT INTO " + auditRef
                    + " (" + column + ") VALUES ('" + value + "'); END";
            case "db2" -> "CREATE TRIGGER " + lane.q.apply(lane.schema) + "." + trigger
                    + " AFTER INSERT ON " + table + " REFERENCING NEW AS N FOR EACH ROW MODE DB2SQL"
                    + " BEGIN ATOMIC INSERT INTO " + auditRef + " (" + column + ") VALUES ('" + value + "'); END";
            case "oracle", "dameng" -> "CREATE TRIGGER " + lane.q.apply(lane.schema) + "." + trigger
                    + " AFTER INSERT ON " + table + " FOR EACH ROW BEGIN INSERT INTO " + auditRef
                    + " (" + column + ") VALUES ('" + value + "'); END;";
            default -> "CREATE TRIGGER " + trigger + " AFTER INSERT ON " + table
                    + " FOR EACH ROW INSERT INTO " + auditRef + " (" + column + ") VALUES ('" + value + "')";
        };
    }

    private static String insertBase(Lane lane, String base, int id) {
        return "INSERT INTO " + tableRef(lane, base)
                + " (" + lane.q.apply("ID") + ", " + lane.q.apply("NAME") + ") VALUES ("
                + id + ", 'row" + id + "')";
    }

    private static long auditCount(DbDriver driver, Lane lane, String audit, String value) {
        Object result = scalar(driver, "SELECT COUNT(*) AS \"V\" FROM " + tableRef(lane, audit)
                + " WHERE " + lane.q.apply("V") + "='" + value + "'");
        return ((Number) result).longValue();
    }

    private static String tableRef(Lane lane, String table) {
        String scope = "mysql".equals(lane.dialectId) || "mariadb".equals(lane.dialectId) || "oceanbase".equals(lane.dialectId)
                ? lane.database : lane.schema;
        return lane.q.apply(scope) + "." + lane.q.apply(table);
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
