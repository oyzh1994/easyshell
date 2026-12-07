package cn.oyzh.easyshell.trees;

import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.easyshell.event.db.ShellDBObjectKind;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseAddedEvent;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseClosedEvent;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseEventUtil;
import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseUpdatedEvent;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaAddedEvent;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaClosedEvent;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaUpdatedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.event.db.table.ShellDBTableDroppedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.database.MysqlDatabase;
import cn.oyzh.easyshell.mysql.function.MysqlFunction;
import cn.oyzh.easyshell.mysql.table.MysqlTable;
import cn.oyzh.easyshell.postgresql.database.PostgresqlDatabase;
import cn.oyzh.easyshell.postgresql.schema.PostgresqlSchema;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.table.ShellMysqlTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.database.ShellPostgresqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.event.EventListener;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.db.DBDialect;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 作用域生命周期事件测试。
 * <p>
 * 库维度与模式维度必须各发自己的事件：数据库节点关闭曾借用模式事件类型，
 * 监听方按 {@code instanceof} 过滤模式节点时会把数据库事件直接丢掉。
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ShellScopeEventTest {

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 关闭数据库节点发数据库事件，且不发模式事件
     *
     * @throws Exception 异常
     */
    @Test
    public void databaseCloseEmitsDatabaseEventOnly() throws Exception {
        Probe probe = new Probe();
        probe.register();
        try {
            ShellMysqlTreeView treeView = new ShellMysqlTreeView();
            MysqlDatabase database = new MysqlDatabase();
            database.setName("scope_db");
            ShellMysqlDatabaseTreeItem databaseItem = new ShellMysqlDatabaseTreeItem(database, treeView);
            treeView.root().addChild(databaseItem);

            databaseItem.closeDB();

            assertTrue("未收到数据库关闭事件", probe.databaseLatch.await(5, TimeUnit.SECONDS));
            assertSame("数据库关闭事件的数据应为数据库节点", databaseItem, probe.databaseData.get(0));
            assertTrue("关闭数据库不应再借用模式关闭事件", probe.schemaData.isEmpty());
        } finally {
            probe.unregister();
        }
    }

    /**
     * 关闭模式节点发模式事件，且不发数据库事件
     *
     * @throws Exception 异常
     */
    @Test
    public void schemaCloseEmitsSchemaEventOnly() throws Exception {
        Probe probe = new Probe();
        probe.register();
        try {
            ShellPostgresqlTreeView treeView = new ShellPostgresqlTreeView();
            PostgresqlDatabase database = new PostgresqlDatabase();
            database.setName("scope_db");
            ShellPostgresqlDatabaseTreeItem databaseItem = new ShellPostgresqlDatabaseTreeItem(database, treeView);
            treeView.root().addChild(databaseItem);
            PostgresqlSchema schema = new PostgresqlSchema();
            schema.setName("scope_sch");
            ShellPostgresqlSchemaTreeItem schemaItem = new ShellPostgresqlSchemaTreeItem(schema, treeView);
            databaseItem.addChild(schemaItem);

            schemaItem.closeDB();

            assertTrue("未收到模式关闭事件", probe.schemaLatch.await(5, TimeUnit.SECONDS));
            assertSame("模式关闭事件的数据应为模式节点", schemaItem, probe.schemaData.get(0));
            assertTrue("关闭模式不应发数据库关闭事件", probe.databaseData.isEmpty());
        } finally {
            probe.unregister();
        }
    }

    /**
     * 数据库新增/更新使用库专有事件，且不借用模式事件
     *
     * @throws Exception 异常
     */
    @Test
    public void databaseAddAndUpdateEmitDatabaseEventsOnly() throws Exception {
        Probe probe = new Probe();
        probe.register();
        try {
            ShellMysqlTreeView treeView = new ShellMysqlTreeView();
            MysqlDatabase database = new MysqlDatabase();
            database.setName("scope_db");

            ShellDBDatabaseEventUtil.databaseAdded(treeView.root(), database);
            ShellDBDatabaseEventUtil.databaseUpdated(treeView.root(), database);

            assertTrue("未收到数据库新增事件", probe.databaseAddedLatch.await(5, TimeUnit.SECONDS));
            assertSame("数据库新增事件的数据应为数据库对象", database, probe.databaseAddedData.get(0));
            assertSame("数据库新增事件应携带连接节点", treeView.root(), probe.databaseAddedConnect.get(0));
            assertTrue("未收到数据库更新事件", probe.databaseUpdatedLatch.await(5, TimeUnit.SECONDS));
            assertSame("数据库更新事件的数据应为数据库对象", database, probe.databaseUpdatedData.get(0));
            assertSame("数据库更新事件应携带连接节点", treeView.root(), probe.databaseUpdatedConnect.get(0));
            assertTrue("库维度事件不应再借用模式新增事件", probe.schemaAddedData.isEmpty());
            assertTrue("库维度事件不应再借用模式更新事件", probe.schemaUpdatedData.isEmpty());
        } finally {
            probe.unregister();
        }
    }

    /**
     * 表删除事件与其它对象删除事件一致，从事件数据沿父链解析作用域节点
     */
    @Test
    public void tableDroppedEventResolvesScopeItem() {
        ShellMysqlTreeView treeView = new ShellMysqlTreeView();
        MysqlDatabase database = new MysqlDatabase();
        database.setName("scope_db");
        ShellMysqlDatabaseTreeItem databaseItem = new ShellMysqlDatabaseTreeItem(database, treeView);
        treeView.root().addChild(databaseItem);
        ShellDBTableGroupTreeItem<ShellMysqlClient> tablesItem = new ShellDBTableGroupTreeItem<ShellMysqlClient>(treeView);
        databaseItem.addChild(tablesItem);
        MysqlTable table = new MysqlTable();
        table.setName("scope_table");
        ShellMysqlTableTreeItem tableItem = new ShellMysqlTableTreeItem(table, treeView);
        tablesItem.addChild(tableItem);

        ShellDBTableDroppedEvent event = new ShellDBTableDroppedEvent();
        event.data(tableItem);

        assertSame("表删除事件应解析到所属库节点", databaseItem, event.getDbItem());
        assertTrue("表删除事件应携带表名", "scope_table".equals(event.tableName()));
    }

    /**
     * 对象新增事件按统一契约派发
     * <p>
     * 新增/结构变更事件以接口声明对象种类与方言，订阅端只写一份处理；
     * 这里验证事件总线确实能按接口参数匹配订阅方法。
     *
     * @throws Exception 异常
     */
    @Test
    public void objectAddedEventsDispatchByContract() throws Exception {
        Probe probe = new Probe();
        probe.register();
        try {
            ShellMysqlTreeView treeView = new ShellMysqlTreeView();
            // 事件方言取自树视图客户端，测试环境需要显式设置
            treeView.setClient(new ShellMysqlClient(new ShellConnect()));
            MysqlDatabase database = new MysqlDatabase();
            database.setName("scope_db");
            ShellMysqlDatabaseTreeItem databaseItem = new ShellMysqlDatabaseTreeItem(database, treeView);
            treeView.root().addChild(databaseItem);

            MysqlTable table = new MysqlTable();
            table.setName("scope_table");
            MysqlFunction function = new MysqlFunction();
            function.setName("scope_function");
            ShellDBTableEventUtil.tableAdded(table, databaseItem);
            ShellDBFunctionEventUtil.functionAdded(function, databaseItem);

            assertTrue("未收到对象新增事件", probe.objectLatch.await(5, TimeUnit.SECONDS));
            assertEquals("对象种类应按事件声明派发",
                    List.of(ShellDBObjectKind.TABLE, ShellDBObjectKind.FUNCTION), probe.objectKinds);
            assertEquals("对象新增事件应携带方言",
                    List.of(DBDialect.MYSQL, DBDialect.MYSQL), probe.objectDialects);
        } finally {
            probe.unregister();
        }
    }

    /**
     * 事件探针
     */
    private static class Probe implements EventListener {

        /**
         * 数据库关闭事件数据
         */
        private final List<Object> databaseData = new CopyOnWriteArrayList<>();

        /**
         * 模式关闭事件数据
         */
        private final List<Object> schemaData = new CopyOnWriteArrayList<>();

        /**
         * 数据库新增事件数据
         */
        private final List<Object> databaseAddedData = new CopyOnWriteArrayList<>();

        /**
         * 数据库新增事件连接节点
         */
        private final List<Object> databaseAddedConnect = new CopyOnWriteArrayList<>();

        /**
         * 数据库更新事件数据
         */
        private final List<Object> databaseUpdatedData = new CopyOnWriteArrayList<>();

        /**
         * 数据库更新事件连接节点
         */
        private final List<Object> databaseUpdatedConnect = new CopyOnWriteArrayList<>();

        /**
         * 模式新增事件数据
         */
        private final List<Object> schemaAddedData = new CopyOnWriteArrayList<>();

        /**
         * 模式更新事件数据
         */
        private final List<Object> schemaUpdatedData = new CopyOnWriteArrayList<>();

        /**
         * 对象新增/变更事件种类
         */
        private final List<ShellDBObjectKind> objectKinds = new CopyOnWriteArrayList<>();

        /**
         * 对象新增/变更事件方言
         */
        private final List<DBDialect> objectDialects = new CopyOnWriteArrayList<>();

        /**
         * 对象新增/变更事件等待闩
         */
        private final CountDownLatch objectLatch = new CountDownLatch(2);

        /**
         * 数据库关闭事件等待闩
         */
        private final CountDownLatch databaseLatch = new CountDownLatch(1);

        /**
         * 模式关闭事件等待闩
         */
        private final CountDownLatch schemaLatch = new CountDownLatch(1);

        /**
         * 数据库新增事件等待闩
         */
        private final CountDownLatch databaseAddedLatch = new CountDownLatch(1);

        /**
         * 数据库更新事件等待闩
         */
        private final CountDownLatch databaseUpdatedLatch = new CountDownLatch(1);

        @EventSubscribe
        public void onObjectChanged(ShellDBObjectChangedEvent event) {
            this.objectKinds.add(event.objectKind());
            this.objectDialects.add(event.getDialect());
            this.objectLatch.countDown();
        }

        @EventSubscribe
        public void onDatabaseClosed(ShellDBDatabaseClosedEvent event) {
            this.databaseData.add(event.data());
            this.databaseLatch.countDown();
        }

        @EventSubscribe
        public void onSchemaClosed(ShellDBSchemaClosedEvent event) {
            this.schemaData.add(event.data());
            this.schemaLatch.countDown();
        }

        @EventSubscribe
        public void onDatabaseAdded(ShellDBDatabaseAddedEvent event) {
            this.databaseAddedData.add(event.data());
            this.databaseAddedConnect.add(event.getConnectItem());
            this.databaseAddedLatch.countDown();
        }

        @EventSubscribe
        public void onDatabaseUpdated(ShellDBDatabaseUpdatedEvent event) {
            this.databaseUpdatedData.add(event.data());
            this.databaseUpdatedConnect.add(event.getConnectItem());
            this.databaseUpdatedLatch.countDown();
        }

        @EventSubscribe
        public void onSchemaAdded(ShellDBSchemaAddedEvent event) {
            this.schemaAddedData.add(event.data());
        }

        @EventSubscribe
        public void onSchemaUpdated(ShellDBSchemaUpdatedEvent event) {
            this.schemaUpdatedData.add(event.data());
        }
    }
}
