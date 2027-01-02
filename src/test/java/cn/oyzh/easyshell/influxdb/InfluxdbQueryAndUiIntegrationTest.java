package cn.oyzh.easyshell.influxdb;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.influxdb.object.InfluxdbRecord;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryResult;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryUtil;
import cn.oyzh.easyshell.terminal.influxdb.ShellInfluxdbTerminalPane;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.influxdb.ShellInfluxdbTreeView;
import cn.oyzh.easyshell.trees.influxdb.database.ShellInfluxdbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.influxdb.root.ShellInfluxdbRootTreeItem;
import cn.oyzh.easyshell.trees.influxdb.table.ShellInfluxdbTableTreeItem;
import cn.oyzh.easyshell.trees.influxdb.terminal.ShellInfluxdbTerminalTreeItem;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.plus.gui.svg.glyph.database.InfluxDBSVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.application.Platform;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * InfluxDB 查询补全索引、数据库树、记录页、查询目标与终端目标真库集成测试。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class InfluxdbQueryAndUiIntegrationTest {

    private static final String HOST = property("influxdb.host", "INFLUXDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("influxdb.port", "INFLUXDB_PORT", "18086"));
    private static final String USER = property("influxdb.user", "INFLUXDB_USER", "admin");
    private static final String PASSWORD = property("influxdb.password", "INFLUXDB_PASSWORD", "");
    private static final String DATABASE = property("influxdb.ui.database", "INFLUXDB_UI_DATABASE", "infl_ui_db");
    private static final String TABLE = "infl_ui_table";

    private static ShellInfluxdbClient client;
    private static ShellConnect connect;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("InfluxDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellInfluxdbColumnUtil.init();
        connect = new ShellConnect();
        connect.setId("influxdb-ui-it");
        connect.setName("influxdb-ui-it");
        connect.setOsType(ShellPrototype.INFLUXDB);
        connect.setType(ShellPrototype.INFLUXDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellInfluxdbClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        if (!client.existDatabase(DATABASE)) {
            client.createDatabase(new InfluxdbDatabase(DATABASE));
        }
        resetTableFixture();
    }

    @AfterClass
    public static void tearDown() {
        try {
            ShellInfluxdbQueryUtil.release(client);
        } catch (Exception ignored) {
        }
        if (client != null) {
            try {
                if (client.existDatabase(DATABASE)) {
                    client.dropDatabase(DATABASE);
                }
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    @Before
    public void resetFixture() throws Exception {
        resetTableFixture();
    }

    private static void resetTableFixture() throws Exception {
        if (client.existTable(client.table(DATABASE, null, TABLE))) {
            client.dropTable(client.table(DATABASE, null, TABLE));
        }
        client.insertBatch(DATABASE, null, List.of(
                TABLE + ",host=srv1,region=cn usage=10.5,cores=4i 1700000001000000000",
                TABLE + ",host=srv2,region=cn usage=20.5,cores=8i 1700000002000000000"), false);
    }

    @Test
    public void queryIndexLifecycle() throws Exception {
        ShellInfluxdbQueryUtil.release(client);
        String connectId = client.iid();
        assertNotNull(connectId);
        assertTrue(ShellInfluxdbQueryUtil.getDatabases(connectId).isEmpty());
        assertTrue(ShellInfluxdbQueryUtil.getTables(connectId).isEmpty());
        assertTrue(ShellInfluxdbQueryUtil.getViews(connectId).isEmpty());

        ShellInfluxdbQueryUtil.activateIndex(client, DATABASE);
        awaitCondition(() -> ShellInfluxdbQueryUtil.getDatabases(connectId).contains(DATABASE),
                "补全索引应加载数据库列表: " + ShellInfluxdbQueryUtil.getDatabases(connectId));
        awaitCondition(() -> ShellInfluxdbQueryUtil.getTables(connectId).contains(TABLE),
                "补全索引应加载当前库 measurement: " + ShellInfluxdbQueryUtil.getTables(connectId));
        assertFalse(ShellInfluxdbQueryUtil.getDatabases(connectId).contains("_internal"));
        assertTrue(ShellInfluxdbQueryUtil.getViews(connectId).isEmpty());

        String extra = "infl_ui_extra";
        try {
            client.insertBatch(DATABASE, null, List.of(
                    extra + ",host=a usage=1.0 1700000010000000000"), false);
            ShellInfluxdbQueryUtil.refreshIndex(client, DATABASE);
            awaitCondition(() -> ShellInfluxdbQueryUtil.getTables(connectId).contains(extra),
                    "refreshIndex 后应看到新 measurement: " + ShellInfluxdbQueryUtil.getTables(connectId));
        } finally {
            if (client.existTable(client.table(DATABASE, null, extra))) {
                client.dropTable(client.table(DATABASE, null, extra));
            }
        }

        ShellInfluxdbQueryUtil.release(client);
        assertTrue(ShellInfluxdbQueryUtil.getDatabases(connectId).isEmpty());
        assertTrue(ShellInfluxdbQueryUtil.getTables(connectId).isEmpty());
        ShellInfluxdbQueryUtil.activateIndex(client, DATABASE);
        awaitCondition(() -> ShellInfluxdbQueryUtil.getTables(connectId).contains(TABLE),
                "重新激活后应恢复补全索引");
    }

    @Test
    public void treeRecordPageAndQueryTarget() throws Throwable {
        final AtomicReference<ShellInfluxdbTreeView> treeRef = new AtomicReference<>();
        final AtomicReference<ShellInfluxdbDatabaseTreeItem> dbRef = new AtomicReference<>();
        this.runFx(() -> {
            ShellInfluxdbTreeView treeView = new ShellInfluxdbTreeView();
            treeView.setClient(client);
            treeRef.set(treeView);
            ShellInfluxdbRootTreeItem root = treeView.root();
            assertTrue(root.getValue().graphic() instanceof InfluxDBSVGGlyph);
            root.loadChild();
            List<String> databases = new ArrayList<>();
            for (Object child : root.getChildren()) {
                ShellInfluxdbDatabaseTreeItem item = (ShellInfluxdbDatabaseTreeItem) child;
                databases.add(item.dbName());
                if (DATABASE.equals(item.dbName())) {
                    dbRef.set(item);
                }
            }
            assertTrue(databases.contains(DATABASE));
            assertFalse(databases.contains("_internal"));
            assertNotNull("树中应存在测试数据库节点", dbRef.get());
            // 数据库节点异步加载分组：在 FX 线程触发，等待加载完成后再断言
            dbRef.get().loadChild();
        });
        awaitCondition(() -> dbRef.get() != null && dbRef.get().getChildren().size() == 3,
                "数据库节点应加载表/查询/终端三个分组");
        this.runFx(() -> {
            ShellInfluxdbDatabaseTreeItem dbItem = dbRef.get();
            assertEquals(3, dbItem.getChildren().size());
            assertTrue(dbItem.getChildren().get(0) instanceof ShellDBTablesTreeItem);
            assertTrue(dbItem.getChildren().get(1) instanceof ShellDBQueriesTreeItem);
            assertTrue(dbItem.getChildren().get(2) instanceof ShellInfluxdbTerminalTreeItem);
            for (Object child : dbItem.getChildren()) {
                assertFalse(child instanceof ShellDBViewsTreeItem);
            }

            ShellDBTablesTreeItem<?> tableGroup = (ShellDBTablesTreeItem<?>) dbItem.getChildren().get(0);
            tableGroup.loadChildSync();
            List<String> tableGroupMenuTexts = tableGroup.getMenuItems().stream().map(MenuItem::getText).toList();
            assertTrue("表分组应统一提供新增表入口: " + tableGroupMenuTexts, tableGroupMenuTexts.contains(I18nHelper.addTable()));
            ShellInfluxdbTableTreeItem tableItem = tableGroup.unfilteredChildren().stream()
                    .filter(item -> item instanceof ShellInfluxdbTableTreeItem)
                    .map(item -> (ShellInfluxdbTableTreeItem) item)
                    .filter(item -> TABLE.equals(item.tableName()))
                    .findFirst().orElse(null);
            assertNotNull("树中应存在 measurement 节点", tableItem);
            List<MenuItem> tableMenu = tableItem.getMenuItems();
            assertTrue("measurement 菜单项应与其他数据库对齐: " + tableMenu.size(), tableMenu.size() >= 10);
            List<String> menuTexts = tableMenu.stream().map(MenuItem::getText).toList();
            assertTrue("应包含清空表: " + menuTexts, menuTexts.contains(I18nHelper.clearTable()));
            assertTrue("应包含截断表: " + menuTexts, menuTexts.contains(I18nHelper.truncateTable()));
            assertTrue("应包含设计表入口（保存时再提示不支持）: " + menuTexts, menuTexts.contains(I18nHelper.designTable()));
            assertTrue("应包含复制对象菜单: " + menuTexts, menuTexts.contains(I18nHelper.copy()));
            Menu cloneMenu = tableMenu.stream()
                    .filter(item -> item instanceof Menu)
                    .map(item -> (Menu) item)
                    .filter(item -> I18nHelper.cloneTable().equals(item.getText()))
                    .findFirst().orElse(null);
            assertNotNull("应包含克隆表菜单", cloneMenu);
            assertEquals("InfluxDB 仅支持含数据克隆，不应提供仅结构克隆", 1, cloneMenu.getItems().size());
            assertEquals(I18nHelper.data(), cloneMenu.getItems().getFirst().getText());

            // 记录页：分页查询、新增、更新、删除
            List<? extends DBColumn> columns = tableItem.columns();
            assertEquals(5, columns.size());
            Paging<? extends DBRecord> page = tableItem.recordPage(0, 10, List.of(), columns);
            assertEquals(2L, page.count());
            long insertTime = 1700000090000000000L;
            DBRecordData insertData = new DBRecordData();
            for (DBColumn column : columns) {
                switch (column.getName()) {
                    case "time" -> insertData.put(column, new Timestamp(insertTime / 1_000_000L));
                    case "host" -> insertData.put(column, "srv3");
                    case "region" -> insertData.put(column, "us");
                    case "usage" -> insertData.put(column, 30.5);
                    case "cores" -> insertData.put(column, 16L);
                    default -> {
                    }
                }
            }
            assertEquals(1L, tableItem.insertRecord(insertData));
            assertEquals(3L, tableItem.recordPage(0, 10, List.of(), columns).count());

            Paging<? extends DBRecord> current = tableItem.recordPage(0, 10, List.of(), columns);
            DBRecord added = current.dataList().stream()
                    .filter(record -> "srv3".equalsIgnoreCase(String.valueOf(record.getValue("host"))))
                    .findFirst().orElseThrow();
            DBRecordData changed = new DBRecordData();
            DBRecordData original = new DBRecordData();
            for (DBColumn column : columns) {
                Object value = added.getValue(column.getName());
                original.put(column, value);
                if ("usage".equals(column.getName())) {
                    changed.put(column, 33.5);
                }
            }
            assertEquals(1, tableItem.updateRecord(changed, original));
            DBQueryResult updated = client.executeSingleSql(DATABASE, null,
                    "SELECT \"usage\" FROM \"" + TABLE + "\" WHERE \"host\" = 'srv3'");
            assertEquals(33.5, ((Number) updated.getRecords().getFirst().getValue("usage")).doubleValue(), 0.001);

            DBRecordData deleteOriginal = new DBRecordData();
            for (DBColumn column : columns) {
                deleteOriginal.put(column, added.getValue(column.getName()));
            }
            assertEquals(1, tableItem.deleteRecord(deleteOriginal));
            assertEquals(2L, tableItem.recordPage(0, 10, List.of(), columns).count());
            assertTrue(ShellInfluxdbColumnUtil.isTagType("TAG"));
            assertTrue(ShellRecordTargets.of(tableItem) != null);

            // 查询目标
            ShellQueryTarget queryTarget = ShellQueryTargets.of(dbItem);
            assertNotNull("数据库节点应创建查询目标", queryTarget);
            assertEquals(DBDialect.INFLUXDB, queryTarget.getDialect());
            assertEquals(DATABASE, queryTarget.scope());
            Field exportOp = queryTarget.getClass().getDeclaredField("exportOp");
            exportOp.setAccessible(true);
            assertNotNull("InfluxDB 查询目标必须绑定导出操作", exportOp.get(queryTarget));
            ShellInfluxdbQueryResult result = (ShellInfluxdbQueryResult) queryTarget.executeSingleSql(
                    "SELECT * FROM \"" + TABLE + "\" ORDER BY time ASC");
            assertTrue(result.isSuccess());
            assertTrue("完整字段单表查询结果应可更新", result.isUpdatable());
            assertTrue(result.isFullColumn());
            assertEquals(TABLE, result.getUpdatableTable());
            assertEquals(2, result.getRecords().size());

            // 查询结果内更新字段
            InfluxdbRecord record = (InfluxdbRecord) result.getRecords().stream()
                    .filter(item -> "srv1".equalsIgnoreCase(String.valueOf(item.getValue("host"))))
                    .findFirst().orElseThrow();
            record.putValue("usage", 11.5);
            record.getProperty("usage").setChanged(true);
            queryTarget.updateRecord(record, result);
            DBQueryResult updatedQuery = queryTarget.executeSingleSql(
                    "SELECT \"usage\" FROM \"" + TABLE + "\" WHERE \"host\" = 'srv1'");
            assertEquals(11.5, ((Number) updatedQuery.getRecords().getFirst().getValue("usage")).doubleValue(), 0.001);

            // 查询结果内新增记录
            InfluxdbRecord newRecord = (InfluxdbRecord) queryTarget.createRecord(result.columnList());
            newRecord.putValue("time", new Timestamp(1700000095000000000L / 1_000_000L));
            newRecord.putValue("host", "srv9");
            newRecord.putValue("region", "eu");
            newRecord.putValue("usage", 9.5);
            newRecord.putValue("cores", 2L);
            queryTarget.insertRecord(newRecord, result);
            DBQueryResult insertedQuery = queryTarget.executeSingleSql(
                    "SELECT \"usage\" FROM \"" + TABLE + "\" WHERE \"host\" = 'srv9'");
            assertEquals(9.5, ((Number) insertedQuery.getRecords().getFirst().getValue("usage")).doubleValue(), 0.001);

            // 查询结果内删除记录
            InfluxdbRecord deleteRecord = (InfluxdbRecord) insertedQuery.getRecords().getFirst();
            // 重新执行完整查询，拿到可删除的完整记录
            ShellInfluxdbQueryResult fullAgain = (ShellInfluxdbQueryResult) queryTarget.executeSingleSql(
                    "SELECT * FROM \"" + TABLE + "\" WHERE \"host\" = 'srv9'");
            InfluxdbRecord fullRecord = (InfluxdbRecord) fullAgain.getRecords().getFirst();
            queryTarget.deleteRecord(fullRecord, fullAgain);
            ShellInfluxdbQueryResult afterDelete = (ShellInfluxdbQueryResult) queryTarget.executeSingleSql(
                    "SELECT * FROM \"" + TABLE + "\" WHERE \"host\" = 'srv9'");
            assertTrue(afterDelete.getRecords().isEmpty());
            assertNotNull(deleteRecord);

            // 聚合查询不可更新
            assertFalse(queryTarget.executeSingleSql("SELECT COUNT(*) FROM \"" + TABLE + "\"").isUpdatable());

            // 终端目标
            ShellTerminalTarget terminalTarget = ShellTerminalTargets.of(dbItem);
            assertNotNull("数据库节点应创建终端目标", terminalTarget);
            assertEquals(DBDialect.INFLUXDB, terminalTarget.getDialect());
            DBTerminalPane pane = terminalTarget.newTerminalPane();
            assertTrue(pane instanceof ShellInfluxdbTerminalPane);
            assertSame(client, ((ShellInfluxdbTerminalPane) pane).getClient());
            assertNotNull(new ShellInfluxdbQueryTokenAnalyzer());
            assertNotNull(tableItem.columns());
            assertNotNull(columns.getFirst().isPrimaryKey());
        });
    }

    private void runFx(ThrowingRunnable action) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            if (error.get() instanceof AssertionError assertionError) {
                throw assertionError;
            }
            throw new AssertionError("JavaFX action failed", error.get());
        }
    }

    private static void awaitCondition(BooleanSupplier condition, String message) throws Exception {
        for (int attempt = 0; attempt < 50; attempt++) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(100);
        }
        assertTrue(message, condition.getAsBoolean());
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
