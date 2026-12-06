package cn.oyzh.easyshell.trees;

import cn.oyzh.easyshell.event.db.database.ShellDBDatabaseClosedEvent;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaClosedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableDroppedEvent;
import cn.oyzh.easyshell.mysql.database.MysqlDatabase;
import cn.oyzh.easyshell.mysql.table.MysqlTable;
import cn.oyzh.easyshell.postgresql.database.PostgresqlDatabase;
import cn.oyzh.easyshell.postgresql.schema.PostgresqlSchema;
import cn.oyzh.easyshell.trees.mysql.ShellMysqlTreeView;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mysql.table.ShellMysqlTableTreeItem;
import cn.oyzh.easyshell.trees.mysql.table.ShellMysqlTablesTreeItem;
import cn.oyzh.easyshell.trees.postgresql.ShellPostgresqlTreeView;
import cn.oyzh.easyshell.trees.postgresql.database.ShellPostgresqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.event.EventListener;
import cn.oyzh.event.EventSubscribe;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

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
     * 表删除事件与其它对象删除事件一致，从事件数据沿父链解析作用域节点
     */
    @Test
    public void tableDroppedEventResolvesScopeItem() {
        ShellMysqlTreeView treeView = new ShellMysqlTreeView();
        MysqlDatabase database = new MysqlDatabase();
        database.setName("scope_db");
        ShellMysqlDatabaseTreeItem databaseItem = new ShellMysqlDatabaseTreeItem(database, treeView);
        treeView.root().addChild(databaseItem);
        ShellMysqlTablesTreeItem tablesItem = new ShellMysqlTablesTreeItem(treeView);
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
         * 数据库关闭事件等待闩
         */
        private final CountDownLatch databaseLatch = new CountDownLatch(1);

        /**
         * 模式关闭事件等待闩
         */
        private final CountDownLatch schemaLatch = new CountDownLatch(1);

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
    }
}
