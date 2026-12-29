package cn.oyzh.easyshell.clickhouse;

import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseDatabase;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecord;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecordPrimaryKey;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseView;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseViewUpdateMapping;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.trees.clickhouse.ShellClickhouseTreeView;
import cn.oyzh.easyshell.trees.clickhouse.database.ShellClickhouseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.clickhouse.view.ShellClickhouseViewTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.record.DBRecordData;
import javafx.application.Platform;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * ClickHouse 简单视图可编辑保存回归测试。
 * <p>
 * ClickHouse 普通视图不保存数据且不支持视图 DML，校验简单单表投影视图通过基表
 * 映射恢复记录编辑与保存入口，复杂视图与物化视图保持只读。
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ClickhouseViewUpdateIntegrationTest {

    private static final String HOST = property("clickhouse.host", "CLICKHOUSE_HOST", QaDefaults.host("CLICKHOUSE"));
    private static final int PORT = Integer.parseInt(property("clickhouse.port", "CLICKHOUSE_PORT", QaDefaults.port("CLICKHOUSE")));
    private static final String USER = property("clickhouse.user", "CLICKHOUSE_USER", QaDefaults.user("CLICKHOUSE"));
    private static final String PASSWORD = property("clickhouse.password", "CLICKHOUSE_PASSWORD", QaDefaults.password("CLICKHOUSE"));
    private static final String DATABASE = "easyshell_clickhouse_view_it";

    private static ShellClickhouseClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("ClickHouse endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.CLICKHOUSE);
        connect.setName("clickhouse-view-it");
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDBProviderConfig.select(connect, "clickhouse-jdbc", "0.11.3", "remote");
        client = new ShellClickhouseClient(connect);
        client.start(10000);
        assertTrue("ClickHouse client should connect", client.isConnected());
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + DATABASE + "`");
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE view_source (id UInt64, name String, score Int32) ENGINE = MergeTree ORDER BY id");
        client.executeSqlSimple(DATABASE, null,
                "INSERT INTO view_source VALUES (1, 'before', 10), (2, 'second', 20)");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW view_simple AS SELECT id AS view_id, name, score FROM view_source");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW view_expression AS SELECT id, name, upper(name) AS name_upper FROM view_source");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW view_star AS SELECT * FROM view_source");
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE view_complex_other (id UInt64, note String) ENGINE = MergeTree ORDER BY id");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW view_complex AS SELECT s.id, s.name, o.note FROM view_source s "
                        + "INNER JOIN view_complex_other o ON s.id = o.id");
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE view_composite_source (a UInt64, b UInt64, val String) "
                        + "ENGINE = MergeTree ORDER BY (a, b)");
        client.executeSqlSimple(DATABASE, null,
                "CREATE VIEW view_composite AS SELECT a, b, val FROM view_composite_source");
        client.executeSqlSimple(DATABASE, null,
                "CREATE TABLE view_mv_target (id UInt64, name String) ENGINE = MergeTree ORDER BY id");
        client.executeSqlSimple(DATABASE, null,
                "CREATE MATERIALIZED VIEW view_materialized TO view_mv_target AS SELECT id, name FROM view_source");

        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    @AfterClass
    public static void tearDown() {
        try {
            if (client != null) {
                client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
            }
        } catch (Exception ignored) {
        } finally {
            if (client != null) {
                client.close();
            }
        }
    }

    @Test
    public void simpleViewMappingAndRecordSave() throws Throwable {
        ClickhouseView simple = selectFullView("view_simple");
        assertNotNull(simple);
        assertTrue("simple single-table view should be updatable via base mapping", simple.isUpdatable());
        ClickhouseViewUpdateMapping mapping = simple.getUpdateMapping();
        assertNotNull("simple single-table view must expose update mapping", mapping);
        assertEquals("view_source", mapping.getTableName());
        assertEquals("id", mapping.sourceColumn("view_id"));
        assertTrue("aliased base primary key should map to view primary key",
                simple.getColumns().column("view_id").isPrimaryKey());

        ClickhouseView expression = selectFullView("view_expression");
        assertNotNull(expression);
        assertTrue("expression projection over a single base table should keep editable mapped columns",
                expression.isUpdatable());
        assertNotNull(expression.getUpdateMapping());
        assertTrue("expression column must stay read-only",
                expression.getColumns().column("name_upper").isGenerated());

        ClickhouseView star = selectFullView("view_star");
        assertNotNull(star);
        assertTrue("star projection view should be editable", star.isUpdatable());
        assertTrue("star projection should map base primary key",
                star.getColumns().column("id").isPrimaryKey());

        ClickhouseView complex = selectFullView("view_complex");
        assertNotNull(complex);
        assertFalse("multi-table view must stay read-only", complex.isUpdatable());
        assertNull(complex.getUpdateMapping());

        ClickhouseView composite = selectFullView("view_composite");
        assertNotNull(composite);
        assertFalse("composite primary key view must stay read-only", composite.isUpdatable());
        assertNull(composite.getUpdateMapping());

        ClickhouseView materialized = selectFullView("view_materialized");
        assertNotNull(materialized);
        assertFalse("materialized view must stay read-only", materialized.isUpdatable());
        assertNull(materialized.getUpdateMapping());

        onFx(() -> {
            ShellClickhouseTreeView treeView = new ShellClickhouseTreeView();
            treeView.setClient(client);
            ShellClickhouseDatabaseTreeItem databaseItem = databaseItem(treeView);

            ShellClickhouseViewTreeItem simpleItem = viewItem(treeView, databaseItem, "view_simple");
            ShellRecordTarget target = ShellRecordTargets.of(simpleItem);
            assertTrue("simple view record page must show edit/save entry", target.editable());
            DBColumns<ClickhouseColumn> columns = simpleItem.columns();
            ClickhouseColumn viewId = columns.column("view_id");
            ClickhouseColumn name = columns.column("name");
            assertTrue(viewId.isPrimaryKey());

            DBRecordData updateData = new DBRecordData();
            updateData.put(name, "after");
            ClickhouseRecordPrimaryKey key = new ClickhouseRecordPrimaryKey();
            key.setColumn(viewId);
            key.setColumnName(viewId.getName());
            key.setData(1L);
            key.setOriginalData(1L);
            assertEquals(1L, simpleItem.updateRecord(updateData, key));
            assertEquals("after", baseValue("view_source", "name", 1L));

            DBRecordData insertData = new DBRecordData();
            insertData.put(viewId, 5L);
            insertData.put(name, "inserted");
            insertData.put(columns.column("score"), 50);
            ClickhouseRecordPrimaryKey insertKey = new ClickhouseRecordPrimaryKey();
            assertEquals(1L, simpleItem.insertRecord(insertData, insertKey));
            assertEquals("inserted", baseValue("view_source", "name", 5L));

            ClickhouseRecordPrimaryKey deleteKey = new ClickhouseRecordPrimaryKey();
            deleteKey.setColumn(viewId);
            deleteKey.setColumnName(viewId.getName());
            deleteKey.setData(5L);
            deleteKey.setOriginalData(5L);
            assertEquals(1L, simpleItem.deleteRecord(deleteKey));
            assertNull(baseValue("view_source", "name", 5L));

            ShellClickhouseViewTreeItem complexItem = viewItem(treeView, databaseItem, "view_complex");
            assertFalse("complex view must remain read-only in record page",
                    ShellRecordTargets.of(complexItem).editable());
            ShellClickhouseViewTreeItem materializedItem = viewItem(treeView, databaseItem, "view_materialized");
            assertFalse("materialized view must remain read-only in record page",
                    ShellRecordTargets.of(materializedItem).editable());
        });
    }

    private static String baseValue(String tableName, String column, long id) {
        DBRecordSelectParam<DBColumn, ClickhouseRecordPrimaryKey> page =
                new DBRecordSelectParam<>(DATABASE, null, tableName);
        page.setReadonly(true);
        List<ClickhouseRecord> rows = client.selectRecords(page);
        return rows.stream()
                .filter(row -> String.valueOf(id).equals(String.valueOf(row.getValue("id"))))
                .map(row -> row.getValue(column))
                .filter(value -> value != null)
                .map(String::valueOf)
                .findFirst().orElse(null);
    }

    private static ClickhouseView selectFullView(String viewName) {
        DBViewSelectParam param = new DBViewSelectParam(DATABASE, null, viewName);
        param.setFull(true);
        return client.selectView(param);
    }

    private static ShellClickhouseDatabaseTreeItem databaseItem(ShellClickhouseTreeView treeView) {
        ClickhouseDatabase database = new ClickhouseDatabase();
        database.setName(DATABASE);
        return new ShellClickhouseDatabaseTreeItem(database, treeView);
    }

    private static ShellClickhouseViewTreeItem viewItem(ShellClickhouseTreeView treeView,
                                                        ShellClickhouseDatabaseTreeItem databaseItem,
                                                        String viewName) {
        ClickhouseView view = new ClickhouseView();
        view.setDbName(DATABASE);
        view.setName(viewName);
        ShellClickhouseViewTreeItem item = new ShellClickhouseViewTreeItem(view, treeView);
        databaseItem.unfilteredChildren().add(item);
        return item;
    }

    private static void onFx(ThrowingRunnable runnable) throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX action timed out", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Throwable;
    }

    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}