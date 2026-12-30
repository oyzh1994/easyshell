package cn.oyzh.easyshell.dolt;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.dolt.ShellDoltColumnUtil;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.dolt.object.DoltDatabase;
import cn.oyzh.easyshell.dolt.object.DoltRecord;
import cn.oyzh.easyshell.dolt.object.DoltRecordPrimaryKey;
import cn.oyzh.easyshell.dolt.object.DoltRecordProperty;
import cn.oyzh.easyshell.dolt.object.DoltView;
import cn.oyzh.easyshell.dolt.object.DoltViewUpdateMapping;
import cn.oyzh.easyshell.trees.dolt.ShellDoltTreeView;
import cn.oyzh.easyshell.trees.dolt.database.ShellDoltDatabaseTreeItem;
import cn.oyzh.easyshell.trees.dolt.view.ShellDoltViewTreeItem;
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
 * Dolt 简单视图可编辑保存回归测试。
 * <p>
 * Dolt 对普通视图返回 IS_UPDATABLE=YES，但直接对视图执行 DML 会报错。
 * 校验简单单表投影视图通过基表映射恢复记录编辑与保存入口，复杂视图仍保持只读。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class DoltViewUpdateIntegrationTest {

    private static final String HOST = property("dolt.host", "DOLT_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("dolt.port", "DOLT_PORT", "13309"));
    private static final String USER = property("dolt.user", "DOLT_USER", "root");
    private static final String PASSWORD = property("dolt.password", "DOLT_PASSWORD", "Dolt@2026");
    private static final String DATABASE = "easyshell_dolt_view_it";

    private static ShellDoltClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        Assume.assumeTrue("Dolt endpoint is not reachable", isReachable(HOST, PORT));
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        ShellDoltColumnUtil.init();
        client = openClient();
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        DoltDatabase database = new DoltDatabase();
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
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW view_star AS SELECT * FROM view_source");
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW view_alias_star AS SELECT s.* FROM view_source s");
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
            DoltView view = selectFullView("demo", viewName);
            assertNotNull("demo." + viewName + " should exist", view);
            assertTrue("demo." + viewName + " simple view must be editable", view.isUpdatable());
            assertNotNull("demo." + viewName + " should have base-table mapping", view.getUpdateMapping());
        }
        // demo 中手工创建的 SELECT * 简单视图同样应可编辑
        DoltView starView = selectFullView("demo", "v1");
        if (starView != null) {
            assertTrue("demo.v1 SELECT * view must be editable", starView.isUpdatable());
            assertNotNull("demo.v1 SELECT * view should have base-table mapping", starView.getUpdateMapping());
            assertEquals("complex_types", starView.getUpdateMapping().getTableName());
            assertTrue(starView.getColumns().column("id").isPrimaryKey());
        }
        onFx(() -> {
            ShellDoltTreeView treeView = new ShellDoltTreeView();
            treeView.setClient(client);
            DoltDatabase database = new DoltDatabase();
            database.setName("demo");
            ShellDoltDatabaseTreeItem databaseItem = new ShellDoltDatabaseTreeItem(database, treeView);
            ShellDoltViewTreeItem complexTypes = viewItem(treeView, databaseItem, "v_complex_types");
            assertTrue("v_complex_types record page must not hide save button",
                    ShellRecordTargets.of(complexTypes).editable());
            DBColumns<DoltColumn> columns = complexTypes.columns();
            assertTrue(columns.column("c_virtual").isGenerated());
            assertTrue(columns.column("c_stored").isGenerated());
        });
    }

    @Test
    public void simpleViewMappingAndRecordSave() throws Throwable {
        DoltView simple = selectFullView("view_simple");
        assertNotNull(simple);
        assertTrue("simple single-table view should be updatable via base mapping", simple.isUpdatable());
        DoltViewUpdateMapping mapping = simple.getUpdateMapping();
        assertNotNull("simple single-table view must expose update mapping", mapping);
        assertEquals("view_source", mapping.getTableName());
        assertEquals("id", mapping.sourceColumn("view_id"));
        assertTrue("aliased base primary key should map to view primary key",
                simple.getColumns().column("view_id").isPrimaryKey());
        assertTrue("base generated column should stay generated/read-only in view",
                simple.getColumns().column("title_upper").isGenerated());

        DoltView expression = selectFullView("view_expression");
        assertNotNull(expression);
        assertTrue("expression projection over a single base table should keep editable mapped columns",
                expression.isUpdatable());
        assertNotNull(expression.getUpdateMapping());
        assertTrue(expression.getColumns().column("name_upper").isGenerated());

        DoltView complex = selectFullView("view_complex");
        assertNotNull(complex);
        assertFalse("multi-table view must stay read-only", complex.isUpdatable());
        assertNull(complex.getUpdateMapping());

        DoltView composite = selectFullView("view_composite");
        assertNotNull(composite);
        assertFalse("composite primary key view must stay read-only", composite.isUpdatable());
        assertNull(composite.getUpdateMapping());

        onFx(() -> {
            ShellDoltTreeView treeView = new ShellDoltTreeView();
            treeView.setClient(client);
            ShellDoltDatabaseTreeItem databaseItem = databaseItem(treeView);

            ShellDoltViewTreeItem simpleItem = viewItem(treeView, databaseItem, "view_simple");
            ShellRecordTarget simpleTarget = ShellRecordTargets.of(simpleItem);
            assertTrue("simple view record page must show edit/save entry", simpleTarget.editable());
            DBColumns<DoltColumn> viewColumns = simpleItem.columns();
            DoltColumn viewId = viewColumns.column("view_id");
            DoltColumn name = viewColumns.column("name");
            DoltColumn titleUpper = viewColumns.column("title_upper");
            assertTrue(viewId.isPrimaryKey());
            assertTrue(titleUpper.isGenerated());

            ShellDoltViewTreeItem complexItem = viewItem(treeView, databaseItem, "view_complex");
            assertFalse("complex view must remain read-only in record page",
                    ShellRecordTargets.of(complexItem).editable());

            DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> page =
                    new DBRecordSelectParam<>(DATABASE, null);
            page.setTableName("view_simple");
            page.setColumns(castColumns(viewColumns));
            page.setReadonly(false);
            List<? extends DBRecord> rows = client.selectRecords(page);
            assertEquals(2, rows.size());
            DoltRecord row = rows.stream()
                    .map(DoltRecord.class::cast)
                    .filter(item -> "1".equals(String.valueOf(item.getValue("view_id"))))
                    .findFirst().orElseThrow();
            DoltRecordProperty upperProperty = (DoltRecordProperty) row.getProperty(titleUpper.getName());
            assertTrue("generated column cell must be read-only", upperProperty.isReadonly());

            DoltRecordProperty nameProperty = (DoltRecordProperty) row.getProperty(name.getName());
            nameProperty.set("after");
            nameProperty.setChanged(true);
            DoltRecordPrimaryKey primaryKey = new DoltRecordPrimaryKey();
            primaryKey.setColumnName(viewId.getName());
            primaryKey.setData(row.getValue(viewId));
            primaryKey.setOriginalData(row.getValue(viewId));
            assertEquals(1, simpleItem.updateRecord(row.getChangedRecordData(), primaryKey));

            DoltRecord created = new DoltRecord(viewColumns);
            created.putValue(name, "inserted");
            created.putValue(viewColumns.column("note"), "ins");
            DoltRecordPrimaryKey insertedKey = new DoltRecordPrimaryKey();
            insertedKey.setColumnName(viewId.getName());
            assertEquals(1, simpleItem.insertRecord(created.getRecordData(), insertedKey));
            assertNotNull("inserted view row should receive base auto-increment key",
                    insertedKey.getReturnData());

            DoltRecordPrimaryKey deleteKey = new DoltRecordPrimaryKey();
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

    /**
     * SELECT * / alias.* 简单视图映射及通过视图保存数据。
     */
    @Test
    public void starViewMappingAndRecordSave() throws Throwable {
        DoltView star = selectFullView("view_star");
        assertNotNull(star);
        assertTrue("SELECT * view must be editable via base mapping", star.isUpdatable());
        assertNotNull(star.getUpdateMapping());
        assertEquals("view_source", star.getUpdateMapping().getTableName());
        assertEquals("id", star.getUpdateMapping().sourceColumn("id"));
        assertTrue("star view should inherit base primary key", star.getColumns().column("id").isPrimaryKey());
        assertTrue("base generated column stays generated in star view", star.getColumns().column("title_upper").isGenerated());

        DoltView aliasStar = selectFullView("view_alias_star");
        assertNotNull(aliasStar);
        assertTrue("alias.* view must be editable via base mapping", aliasStar.isUpdatable());
        assertNotNull(aliasStar.getUpdateMapping());
        assertEquals("id", aliasStar.getUpdateMapping().sourceColumn("id"));

        onFx(() -> {
            ShellDoltTreeView treeView = new ShellDoltTreeView();
            treeView.setClient(client);
            ShellDoltDatabaseTreeItem databaseItem = databaseItem(treeView);
            ShellDoltViewTreeItem starItem = viewItem(treeView, databaseItem, "view_star");
            ShellRecordTarget starTarget = ShellRecordTargets.of(starItem);
            assertTrue("star view record page must show edit/save entry", starTarget.editable());
            DBColumns<DoltColumn> viewColumns = starItem.columns();
            DBRecordSelectParam<DBColumn, DBRecordPrimaryKey<?>> page =
                    new DBRecordSelectParam<>(DATABASE, null);
            page.setTableName("view_star");
            page.setColumns(castColumns(viewColumns));
            page.setReadonly(false);
            List<? extends DBRecord> rows = client.selectRecords(page);
            DoltRecord row = rows.stream()
                    .map(DoltRecord.class::cast)
                    .filter(item -> "1".equals(String.valueOf(item.getValue("id"))))
                    .findFirst().orElseThrow();
            DoltRecordProperty nameProperty = (DoltRecordProperty) row.getProperty("name");
            nameProperty.set("star-after");
            nameProperty.setChanged(true);
            DoltRecordPrimaryKey primaryKey = new DoltRecordPrimaryKey();
            primaryKey.setColumnName("id");
            primaryKey.setData(row.getValue("id"));
            primaryKey.setOriginalData(row.getValue("id"));
            assertEquals(1, starItem.updateRecord(row.getChangedRecordData(), primaryKey));

            List<DBRecord> baseRows = this.selectBaseRows();
            DBRecord updated = baseRows.stream()
                    .filter(item -> "1".equals(String.valueOf(item.getValue("id"))))
                    .findFirst().orElseThrow();
            assertEquals("star-after", updated.getValue("name"));
        });
    }

    private static DoltView selectFullView(String viewName) {
        return selectFullView(DATABASE, viewName);
    }

    private static DoltView selectFullView(String database, String viewName) {
        DBViewSelectParam param = new DBViewSelectParam(database, null, viewName);
        param.setFull(true);
        return client.selectView(param);
    }

    private static ShellDoltDatabaseTreeItem databaseItem(ShellDoltTreeView treeView) {
        DoltDatabase database = new DoltDatabase();
        database.setName(DATABASE);
        return new ShellDoltDatabaseTreeItem(database, treeView);
    }

    private static ShellDoltViewTreeItem viewItem(ShellDoltTreeView treeView,
                                                  ShellDoltDatabaseTreeItem databaseItem,
                                                  String viewName) {
        DoltView view = new DoltView();
        view.setDbName(DATABASE);
        view.setName(viewName);
        ShellDoltViewTreeItem item = new ShellDoltViewTreeItem(view, treeView);
        databaseItem.unfilteredChildren().add(item);
        return item;
    }

    private static List<DBRecord> selectBaseRows() {
        List<DoltColumn> baseColumns = client.selectColumns(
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

    private static ShellDoltClient openClient() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setName("dolt-view-it");
        connect.setType(ShellPrototype.DOLT);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDoltClient shellClient = new ShellDoltClient(connect);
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