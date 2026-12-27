package cn.oyzh.easyshell.db.trigger;

import cn.oyzh.easyshell.db.ShellTargetTestClient;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerRenamedEvent;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.tabs.db.ShellDBTriggerDesignTabController;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBTriggerTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.i18n.I18nHelper;
import javafx.application.Platform;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengTrigger;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerDesignEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerDroppedEvent;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.object.MariadbTrigger;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlTrigger;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTrigger;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteTrigger;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTrigger;
import cn.oyzh.easyshell.tabs.dameng.ShellDamengTabPane;
import cn.oyzh.easyshell.tabs.h2.ShellH2TabPane;
import cn.oyzh.easyshell.tabs.mariadb.ShellMariadbTabPane;
import cn.oyzh.easyshell.tabs.mysql.ShellMysqlTabPane;
import cn.oyzh.easyshell.tabs.oracle.ShellOracleTabPane;
import cn.oyzh.easyshell.tabs.postgresql.ShellPostgresqlTabPane;
import cn.oyzh.easyshell.tabs.sqlite.ShellSqliteTabPane;
import cn.oyzh.easyshell.tabs.sqlserver.ShellSqlServerTabPane;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * 公共触发器实现测试。
 * <p>
 * 各数据库共用同一套触发器树节点与触发器设计页面，这里校验展示、懒加载数量、页面装载与语句解析。
 *
 * @since 2026-11-28
 *
 * @author oyzh
 */
public class ShellTriggerSharedTest {

    /**
     * 初始化测试环境
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void setUp() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 测试用触发器
     */
    private static class TestTrigger extends DBObject implements DBTrigger {

        private String name;

        private String tableName;

        /**
         * 构造TestTrigger实例
         *
         * @param name 名称
         * @param tableName 表名称
         */
        TestTrigger(String name, String tableName) {
            this.name = name;
            this.tableName = tableName;
        }

        @Override
        public DBDialect getDialect() {
            return DBDialect.MYSQL;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public void setName(String name) {
            this.name = name;
        }

        @Override
        public String getTableName() {
            return tableName;
        }

        @Override
        public void setTableName(String tableName) {
            this.tableName = tableName;
        }
    }

    /**
     * 测试用触发器目标
     */
    private static class TestTarget implements ShellTriggerTarget {

        private final ShellTargetTestClient client;

        TestTarget() {
            this(new ShellTargetTestClient(DBDialect.MYSQL));
        }

        TestTarget(ShellTargetTestClient client) {
            this.client = client;
        }

        @Override
        public DBDialect getDialect() {
            return this.client.getDialect();
        }

        @Override
        public DBClient client() {
            return this.client;
        }

        @Override
        public String connectName() {
            return "local";
        }

        @Override
        public String triggerScope() {
            return "demo";
        }

        @Override
        public List<? extends DBTrigger> selectTriggers() {
            return List.of(new TestTrigger("TRG_NAME", "T_USER"));
        }

        @Override
        public String triggerDefinition(DBTrigger trigger) {
            return "CREATE TRIGGER TRG_NAME AFTER INSERT ON T_USER FOR EACH ROW BEGIN END";
        }

        @Override
        public void executeTriggerSql(List<String> sqlList) {
        }

        @Override
        public boolean existTrigger(String triggerName) {
            return false;
        }

        @Override
        public void dropTrigger(DBTrigger trigger) {
        }

        @Override
        public DBTrigger newTrigger() {
            return new TestTrigger(null, null);
        }

        @Override
        public void reloadTriggers() {
        }
    }

