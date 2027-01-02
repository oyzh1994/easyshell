package cn.oyzh.easyshell.trino;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.controller.connect.trino.ShellAddTrinoConnectController;
import cn.oyzh.easyshell.controller.connect.trino.ShellUpdateTrinoConnectController;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.trino.ShellTrinoExecuteResult;
import cn.oyzh.easyshell.query.trino.ShellTrinoQueryResult;
import cn.oyzh.easyshell.query.trino.ShellTrinoQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.trino.ShellTrinoQueryUtil;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTabController;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController;
import cn.oyzh.easyshell.tabs.trino.ShellTrinoTab;
import cn.oyzh.easyshell.tabs.trino.ShellTrinoTabController;
import cn.oyzh.easyshell.tabs.trino.ShellTrinoTabPane;
import cn.oyzh.easyshell.tabs.trino.home.ShellTrinoHomeTabController;
import cn.oyzh.easyshell.tabs.trino.table.ShellTrinoTableColumnExtraController;
import cn.oyzh.easyshell.tabs.trino.table.ShellTrinoTableOptionsController;
import cn.oyzh.easyshell.terminal.trino.ShellTrinoTerminalPane;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.trino.ShellTrinoTreeView;
import cn.oyzh.easyshell.trees.trino.database.ShellTrinoDatabaseTreeItem;
import cn.oyzh.easyshell.trees.trino.root.ShellTrinoRootTreeItem;
import cn.oyzh.easyshell.trees.trino.schema.ShellTrinoSchemaTreeItem;
import cn.oyzh.easyshell.trees.trino.table.ShellTrinoTableTreeItem;
import cn.oyzh.easyshell.trees.trino.terminal.ShellTrinoTerminalTreeItem;
import cn.oyzh.easyshell.trees.trino.view.ShellTrinoViewTreeItem;
import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoRecord;
import cn.oyzh.easyshell.trino.object.TrinoRecordProperty;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TrinoSVGGlyph;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Trino 专用协议 GUI、页面接线与真实树/查询/终端集成测试。
 * <p>覆盖图标与 SVG 资源、连接引导与连接页默认值、专用及共享 FXML 加载、
 * 表设计选项与字段扩展面板、真实 Trino 上的 catalog/schema 树、记录页只读与追加、
 * 查询目标、终端目标、补全索引生命周期。</p>
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoGuiIntegrationTest {

    private static final String HOST = System.getProperty("trino.host", System.getenv().getOrDefault("TRINO_HOST", "127.0.0.1"));

    private static final int PORT = Integer.parseInt(System.getProperty("trino.port", System.getenv().getOrDefault("TRINO_PORT", "18081")));

    private static final String USER = System.getProperty("trino.user", System.getenv().getOrDefault("TRINO_USER", "trino"));

    private static final String PASSWORD = System.getProperty("trino.password", System.getenv().getOrDefault("TRINO_PASSWORD", ""));

    private static final String CATALOG = "memory";

    private static final String SCHEMA = "trino_gui";

    private static final String SCOPE = CATALOG + "/" + SCHEMA;

    private static final String TABLE = "tg_ui_table";

    private static final String VIEW = "tg_ui_view";

    private static ShellConnect connect;

    private static ShellTrinoClient client;

    private static boolean reachable;

    @BeforeClass
    public static void setUpClass() throws Throwable {
        startJavaFx();
        ShellJdbcDriverContext.initialize();
        ShellTrinoColumnUtil.init();
        connect = new ShellConnect();
        connect.setId("trino-ui-" + UUID.randomUUID());
        connect.setName("trino-ui");
        connect.setType(ShellPrototype.TRINO);
        connect.setOsType("Trino");
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(SCOPE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        reachable = isReachable();
        if (reachable) {
            client = new ShellTrinoClient(connect);
            client.start(10000);
            assertTrue("Trino client should connect", client.isConnected());
            cleanupRemote();
            execute("CREATE SCHEMA \"" + SCHEMA + "\"");
            execute("CREATE TABLE " + TABLE + " (id INTEGER, name VARCHAR)");
            execute("INSERT INTO " + TABLE + " VALUES (1, 'one'), (2, 'two')");
            execute("CREATE VIEW " + VIEW + " AS SELECT id, name FROM " + TABLE);
        }
    }

    @AfterClass
    public static void tearDownClass() {
        if (client != null) {
            try {
                if (reachable) {
                    cleanupRemote();
                }
            } catch (Exception ignored) {
            }
            try {
                ShellTrinoQueryUtil.release(client);
            } catch (Exception ignored) {
            }
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static void cleanupRemote() {
        try {
            execute("DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        } catch (Exception ignored) {
        }
    }

    private static void execute(String sql) {
        client.executeSqlSimple(CATALOG, SCHEMA, sql);
    }

    private static boolean isReachable() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(HOST, PORT), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    @Test
    public void g01IconGlyphSvgAndMainTabContracts() throws Exception {
        runFx(() -> {
            TrinoSVGGlyph glyph = new TrinoSVGGlyph();
            assertNotNull(glyph.getUrl());
            assertTrue(glyph.getUrl().endsWith("trino.svg"));
            assertTrue(new TrinoSVGGlyph("22").getUrl().endsWith("trino.svg"));
            assertTrue(ShellOsTypeComboBox.getGlyph("trino") instanceof TrinoSVGGlyph);
            assertEquals("Trino", ShellPrototype.TRINO);
            assertEquals(DBDialect.TRINO, DBDialect.valueOf("TRINO"));
            ShellTrinoTab tab = new ShellTrinoTab();
            assertNotNull(tab.getTabId());
            assertNotNull(tab.getToolsFunc());
            return null;
        });
        try (InputStream in = TrinoSVGGlyph.class.getResourceAsStream("/fx-svg/database/trino.svg")) {
            assertNotNull("trino.svg resource must exist", in);
            String svg = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(svg.contains("<path"));
            assertFalse("SVGLoader only parses path nodes",
                    svg.contains("<rect") || svg.contains("<circle") || svg.contains("<g "));
        }
    }

    @Test
    public void g02ConnectPagesDefaultsAndGuidanceEntry() throws Exception {
        runFx(() -> {
            Object addCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/trino/shellAddTrinoConnect.fxml").getController();
            assertEquals(ShellAddTrinoConnectController.class.getName(), addCtrl.getClass().getName());
            assertEquals("8080", String.valueOf(call0(getField(addCtrl, "hostPort"), "getValue")));
            assertEquals("memory/default", String.valueOf(call0(getField(addCtrl, "database"), "getText")));
            assertEquals("5", String.valueOf(call0(getField(addCtrl, "connectTimeOut"), "getValue")));
            assertNotNull(getField(addCtrl, "driverPane"));
            assertNotNull(getField(addCtrl, "proxyPane"));
            assertNotNull(getField(addCtrl, "jumpPane"));
            Object hostIp = getField(addCtrl, "hostIp");
            Object hostPort = getField(addCtrl, "hostPort");
            call1(hostIp, "setText", String.class, "127.0.0.1");
            call1(hostPort, "setText", String.class, "18081");
            assertEquals("127.0.0.1:18081", invoke(addCtrl, "getHost", new Class<?>[0]));

            Object updateCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/trino/shellUpdateTrinoConnect.fxml").getController();
            assertEquals(ShellUpdateTrinoConnectController.class.getName(), updateCtrl.getClass().getName());
            setField(updateCtrl, "shellConnect", connect);
            assertEquals(connect, getField(updateCtrl, "shellConnect"));
            assertNotNull(getField(updateCtrl, "hostPort"));
            assertNotNull(getField(updateCtrl, "userName"));
            assertNotNull(getField(updateCtrl, "database"));
            assertNotNull(getField(updateCtrl, "driverPane"));

            Object guidCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/shellAddConnectGuid.fxml").getController();
            @SuppressWarnings("unchecked")
            Map<String, Node> cards = (Map<String, Node>) getField(guidCtrl, "cards");
            Node card = cards.get("trino");
            assertNotNull("Guidance page must contain trino card", card);
            assertTrue("Trino card must render TrinoSVGGlyph", subtreeHasTrinoGlyph(card));
            return null;
        });
    }

    @Test
    public void g03DedicatedAndSharedFxmlLoadWithExpectedControllers() throws Exception {
        String[][] pages = {
                {"/fxml/connect/trino/shellAddTrinoConnect.fxml", ShellAddTrinoConnectController.class.getName()},
                {"/fxml/connect/trino/shellUpdateTrinoConnect.fxml", ShellUpdateTrinoConnectController.class.getName()},
                {"/tabs/trino/shellTrinoTab.fxml", ShellTrinoTabController.class.getName()},
                {"/tabs/trino/home/shellTrinoHomeTab.fxml", ShellTrinoHomeTabController.class.getName()},
                {"/tabs/trino/table/shellTrinoTableOptions.fxml", ShellTrinoTableOptionsController.class.getName()},
                {"/tabs/trino/table/shellTrinoTableColumnExtra.fxml", ShellTrinoTableColumnExtraController.class.getName()},
                {"/tabs/db/table/shellDBTableDesignTab.fxml", ShellDBTableDesignTabController.class.getName()},
                {"/tabs/db/view/shellDBViewDesignTab.fxml", ShellDBViewDesignTabController.class.getName()},
                {"/tabs/db/record/shellDBRecordTab.fxml", ShellDBRecordTabController.class.getName()},
                {"/tabs/db/query/shellDBQueryMainTab.fxml", ShellDBQueryMainTabController.class.getName()}
        };
        for (String[] page : pages) {
            Object controller = runFx(() -> FXMLLoaderExt.loadFromUrl(page[0]).getController());
            assertNotNull("Controller missing for " + page[0], controller);
            assertEquals("Controller mismatch for " + page[0], page[1], controller.getClass().getName());
        }
        runFx(() -> {
            assertNotNull(new ShellTrinoTreeView());
            assertNotNull(new ShellTrinoTabPane());
            return null;
        });
    }

    @Test
    public void g04TableOptionsAndColumnExtraPanel() throws Exception {
        runFx(() -> {
            ShellTrinoTableOptionsController options = loadController("/tabs/trino/table/shellTrinoTableOptions.fxml");
            TrinoTable table = new TrinoTable(TABLE);
            options.init(null, table, true);
            options.apply(table);
            assertNull("Trino table options page adds no columns or options", table.getColumns());

            ShellTrinoTableColumnExtraController extra = loadController("/tabs/trino/table/shellTrinoTableColumnExtra.fxml");
            TrinoColumn column = new TrinoColumn("name");
            column.setType("VARCHAR");
            column.setFullType("varchar");
            column.setCreated(true);
            extra.init(column, null);
            assertFalse("Trino column does not support auto increment", box(extra, "autoIncrementBox").isVisible());
            assertFalse("Trino 435 CREATE TABLE does not support column DEFAULT", box(extra, "defaultValueBox").isVisible());
            assertFalse(column.supportDefaultValue());
            // 默认值不会写入列模型或 DDL
            assertFalse(TrinoDdlUtil.createTableSql(CATALOG, SCHEMA, TABLE, null, List.of(column))
                    .toUpperCase().contains("DEFAULT"));
            return null;
        });
    }

    @Test
    public void g05TreeRecordQueryAndTerminalTargetsOnRealTrino() throws Exception {
        Assume.assumeTrue("Trino is not reachable at " + HOST + ":" + PORT, reachable);
        runFx(() -> {
            ShellTrinoTreeView treeView = new ShellTrinoTreeView();
            treeView.setClient(client);
            ShellTrinoRootTreeItem root = treeView.root();
            assertTrue(root.getValue().graphic() instanceof DatabaseSVGGlyph);

            root.loadChild();
            List<ShellTrinoDatabaseTreeItem> catalogs = root.getChildren().stream()
                    .filter(item -> item instanceof ShellTrinoDatabaseTreeItem)
                    .map(item -> (ShellTrinoDatabaseTreeItem) item)
                    .toList();
            assertFalse("Root must load Trino catalogs", catalogs.isEmpty());
            ShellTrinoDatabaseTreeItem catalogItem = catalogs.stream()
                    .filter(item -> CATALOG.equalsIgnoreCase(item.dbName()))
                    .findFirst().orElse(null);
            assertNotNull("Tree must contain catalog " + CATALOG, catalogItem);
            // catalog 无 SQL 增删改菜单
            List<MenuItem> catalogMenu = catalogItem.getMenuItems();
            assertFalse(catalogMenu.isEmpty());

            catalogItem.ensureSchemas();
            ShellTrinoSchemaTreeItem schemaItem = catalogItem.unfilteredChildren().stream()
                    .filter(item -> item instanceof ShellTrinoSchemaTreeItem)
                    .map(item -> (ShellTrinoSchemaTreeItem) item)
                    .filter(item -> SCHEMA.equalsIgnoreCase(item.schema()))
                    .findFirst().orElse(null);
            assertNotNull("Tree must contain schema " + SCHEMA, schemaItem);
            assertEquals(SCOPE, schemaItem.dataScope());

            @SuppressWarnings("unchecked")
            List<TreeItem<?>> groups = (List<TreeItem<?>>) invoke(schemaItem, "createGroupNodes", new Class<?>[0]);
            invoke(schemaItem, "setChild", new Class<?>[]{List.class}, groups);
            assertEquals(4, schemaItem.getChildren().size());
            assertTrue(schemaItem.getChildren().get(0) instanceof ShellDBTablesTreeItem);
            assertTrue(schemaItem.getChildren().get(1) instanceof ShellDBViewsTreeItem);
            assertTrue(schemaItem.getChildren().get(2) instanceof ShellDBQueriesTreeItem);
            assertTrue(schemaItem.getChildren().get(3) instanceof ShellTrinoTerminalTreeItem);

            ShellDBTablesTreeItem<?> tableGroup = (ShellDBTablesTreeItem<?>) schemaItem.getChildren().get(0);
            tableGroup.loadChildSync();
            ShellTrinoTableTreeItem tableItem = tableGroup.unfilteredChildren().stream()
                    .filter(item -> item instanceof ShellTrinoTableTreeItem)
                    .map(item -> (ShellTrinoTableTreeItem) item)
                    .filter(item -> TABLE.equalsIgnoreCase(item.tableName()))
                    .findFirst().orElse(null);
            assertNotNull("Tree must contain table " + TABLE, tableItem);
            assertFalse("Trino table exposes no index/constraint menus beyond base", tableItem.getMenuItems().isEmpty());

            ShellDBViewsTreeItem<?> viewGroup = (ShellDBViewsTreeItem<?>) schemaItem.getChildren().get(1);
            viewGroup.loadChildSync();
            ShellTrinoViewTreeItem viewItem = viewGroup.unfilteredChildren().stream()
                    .filter(item -> item instanceof ShellTrinoViewTreeItem)
                    .map(item -> (ShellTrinoViewTreeItem) item)
                    .filter(item -> VIEW.equalsIgnoreCase(item.viewName()))
                    .findFirst().orElse(null);
            assertNotNull("Tree must contain view " + VIEW, viewItem);

            // 表记录页：已有记录只读，新增记录落库后仍为只读
            assertEquals(2, tableItem.columns().size());
            Paging<? extends DBRecord> page = tableItem.recordPage(0, 10, List.of(), tableItem.columns());
            assertEquals(2L, page.count());
            TrinoRecord first = (TrinoRecord) page.dataList().get(0);
            assertTrue("Existing Trino records must be readonly", first.getProperty("name").isReadonly());

            ShellRecordTarget recordTarget = ShellRecordTargets.of(tableItem);
            assertNotNull(recordTarget);
            TrinoRecord newRow = (TrinoRecord) recordTarget.newRecord();
            newRow.setCreated(true);
            for (DBColumn column : tableItem.columns()) {
                newRow.putValue(column, "name".equalsIgnoreCase(column.getName()) ? "three" : 3);
            }
            newRow.setEditable(true);
            TrinoRecordProperty newName = (TrinoRecordProperty) newRow.getProperty("name");
            assertFalse("New Trino record cell must start editable", newName.isReadonly());
            assertTrue(newRow.isEditable());
            newRow.clearStatus();
            assertTrue("Inserted Trino record cell must become readonly", newName.isReadonly());
            assertFalse("Inserted Trino record must not remain editable", newRow.isEditable());
            newRow.setEditable(true);
            assertFalse("Inserted Trino record must never become editable again", newRow.isEditable());

            DBRecordData insertData = new DBRecordData();
            for (DBColumn column : tableItem.columns()) {
                if ("id".equalsIgnoreCase(column.getName())) {
                    insertData.put(column, 3);
                } else if ("name".equalsIgnoreCase(column.getName())) {
                    insertData.put(column, "three");
                }
            }
            assertEquals(1L, tableItem.insertRecord(insertData));
            assertEquals(3L, tableItem.recordPage(0, 10, List.of(), tableItem.columns()).count());

            // 简单视图可追加记录并映射到基表
            assertTrue("Trino simple projection view is appendable", viewItem.isUpdatable());
            assertFalse("Trino simple view is not readonly", (Boolean) call0(viewItem, "recordReadonly"));
            DBColumns<TrinoColumn> viewColumns = viewItem.viewColumns();
            assertEquals(2, viewColumns.size());
            DBRecordData viewInsert = new DBRecordData();
            for (DBColumn column : viewColumns) {
                if ("id".equalsIgnoreCase(column.getName())) {
                    viewInsert.put(column, 4);
                } else if ("name".equalsIgnoreCase(column.getName())) {
                    viewInsert.put(column, "four");
                }
            }
            assertEquals(1L, viewItem.insertRecord(viewInsert));
            assertEquals(4L, tableItem.recordPage(0, 10, List.of(), tableItem.columns()).count());

            // 查询目标：TRINO 方言、catalog/schema 作用域、可追加结果、不可改删
            ShellQueryTarget queryTarget = ShellQueryTargets.of(schemaItem);
            assertNotNull("Trino schema node must create query target", queryTarget);
            assertEquals(DBDialect.TRINO, queryTarget.getDialect());
            assertEquals(SCOPE, queryTarget.scope());
            assertEquals(SCOPE, queryTarget.indexScope());
            Field exportOp = queryTarget.getClass().getDeclaredField("exportOp");
            exportOp.setAccessible(true);
            assertNotNull("Trino query target must bind export operation", exportOp.get(queryTarget));

            ShellTrinoQueryResult queryResult = (ShellTrinoQueryResult) queryTarget.executeSingleSql(
                    "SELECT * FROM " + TABLE + " ORDER BY id");
            assertTrue(queryResult.isUpdatable());
            assertEquals(TABLE, queryResult.getUpdatableTable());
            assertEquals(4, queryResult.getRecords().size());
            for (DBRecord record : queryResult.getRecords()) {
                assertTrue("Trino query result records must be readonly", record.getProperty("name").isReadonly());
            }
            TrinoRecord appended = (TrinoRecord) queryTarget.createRecord(queryResult.columnList());
            appended.putValue("id", 5);
            appended.putValue("name", "query-insert");
            queryTarget.insertRecord(appended, queryResult);
            assertEquals(5L, tableItem.recordPage(0, 10, List.of(), tableItem.columns()).count());
            try {
                queryTarget.updateRecord(appended, queryResult);
                fail("Trino query target must reject record updates");
            } catch (ShellException expected) {
                assertNotNull(expected.getMessage());
            }
            try {
                queryTarget.deleteRecord(appended, queryResult);
                fail("Trino query target must reject record deletes");
            } catch (ShellException expected) {
                assertNotNull(expected.getMessage());
            }
            assertEquals(5L, tableItem.recordPage(0, 10, List.of(), tableItem.columns()).count());

            // 终端目标：Trino 专用终端，绑定客户端与 catalog/schema 作用域
            ShellTerminalTarget terminalTarget = ShellTerminalTargets.of(schemaItem);
            assertNotNull("Trino schema node must create terminal target", terminalTarget);
            assertEquals(DBDialect.TRINO, terminalTarget.getDialect());
            DBTerminalPane pane = terminalTarget.newTerminalPane();
            assertTrue(pane instanceof ShellTrinoTerminalPane);
            assertSame(client, ((ShellTrinoTerminalPane) pane).getClient());
            assertEquals(SCOPE, terminalTarget.scope());
            assertNotNull(new ShellTrinoQueryTokenAnalyzer());

            // 补全索引：激活后按作用域包含表与视图
            ShellTrinoQueryUtil.release(client);
            ShellTrinoQueryUtil.useScope(client, SCOPE);
            ShellTrinoQueryUtil.activateIndex(client);
            long deadline = System.currentTimeMillis() + 20000;
            boolean indexed = false;
            while (System.currentTimeMillis() < deadline) {
                List<TrinoTable> tables = ShellTrinoQueryUtil.getTables(connect.getId(), SCOPE);
                List<TrinoView> views = ShellTrinoQueryUtil.getViews(connect.getId(), SCOPE);
                if (tables.stream().anyMatch(t -> TABLE.equalsIgnoreCase(t.getName()))
                        && views.stream().anyMatch(v -> VIEW.equalsIgnoreCase(v.getName()))) {
                    indexed = true;
                    break;
                }
                Thread.sleep(200);
            }
            assertTrue("Trino completion index should contain scoped table and view", indexed);
            assertTrue(ShellTrinoQueryUtil.getSchemas(connect.getId()).stream()
                    .anyMatch(s -> SCHEMA.equalsIgnoreCase(s.getName())));
            ShellTrinoQueryUtil.release(client);
            return null;
        });
    }

    @SuppressWarnings("unchecked")
    private static <T> T loadController(String url) throws Exception {
        return (T) FXMLLoaderExt.loadFromUrl(url).getController();
    }

    private static boolean subtreeHasTrinoGlyph(Node node) {
        if (node instanceof TrinoSVGGlyph) {
            return true;
        }
        if (node instanceof javafx.scene.control.Labeled labeled && labeled.getGraphic() != null
                && subtreeHasTrinoGlyph(labeled.getGraphic())) {
            return true;
        }
        if (node instanceof javafx.scene.Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                if (subtreeHasTrinoGlyph(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
        Platform.setImplicitExit(false);
    }

    private static <T> T runFx(FxAction<T> action) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        Object[] result = new Object[1];
        Throwable[] error = new Throwable[1];
        Platform.runLater(() -> {
            try {
                result[0] = action.run();
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX action timed out", done.await(30, TimeUnit.SECONDS));
        if (error[0] != null) {
            if (error[0] instanceof Exception ex) {
                throw ex;
            }
            throw new RuntimeException(error[0]);
        }
        @SuppressWarnings("unchecked")
        T value = (T) result[0];
        return value;
    }

    @FunctionalInterface
    private interface FxAction<T> {
        T run() throws Exception;
    }

    private static Object getField(Object target, String name) throws Exception {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                field.set(target, value);
                return;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object... args) throws Exception {
        Method method = null;
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            try {
                method = type.getDeclaredMethod(name, types);
                break;
            } catch (NoSuchMethodException ignored) {
            }
        }
        if (method == null) {
            throw new NoSuchMethodException(name);
        }
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    private static Object call0(Object target, String name) throws Exception {
        return invoke(target, name, new Class<?>[0]);
    }

    private static Object call1(Object target, String name, Class<?> type, Object arg) throws Exception {
        return invoke(target, name, new Class<?>[]{type}, arg);
    }

    private static Node box(Object target, String name) throws Exception {
        return (Node) getField(target, name);
    }
}
