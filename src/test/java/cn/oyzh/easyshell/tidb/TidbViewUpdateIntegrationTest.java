package cn.oyzh.easyshell.tidb;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.tidb.ShellTidbColumnUtil;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.easyshell.tidb.object.TidbDatabase;
import cn.oyzh.easyshell.tidb.object.TidbRecord;
import cn.oyzh.easyshell.tidb.object.TidbRecordPrimaryKey;
import cn.oyzh.easyshell.tidb.object.TidbRecordProperty;
import cn.oyzh.easyshell.tidb.object.TidbView;
import cn.oyzh.easyshell.tidb.object.TidbViewUpdateMapping;
import cn.oyzh.easyshell.trees.tidb.ShellTidbTreeView;
import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.tidb.view.ShellTidbViewTreeItem;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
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
 * TiDB 简单视图可编辑保存回归测试。
 * <p>
 * TiDB 7.5.1 对普通视图统一返回 IS_UPDATABLE=NO，直接对视图执行 DML 会报错。
 * 校验简单单表投影视图通过基表映射恢复记录编辑与保存入口，复杂视图仍保持只读。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TidbViewUpdateIntegrationTest {

    private static final String HOST = property("tidb.host", "TIDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("tidb.port", "TIDB_PORT", "14000"));
    private static final String USER = property("tidb.user", "TIDB_USER", "root");
    private static final String PASSWORD = property("tidb.password", "TIDB_PASSWORD", "TiDB@2026");
    private static final String DATABASE = "easyshell_tidb_view_it";

    private static ShellTidbClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("TiDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellTidbColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        TidbDatabase database = new TidbDatabase();
        database.setName(DATABASE);
        database.setCharset("utf8mb4");
        client.createDatabase(database);
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE view_source ("
                + "id INT NOT NULL AUTO_INCREMENT PRIMARY KEY, "
                + "name VARCHAR(40), "
                + "note VARCHAR(40), "
                + "title_upper VARCHAR(40) GENERATED ALWAYS AS (UPPER(name)) VIRTUAL)");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO view_source(id, name, note) "
                + "VALUES(1, 'before', 'keep'), (2, 'second', 'note2')");
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW view_simple AS "
                + "SELECT id AS view_id, name, note, title_upper FROM view_source");
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW view_expression AS "
                + "SELECT id, name, UPPER(name) AS name_upper FROM view_source");
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW view_complex AS "
                + "SELECT s.id, s.name, t.note FROM view_source s "
                + "JOIN (SELECT id, note FROM view_source) t ON s.id = t.id");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE view_composite_source ("
                + "a INT NOT NULL, b INT NOT NULL, val VARCHAR(20), PRIMARY KEY(a, b))");
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW view_composite AS "
                + "SELECT a, b, val FROM view_composite_source");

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
    public void dockerDemoSimpleViewsRemainEditable() throws Throwable {
        if (client.database("demo") == null) {
            return;
        }
        for (String viewName : List.of("v_complex_types", "v_object_test", "v_trigger_target")) {
            TidbView view = selectFullView("demo", viewName);
            assertNotNull("demo." + viewName + " should exist", view);
            assertTrue("demo." + viewName + " simple view must be editable", view.isUpdatable());
            assertNotNull("demo." + viewName + " should have base-table mapping", view.getUpdateMapping());
        }
        onFx(() -> {
            ShellTidbTreeView treeView = new ShellTidbTreeView();
            treeView.setClient(client);
            TidbDatabase database = new TidbDatabase();
            database.setName("demo");
            ShellTidbDatabaseTreeItem databaseItem = new ShellTidbDatabaseTreeItem(database, treeView);
            ShellTidbViewTreeItem complexTypes = viewItem(treeView, databaseItem, "v_complex_types");
            assertTrue("v_complex_types record page must not hide save button",
                    ShellRecordTargets.of(complexTypes).editable());
            DBColumns<TidbColumn> columns = complexTypes.columns();
            assertTrue(columns.column("c_virtual").isGenerated());
            assertTrue(columns.column("c_stored").isGenerated());
        });
    }

    @Test
    public void simpleViewMappingAndRecordSave() throws Throwable {
        TidbView simple = selectFullView("view_simple");
        assertNotNull(simple);
        assertTrue("simple single-table view should be updatable via base mapping", simple.isUpdatable());
        TidbViewUpdateMapping mapping = simple.getUpdateMapping();
        assertNotNull("simple single-table view must expose update mapping", mapping);
        assertEquals("view_source", mapping.getTableName());
        assertEquals("id", mapping.sourceColumn("view_id"));
        assertTrue("aliased base primary key should map to view primary key",
                simple.getColumns().column("view_id").isPrimaryKey());
        assertTrue("base generated column should stay generated/read-only in view",
                simple.getColumns().column("title_upper").isGenerated());

        TidbView expression = selectFullView("view_expression");
        assertNotNull(expression);
        assertTrue("expression projection over a single base table should keep editable mapped columns",
                expression.isUpdatable());
        assertNotNull(expression.getUpdateMapping());
        assertTrue(expression.getColumns().column("name_upper").isGenerated());

        TidbView complex = selectFullView("view_complex");
        assertNotNull(complex);
        assertFalse("multi-table view must stay read-only", complex.isUpdatable());
        assertNull(complex.getUpdateMapping());

        TidbView composite = selectFullView("view_composite");
        assertNotNull(composite);
        assertFalse("composite primary key view must stay read-only", composite.isUpdatable());
        assertNull(composite.getUpdateMapping());

        onFx(() -> {
            ShellTidbTreeView treeView = new ShellTidbTreeView();
            treeView.setClient(client);
            ShellTidbDatabaseTreeItem databaseItem = databaseItem(treeView);

            ShellTidbViewTreeItem simpleItem = viewItem(treeView, databaseItem, "view_simple");
            ShellRecordTarget simpleTarget = ShellRecordTargets.of(simpleItem);
            assertTrue("simple view record page must show edit/save entry", simpleTarget.editable());
            DBColumns<TidbColumn> viewColumns = simpleItem.columns();
            TidbColumn viewId = viewColumns.column("view_id");
            TidbColumn name = viewColumns.column("name");
            TidbColumn titleUpper = viewColumns.column("title_upper");
            assertTrue(viewId.isPrimaryKey());
            assertTrue(titleUpper.isGenerated());

            ShellTidbViewTreeItem complexItem = viewItem(treeView, databaseItem, "view_complex");
            assertFalse("complex view must remain read-only in record page",
                    ShellRecordTargets.of(complexItem).editable());

            DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> page =
                    new DBRecordSelectParam<>(DATABASE, null);
            page.setTableName("view_simple");
            page.setColumns(castColumns(viewColumns));
            page.setReadonly(false);
            List<? extends DBRecord> rows = client.selectRecords(page);
            assertEquals(2, rows.size());
            TidbRecord row = rows.stream()
                    .map(TidbRecord.class::cast)
                    .filter(item -> "1".equals(String.valueOf(item.getValue("view_id"))))
                    .findFirst().orElseThrow();
            TidbRecordProperty upperProperty = (TidbRecordProperty) row.getProperty(titleUpper.getName());
            assertTrue("generated column cell must be read-only", upperProperty.isReadonly());

            TidbRecordProperty nameProperty = (TidbRecordProperty) row.getProperty(name.getName());
            nameProperty.set("after");
            nameProperty.setChanged(true);
            TidbRecordPrimaryKey primaryKey = new TidbRecordPrimaryKey();
            primaryKey.setColumnName(viewId.getName());
            primaryKey.setData(row.getValue(viewId));
            primaryKey.setOriginalData(row.getValue(viewId));
            assertEquals(1, simpleItem.updateRecord(row.getChangedRecordData(), primaryKey));

            TidbRecord created = new TidbRecord(viewColumns);
            created.putValue(name, "inserted");
            created.putValue(viewColumns.column("note"), "ins");
            TidbRecordPrimaryKey insertedKey = new TidbRecordPrimaryKey();
            insertedKey.setColumnName(viewId.getName());
            assertEquals(1, simpleItem.insertRecord(created.getRecordData(), insertedKey));
            assertNotNull("inserted view row should receive base auto-increment key",
                    insertedKey.getReturnData());

            TidbRecordPrimaryKey deleteKey = new TidbRecordPrimaryKey();
            deleteKey.setColumnName(viewId.getName());
            deleteKey.setData(insertedKey.getReturnData());
            deleteKey.setOriginalData(insertedKey.getReturnData());
            assertEquals(1, simpleItem.deleteRecord(deleteKey));

            List<DBRecord> baseRows = this.selectBaseRows();
            assertEquals(2, baseRows.size());
            DBRecord updated = baseRows.stream()
                    .filter(item -> "1".equals(String.valueOf(item.getValue("id"))))
                    .findFirst().orElseThrow();
            assertEquals("after", updated.getValue("name"));
            assertEquals("keep", updated.getValue("note"));
            assertEquals("AFTER", updated.getValue("title_upper"));
        });
    }

    private static TidbView selectFullView(String viewName) {
        return selectFullView(DATABASE, viewName);
    }

    private static TidbView selectFullView(String database, String viewName) {
        DBViewSelectParam param = new DBViewSelectParam(database, null, viewName);
        param.setFull(true);
        return client.selectView(param);
    }

    private static ShellTidbDatabaseTreeItem databaseItem(ShellTidbTreeView treeView) {
        TidbDatabase database = new TidbDatabase();
        database.setName(DATABASE);
        return new ShellTidbDatabaseTreeItem(database, treeView);
    }

    private static ShellTidbViewTreeItem viewItem(ShellTidbTreeView treeView,
                                                  ShellTidbDatabaseTreeItem databaseItem,
                                                  String viewName) {
        TidbView view = new TidbView();
        view.setDbName(DATABASE);
        view.setName(viewName);
        ShellTidbViewTreeItem item = new ShellTidbViewTreeItem(view, treeView);
        databaseItem.unfilteredChildren().add(item);
        return item;
    }

    private static List<DBRecord> selectBaseRows() {
        List<TidbColumn> baseColumns = client.selectColumns(
                new DBColumnSelectParam(DATABASE, null, "view_source"));
        DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> basePage =
                new DBRecordSelectParam<>(DATABASE, null);
        basePage.setTableName("view_source");
        basePage.setColumns(castColumns(baseColumns));
        basePage.setReadonly(false);
        return client.selectRecords(basePage).stream().map(DBRecord.class::cast).toList();
    }

    @SuppressWarnings("unchecked")
    private static List<DBColumn> castColumns(List<? extends DBColumn> columns) {
        return (List<DBColumn>) columns;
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

    private static ShellTidbClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName("tidb-view-it");
        connect.setType(ShellPrototype.TIDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellTidbClient shellClient = new ShellTidbClient(connect);
        shellClient.start(5000);
        assertTrue(shellClient.isConnected());
        return shellClient;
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