    /**
     * 触发器对象进树时要补齐作用域，否则连接没有默认库、SQL 也拼不出库名
     *
     * @throws Throwable 异常
     */
    @Test
    public void triggerNodeStampsScope() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            // 库级方言：作用域落库名
            TestTrigger trigger = new TestTrigger("TRG_NAME", "T_USER");
            assertNull(trigger.getDbName());
            new ShellDBTriggerTreeItem(trigger, view, new TestTarget());
            assertEquals("demo", trigger.getDbName());
            assertNull(trigger.getSchema());
            // 方言已填好的字段不能被覆盖
            TestTrigger filled = new TestTrigger("TRG_NAME", "T_USER");
            filled.setDbName("other");
            new ShellDBTriggerTreeItem(filled, view, new TestTarget());
            assertEquals("other", filled.getDbName());
            // 模式级方言：作用域落模式名
            TestTrigger schemaTrigger = new TestTrigger("TRG_NAME", "T_USER");
            new ShellDBTriggerTreeItem(schemaTrigger, view, new SchemaTarget());
            assertEquals("demo", schemaTrigger.getSchema());
            assertNull(schemaTrigger.getDbName());
        });
    }

    /**
     * 目录回读不到定义时用对象自带的 DDL 兜底，避免重命名直接报「定义不存在」
     */
    @Test
    public void renameFallsBackToCachedDefinition() {
        TestTarget target = new TestTarget() {
            @Override
            public String triggerDefinition(DBTrigger trigger) {
                return null;
            }
        };
        StringBuilder executed = new StringBuilder();
        ((ShellTargetTestClient) target.client()).sqlExecutor = (database, schema, sqlList) ->
                sqlList.forEach(executed::append);
        TestTrigger trigger = new TestTrigger("TRG_OLD_clone_", "T_USER");
        trigger.setCreateDefinition("CREATE TRIGGER TRG_OLD_clone_ AFTER INSERT ON T_USER FOR EACH ROW BEGIN END");
        target.renameTrigger(trigger, "TRG_NEW");
        assertTrue("未使用对象自带定义完成重命名: " + executed,
                executed.toString().contains("CREATE TRIGGER") && executed.toString().contains("TRG_NEW"));
    }

    /**
     * 测试用触发器目标（模式层级方言）
     */
    private static class SchemaTarget extends TestTarget {

        SchemaTarget() {
            super(new ShellTargetTestClient(DBDialect.ORACLE));
        }
    }

    /**
     * 执行trigger节点Shows表Qualified名称处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void triggerNodeShowsTableQualifiedName() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            ShellTriggerTarget target = new TestTarget();
            // 有表名时展示“表名.触发器名”
            ShellDBTriggerTreeItem item = new ShellDBTriggerTreeItem(new TestTrigger("TRG_NAME", "T_USER"), view, target);
            assertEquals("T_USER.TRG_NAME", item.getValue().name());
            // 无表名时只展示触发器名称
            ShellDBTriggerTreeItem item1 = new ShellDBTriggerTreeItem(new TestTrigger("TRG_NAME", null), view, target);
            assertEquals("TRG_NAME", item1.getValue().name());
            // 空表名同样只展示触发器名称
            ShellDBTriggerTreeItem item2 = new ShellDBTriggerTreeItem(new TestTrigger("TRG_NAME", ""), view, target);
            assertEquals("TRG_NAME", item2.getValue().name());
        });
    }

    /**
     * 执行类型节点KeepsLazy数量处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void typeNodeKeepsLazyCount() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            ShellDBTriggersTreeItem item = new ShellDBTriggersTreeItem(view, new TestTarget());
            // 未加载时不展示数量，也不访问数据库
            assertNull(item.getTriggerSize());
            assertEquals("demo", item.scope());
        });
    }

    /**
     * 执行designTabLoadsDefinitionEditor处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void designTabLoadsWithDefinitionEditor() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/trigger/shellDBTriggerDesignTab.fxml");
                assertNotNull(result.getNode());
                ShellDBTriggerDesignTabController controller =
                        (ShellDBTriggerDesignTabController) result.getController();
                assertNotNull(controller);
                // 只提供一个定义编辑器
                Field field = ShellDBTriggerDesignTabController.class.getDeclaredField("definition");
                field.setAccessible(true);
                assertTrue(field.get(controller) instanceof ShellDBEditor);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("trigger design FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("trigger design FXML load failed", error.get());
        }
    }

    /**
     * 解析Trigger名称AcrossDialects
     */
    @Test
    public void parseTriggerNameAcrossDialects() {
        assertEquals("TRG_A", ShellTriggerHelper.parseTriggerName(
                "CREATE TRIGGER TRG_A AFTER INSERT ON T_A FOR EACH ROW BEGIN END;"));
        assertEquals("TRG_B", ShellTriggerHelper.parseTriggerName(
                "CREATE OR REPLACE TRIGGER \"DEMO\".\"TRG_B\" BEFORE UPDATE ON T_B FOR EACH ROW BEGIN END;"));
        assertEquals("TRG_C", ShellTriggerHelper.parseTriggerName(
                "CREATE DEFINER=`root`@`localhost` TRIGGER `TRG_C` AFTER INSERT ON `t` FOR EACH ROW BEGIN END"));
        assertEquals("TRG_D", ShellTriggerHelper.parseTriggerName(
                "CREATE TEMP TRIGGER IF NOT EXISTS TRG_D AFTER DELETE ON T_D BEGIN END;"));
        assertEquals("TRG_E", ShellTriggerHelper.parseTriggerName(
                "CREATE CONSTRAINT TRIGGER TRG_E AFTER INSERT ON T_E DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION f()"));
        assertEquals("TRG_F", ShellTriggerHelper.parseTriggerName(
                "ALTER TRIGGER [dbo].[TRG_F] ON [dbo].[T_F] AFTER INSERT AS BEGIN END"));
        assertEquals("TRG_G", ShellTriggerHelper.parseTriggerName(
                "CREATE OR REPLACE EDITIONABLE TRIGGER TRG_G AFTER INSERT ON T_G BEGIN END;"));
        assertEquals("TRG_H", ShellTriggerHelper.parseTriggerName(
                "CREATE FORCE TRIGGER \"S\".\"TRG_H\" AFTER INSERT ON T_A AS 'code'"));
        assertNull(ShellTriggerHelper.parseTriggerName("DROP TRIGGER TRG_A"));
        assertNull(ShellTriggerHelper.parseTriggerName(null));
    }

    /**
     * 执行detectTriggerStatements处理
     */
    @Test
    public void detectTriggerStatements() {
        assertTrue(ShellTriggerHelper.isCreateTriggerSql("CREATE TRIGGER TRG_A AFTER INSERT ON T_A BEGIN END"));
        assertTrue(ShellTriggerHelper.isCreateTriggerSql("  create or replace trigger TRG_A after insert on T_A begin end"));
        assertTrue(ShellTriggerHelper.isCreateTriggerSql("ALTER TRIGGER TRG_A ON T_A AFTER INSERT AS BEGIN END"));
        assertTrue(ShellTriggerHelper.isCreateTriggerSql("CREATE FORCE TRIGGER TRG_A AFTER INSERT ON T_A AS 'code'"));
        assertTrue(!ShellTriggerHelper.isCreateTriggerSql("DROP TRIGGER TRG_A"));
        assertTrue(!ShellTriggerHelper.isCreateTriggerSql(null));
        assertTrue(ShellTriggerHelper.isDropTriggerSql("DROP TRIGGER TRG_A"));
        assertTrue(ShellTriggerHelper.isDropTriggerSql("DROP TRIGGER IF EXISTS TRG_A ON T_A"));
        assertTrue(!ShellTriggerHelper.isDropTriggerSql("CREATE TRIGGER TRG_A AFTER INSERT ON T_A BEGIN END"));
        assertTrue(!ShellTriggerHelper.isDropTriggerSql(null));
    }

    /**
     * 替换TriggerStatements
     */
    @Test
    public void replaceTriggerStatements() {
        // OR REPLACE / ALTER 为原地修改，保存时不应先删除原触发器
        assertTrue(ShellTriggerHelper.isReplaceTriggerSql("CREATE OR REPLACE TRIGGER TRG_A AFTER INSERT ON T_A BEGIN END"));
        assertTrue(ShellTriggerHelper.isReplaceTriggerSql("ALTER TRIGGER TRG_A ON T_A AFTER INSERT AS BEGIN END"));
        assertTrue(!ShellTriggerHelper.isReplaceTriggerSql("CREATE TRIGGER TRG_A AFTER INSERT ON T_A BEGIN END"));
        assertTrue(!ShellTriggerHelper.isReplaceTriggerSql("DROP TRIGGER TRG_A"));
        assertTrue(!ShellTriggerHelper.isReplaceTriggerSql(null));
    }

    /**
     * 执行renamedForceTriggerDrops原始值Before创建处理
     */
    @Test
    public void renamedForceTriggerDropsOriginalBeforeCreate() {
        assertTrue(ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "CREATE FORCE TRIGGER TRG_NEW AFTER INSERT ON T_A AS 'code'")));
        assertTrue(!ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "DROP TRIGGER IF EXISTS TRG_OLD",
                "CREATE FORCE TRIGGER TRG_NEW AFTER INSERT ON T_A AS 'code'")));
        assertTrue(!ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "CREATE OR REPLACE TRIGGER TRG_NEW AFTER INSERT ON T_A BEGIN END")));
        assertTrue(!ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "ALTER TRIGGER TRG_NEW ON T_A AFTER INSERT AS BEGIN END")));
    }

    /**
     * 设计页的先删判定只用于同名重建；定义里改名属于新建对象，不走先删后建
     */
    @Test
    public void designTabKeepsOriginalOnDefinitionRename() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/trigger/shellDBTriggerDesignTab.fxml");
                ShellDBTriggerDesignTabController controller =
                        (ShellDBTriggerDesignTabController) result.getController();
                TestTrigger trigger = new TestTrigger("TRG_OLD", "T_USER");
                TestTarget target = new TestTarget() {
                    @Override
                    public boolean existTrigger(String triggerName) {
                        return true;
                    }
                };
                Field triggerField = ShellDBTriggerDesignTabController.class.getDeclaredField("trigger");
                triggerField.setAccessible(true);
                triggerField.set(controller, trigger);
                Field targetField = ShellDBTriggerDesignTabController.class.getDeclaredField("target");
                targetField.setAccessible(true);
                targetField.set(controller, target);
                java.lang.reflect.Method method =
                        ShellDBTriggerDesignTabController.class.getDeclaredMethod("needDropBeforeSave", List.class);
                method.setAccessible(true);
                // 定义里改名：CREATE OR REPLACE 属于新建对象，不删原触发器
                assertFalse((Boolean) method.invoke(controller, (Object) List.of(
                        "CREATE OR REPLACE TRIGGER \"TRG_NEW\" AFTER UPDATE ON T_USER BEGIN END")));
                // 同名：CREATE OR REPLACE 原地替换，不删
                assertFalse((Boolean) method.invoke(controller, (Object) List.of(
                        "CREATE OR REPLACE TRIGGER TRG_OLD AFTER UPDATE ON T_USER BEGIN END")));
                // 同名普通 CREATE：原地重建，仍需先删
                assertTrue((Boolean) method.invoke(controller, (Object) List.of(
                        "CREATE TRIGGER TRG_OLD AFTER UPDATE ON T_USER BEGIN END")));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("design tab drop decision timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("design tab drop decision failed", error.get());
        }
    }

    /**
     * helper 的历史判定保留：改名时 CREATE OR REPLACE 返回需要先删。
     * 设计页已不再用该重载处理改名（改名按新建对象执行），此处仅校验 helper 自身行为不变。
     */
    @Test
    public void renamedReplaceRequiresDropBeforeCreate() {
        // 改名：CREATE OR REPLACE 新建对象，必须先删原触发器
        assertTrue(ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "CREATE OR REPLACE  TRIGGER \"TRG_NEW\" AFTER UPDATE ON T_A BEGIN END"), "TRG_OLD"));
        // 同名：原地替换，不需要删除
        assertFalse(ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "CREATE OR REPLACE TRIGGER TRG_OLD AFTER UPDATE ON T_A BEGIN END"), "TRG_OLD"));
        // 大小写不同视为同名
        assertFalse(ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "CREATE OR REPLACE TRIGGER trg_old AFTER UPDATE ON T_A BEGIN END"), "TRG_OLD"));
        // 显式 DROP 由调用方处理，不重复删除
        assertFalse(ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "DROP TRIGGER TRG_OLD",
                "CREATE OR REPLACE TRIGGER TRG_NEW AFTER UPDATE ON T_A BEGIN END"), "TRG_OLD"));
        // ALTER 不属于先删后建场景
        assertFalse(ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "ALTER TRIGGER TRG_NEW ON T_A AFTER UPDATE AS BEGIN END"), "TRG_OLD"));
        // 普通 CREATE 改名仍需删除
        assertTrue(ShellTriggerHelper.requiresDropBeforeCreate(List.of(
                "CREATE TRIGGER TRG_NEW AFTER UPDATE ON T_A BEGIN END"), "TRG_OLD"));
    }

    /**
     * 执行stripTerminator处理
     */
    @Test
    public void stripTerminator() {
        assertEquals("CREATE TRIGGER TRG_A BEGIN END",
                ShellTriggerHelper.stripTerminator("CREATE TRIGGER TRG_A BEGIN END;"));
        assertEquals("CREATE TRIGGER TRG_A BEGIN END",
                ShellTriggerHelper.stripTerminator("CREATE TRIGGER TRG_A BEGIN END;  "));
        assertEquals("SELECT 1", ShellTriggerHelper.stripTerminator("SELECT 1"));
        assertNull(ShellTriggerHelper.stripTerminator(null));
    }

    /**
     * 执行allTriggerModelsImplementShellTrigger处理
     */
    @Test
    public void allTriggerModelsImplementShellTrigger() {
        List<DBTrigger> triggers = List.of(
                new OracleTrigger(),
                new MysqlTrigger(),
                new MariadbTrigger(),
                new PostgresqlTrigger(),
                new SqlServerTrigger(),
                new DamengTrigger(),
                new SQLiteTrigger()
        );
        for (DBTrigger trigger : triggers) {
            assertTrue(trigger.getClass().getSimpleName(), trigger instanceof DBTrigger);
            trigger.setName("TRG_NAME");
            trigger.setTableName("T_USER");
            assertEquals(trigger.getClass().getSimpleName(), "TRG_NAME", trigger.getName());
            assertEquals(trigger.getClass().getSimpleName(), "T_USER", trigger.getTableName());
        }
    }

    /**
     * 执行allClientsExposeSharedTriggerContracts处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allClientsExposeSharedTriggerContracts() throws NoSuchMethodException {
        // DBClient 提供公共触发器契约，各数据库保留参数重载用于内部精确查询
        List<Class<?>> clients = List.of(
                ShellOracleClient.class,
                ShellMysqlClient.class,
                ShellMariadbClient.class,
                ShellDb2Client.class,
                ShellPostgresqlClient.class,
                ShellSqlServerClient.class,
                ShellDamengClient.class,
                ShellH2Client.class,
                ShellSqliteClient.class
        );
        // DBClient 只保留参数入口，多参数重载已下线
        assertNotNull(DBClient.class.getMethod("selectTriggers", DBTriggerSelectParam.class));
        assertThrows(NoSuchMethodException.class, () ->
                DBClient.class.getMethod("selectTriggers", String.class, String.class, String.class));
        for (Class<?> client : clients) {
            assertNotNull(client.getSimpleName(),
                    client.getDeclaredMethod("selectTriggers", DBTriggerSelectParam.class));
            assertThrows(client.getSimpleName() + " 不应再声明 selectTriggers(database, schema, tableName)",
                    NoSuchMethodException.class, () ->
                            client.getMethod("selectTriggers", String.class, String.class, String.class));
            assertNotNull(client.getSimpleName(),
                    client.getMethod("showCreateTrigger", DBTrigger.class));
            assertThrows(client.getSimpleName() + " 不应再声明 showCreateTrigger(database, schema, name)",
                    NoSuchMethodException.class, () -> client.getDeclaredMethod(
                            "showCreateTrigger", String.class, String.class, String.class));
            assertThrows(client.getSimpleName() + " 不应再声明 selectTriggerDefinition",
                    NoSuchMethodException.class, () ->
                            client.getMethod("selectTriggerDefinition", String.class, String.class, String.class));
            assertNotNull(client.getSimpleName(),
                    client.getMethod("existTrigger", DBTrigger.class));
            assertNotNull(client.getSimpleName(),
                    client.getMethod("dropTrigger", DBTrigger.class));
            assertThrows(client.getSimpleName() + " 不应再声明 dropTrigger(database, schema, name, table)",
                    NoSuchMethodException.class, () -> client.getDeclaredMethod(
                            "dropTrigger", String.class, String.class, String.class, String.class));
            assertNotNull(client.getSimpleName(),
                    client.getMethod("executeTriggerSql", String.class, String.class, List.class));
        }
    }

    /**
     * 执行allSchemaNodesSupportTrigger目标处理
     */
    @Test
    public void allSchemaNodesSupportTriggerTarget() {
        List<Class<?>> nodes = List.of(
                ShellOracleSchemaTreeItem.class,
                ShellMysqlDatabaseTreeItem.class,
                ShellMariadbDatabaseTreeItem.class,
                ShellPostgresqlSchemaTreeItem.class,
                ShellSqlServerSchemaTreeItem.class,
                ShellDamengSchemaTreeItem.class,
                ShellSqliteRootTreeItem.class
        );
        for (Class<?> node : nodes) {
            assertTrue(node.getSimpleName(), ShellTriggerTarget.class.isAssignableFrom(node));
        }
    }

    /**
     * 执行allTabPanesHandleTriggerEvents处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allTabPanesHandleTriggerEvents() throws NoSuchMethodException {
        List<Class<?>> panes = List.of(
                ShellOracleTabPane.class,
                ShellMysqlTabPane.class,
                ShellMariadbTabPane.class,
                ShellPostgresqlTabPane.class,
                ShellSqlServerTabPane.class,
                ShellDamengTabPane.class,
                ShellSqliteTabPane.class
        );
        for (Class<?> pane : panes) {
            assertNotNull(pane.getSimpleName(),
                    pane.getDeclaredMethod("onTriggerDesign",
                            ShellDBTriggerDesignEvent.class));
            assertNotNull(pane.getSimpleName(),
                    pane.getDeclaredMethod("onTriggerDropped",
                            ShellDBTriggerDroppedEvent.class));
        }
    }

    /**
     * 查询Trigger参数Bean
     */
    @Test
    public void selectTriggerParamBean() {
        DBTriggerSelectParam param = new DBTriggerSelectParam("SCOPE", "SCOPE", "TRG_NAME");
        assertEquals("SCOPE", param.getScope());
        assertEquals("TRG_NAME", param.getTriggerName());
        DBTriggerSelectParam all = new DBTriggerSelectParam("SCOPE", "SCOPE", null);
        assertEquals("SCOPE", all.getScope());
        assertNull(all.getTriggerName());
        DBTriggerSelectParam bean = new DBTriggerSelectParam("DB", null, "TRG");
        assertEquals("DB", bean.getScope());
        assertEquals("TRG", bean.getTriggerName());
    }

    /**
     * 在JavaFX线程执行任务并等待完成
     *
     */
    @Test
    public void triggerMenuOrderMatchesFunctionAndView() throws Throwable {
        runOnFx(() -> {
            RichTreeView view = new ShellMysqlTreeView();
            ShellDBTriggerTreeItem item = new ShellDBTriggerTreeItem(
                    new TestTrigger("TRG_OLD", "T_USER"), view, new TestTarget());
            List<MenuItem> items = item.getMenuItems();
            assertEquals(8, items.size());
            assertEquals(ShellI18nHelper.designTrigger(), items.get(0).getText());
            assertEquals(ShellI18nHelper.renameTrigger(), items.get(1).getText());
            assertTrue(items.get(3) instanceof SeparatorMenuItem);
            assertEquals(ShellI18nHelper.cloneTrigger(), items.get(4).getText());
            assertEquals(I18nHelper.triggerInfo(), items.get(5).getText());
            assertTrue(items.get(6) instanceof SeparatorMenuItem);
            assertEquals(I18nHelper.copy(), items.get(7).getText());
        });
    }

    /**
     * 执行allTriggerTargetsSupport重命名Clone处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allTriggerTargetsSupportRenameAndClone() throws NoSuchMethodException {
        List<Class<?>> nodes = List.of(
                ShellOracleSchemaTreeItem.class,
                ShellMysqlDatabaseTreeItem.class,
                ShellMariadbDatabaseTreeItem.class,
                ShellPostgresqlSchemaTreeItem.class,
                ShellSqlServerSchemaTreeItem.class,
                ShellDamengSchemaTreeItem.class,
                ShellSqliteRootTreeItem.class,
                ShellH2SchemaTreeItem.class);
        for (Class<?> node : nodes) {
            assertNotNull(node.getSimpleName(),
                    node.getMethod("renameTrigger", DBTrigger.class, String.class));
            assertNotNull(node.getSimpleName(),
                    node.getMethod("cloneTrigger", DBTrigger.class, String.class));
            assertThrows(node.getSimpleName() + " 不应再声明 renameTrigger(name, newName, table)",
                    NoSuchMethodException.class, () -> node.getMethod(
                            "renameTrigger", String.class, String.class, String.class));
            assertThrows(node.getSimpleName() + " 不应再声明 cloneTrigger(name, newName, table)",
                    NoSuchMethodException.class, () -> node.getMethod(
                            "cloneTrigger", String.class, String.class, String.class));
        }
    }

    /**
     * 执行allTabPanesHandleTriggerRenamed处理
     *
     * @throws NoSuchMethodException 异常
     */
    @Test
    public void allTabPanesHandleTriggerRenamed() throws NoSuchMethodException {
        List<Class<?>> panes = List.of(
                ShellOracleTabPane.class,
                ShellMysqlTabPane.class,
                ShellMariadbTabPane.class,
                ShellPostgresqlTabPane.class,
                ShellSqlServerTabPane.class,
                ShellDamengTabPane.class,
                ShellSqliteTabPane.class,
                ShellH2TabPane.class);
        for (Class<?> pane : panes) {
            assertNotNull(pane.getSimpleName(),
                    pane.getDeclaredMethod("onTriggerRenamed", ShellDBTriggerRenamedEvent.class));
        }
    }

    /**
     * 执行trigger重命名DefinitionKeepsQualifiers处理
     */
    @Test
    public void triggerRenameDefinitionKeepsQualifiers() {
        assertEquals("CREATE TRIGGER TRG_NEW BEFORE INSERT ON T_USER BEGIN END",
                ShellTriggerHelper.renameDefinition(
                        "CREATE TRIGGER TRG_OLD BEFORE INSERT ON T_USER BEGIN END", "TRG_NEW"));
        assertEquals("CREATE OR REPLACE TRIGGER \"S\".\"TRG_NEW\" BEGIN NULL; END;",
                ShellTriggerHelper.renameDefinition(
                        "CREATE OR REPLACE TRIGGER \"S\".\"TRG_OLD\" BEGIN NULL; END;", "TRG_NEW"));
    }

    /**
     * 执行triggerRenamed事件Keeps旧名称处理
     */
    @Test
    public void triggerRenamedEventKeepsOldName() {
        ShellDBTriggerRenamedEvent event = new ShellDBTriggerRenamedEvent();
        TestTrigger trigger = new TestTrigger("TRG_OLD", "T_USER");
        event.data(trigger);
        event.setOldName(trigger.getName());
        event.setNewName("TRG_NEW");
        trigger.setName("TRG_NEW");
        assertEquals("TRG_OLD", event.triggerName());
        assertEquals("TRG_NEW", event.newTriggerName());
    }

    /**
     * 运行OnFx
     *
     * @param task 任务
     * @throws Throwable 异常
     */
    private static void runOnFx(Runnable task) throws Throwable {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> errorRef = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                task.run();
            } catch (Throwable ex) {
                errorRef.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("JavaFX task timed out", latch.await(20, TimeUnit.SECONDS));
        if (errorRef.get() != null) {
            throw errorRef.get();
        }
    }
}
