package cn.oyzh.easyshell.hive;

import cn.oyzh.easyshell.controller.connect.hive.ShellAddHiveConnectController;
import cn.oyzh.easyshell.controller.connect.hive.ShellUpdateHiveConnectController;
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
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveRecord;
import cn.oyzh.easyshell.hive.object.HiveRecordProperty;
import cn.oyzh.easyshell.hive.object.HiveTable;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryResult;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryUtil;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTabController;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController;
import cn.oyzh.easyshell.tabs.hive.ShellHiveTab;
import cn.oyzh.easyshell.tabs.hive.ShellHiveTabController;
import cn.oyzh.easyshell.tabs.hive.home.ShellHiveHomeTabController;
import cn.oyzh.easyshell.tabs.hive.table.ShellHiveTableColumnExtraController;
import cn.oyzh.easyshell.tabs.hive.table.ShellHiveTableOptionsController;
import cn.oyzh.easyshell.tabs.hive.ShellHiveTabPane;
import cn.oyzh.easyshell.terminal.hive.ShellHiveTerminalPane;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.hive.ShellHiveTreeView;
import cn.oyzh.easyshell.trees.hive.database.ShellHiveDatabaseTreeItem;
import cn.oyzh.easyshell.trees.hive.root.ShellHiveRootTreeItem;
import cn.oyzh.easyshell.trees.hive.table.ShellHiveTableTreeItem;
import cn.oyzh.easyshell.trees.hive.terminal.ShellHiveTerminalTreeItem;
import cn.oyzh.easyshell.trees.hive.view.ShellHiveViewTreeItem;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.HiveSVGGlyph;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Hive 专用协议 GUI、页面接线与真实树/查询/终端集成测试。
 * <p>覆盖图标与 SVG 资源、连接引导卡片、连接新增/编辑页默认值、专用及共享 FXML 加载、
 * 表选项与字段分区扩展面板、真实 HiveServer2 上的数据库树、表/视图菜单、记录页只读与追加、
 * 查询目标、终端目标、补全索引生命周期。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveGuiIntegrationTest {

    private static final String HOST = System.getProperty("hive.host", System.getenv().getOrDefault("HIVE_HOST", "127.0.0.1"));

    private static final int PORT = Integer.parseInt(System.getProperty("hive.port", System.getenv().getOrDefault("HIVE_PORT", "10000")));

    private static final String USER = System.getProperty("hive.user", System.getenv().getOrDefault("HIVE_USER", "hive"));

    private static final String PASSWORD = System.getProperty("hive.password", System.getenv().getOrDefault("HIVE_PASSWORD", ""));

    private static final String DATABASE = System.getProperty("hive.database", System.getenv().getOrDefault("HIVE_DATABASE", "default"));

    private static final String TABLE = "hn_ui_table";

    private static final String VIEW = "hn_ui_view";

    private static ShellConnect connect;

    private static ShellHiveClient client;

    private static boolean reachable;

    @BeforeClass
    public static void setUpClass() throws Throwable {
        startJavaFx();
        ShellJdbcDriverContext.initialize();
        ShellHiveColumnUtil.init();
        connect = new ShellConnect();
        connect.setId("hive-ui-" + UUID.randomUUID());
        connect.setName("hive-ui");
        connect.setType(ShellPrototype.HIVE);
        connect.setOsType("Hive");
        connect.setHost(HOST + ":" + PORT);
        connect.setDatabase(DATABASE);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setConnectTimeOut(5);
        reachable = isReachable();
        if (reachable) {
            client = new ShellHiveClient(connect);
            client.start(5000);
            assertTrue("Hive client should connect", client.isConnected());
            cleanupRemote();
            execute("CREATE TABLE " + TABLE + " (id INT, name STRING) STORED AS ORC");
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
                ShellHiveQueryUtil.release(client);
            } catch (Exception ignored) {
            }
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    private static void cleanupRemote() {
        execute("DROP VIEW IF EXISTS " + VIEW);
        execute("DROP TABLE IF EXISTS " + TABLE);
    }

    private static void execute(String sql) {
        client.executeSqlSimple(DATABASE, null, sql);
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
            HiveSVGGlyph glyph = new HiveSVGGlyph();
            assertNotNull(glyph.getUrl());
            assertTrue(glyph.getUrl().endsWith("hive.svg"));
            assertTrue(new HiveSVGGlyph("22").getUrl().endsWith("hive.svg"));
            assertTrue(ShellOsTypeComboBox.getGlyph("hive") instanceof HiveSVGGlyph);
            assertEquals("Hive", ShellPrototype.HIVE);
            assertEquals(DBDialect.HIVE, DBDialect.valueOf("HIVE"));
            assertTrue(connect.isHiveType());
            ShellHiveTab tab = new ShellHiveTab();
            assertNotNull(tab.getTabId());
            assertNotNull(tab.getToolsFunc());
            return null;
        });
        try (InputStream in = HiveSVGGlyph.class.getResourceAsStream("/fx-svg/database/hive.svg")) {
            assertNotNull("hive.svg resource must exist", in);
            String svg = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(svg.contains("<path"));
            assertFalse("SVGLoader only parses path nodes",
                    svg.contains("<rect") || svg.contains("<circle") || svg.contains("<g "));
        }
    }

    @Test
    public void g02GuidanceCardAndConnectPagesDefaults() throws Exception {
        runFx(() -> {
            Object guidCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/shellAddConnectGuid.fxml").getController();
            @SuppressWarnings("unchecked")
            Map<String, Node> cards = (Map<String, Node>) getField(guidCtrl, "cards");
            Node card = cards.get("hive");
            assertNotNull("Guidance page must contain hive card", card);
            assertTrue("Hive card must render HiveSVGGlyph", subtreeHasHiveGlyph(card));
            assertTrue(subtreeHasText(card, "Hive"));

            Object addCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/hive/shellAddHiveConnect.fxml").getController();
            assertEquals(ShellAddHiveConnectController.class.getName(), addCtrl.getClass().getName());
            assertEquals("10000", String.valueOf(getField(addCtrl, "hostPort").getClass().getMethod("getValue").invoke(getField(addCtrl, "hostPort"))));
            assertEquals("hive", String.valueOf(call0(getField(addCtrl, "userName"), "getText")));
            assertEquals("default", String.valueOf(call0(getField(addCtrl, "database"), "getText")));
            assertEquals("5", String.valueOf(call0(getField(addCtrl, "connectTimeOut"), "getValue")));
            assertNotNull(getField(addCtrl, "driverPane"));
            assertNotNull(getField(addCtrl, "proxyPane"));
            assertNotNull(getField(addCtrl, "jumpPane"));

            Object hostIp = getField(addCtrl, "hostIp");
            Object hostPort = getField(addCtrl, "hostPort");
            call1(hostIp, "setText", String.class, "127.0.0.1");
            call1(hostPort, "setText", String.class, "10086");
            assertEquals("127.0.0.1:10086", invoke(addCtrl, "getHost", new Class<?>[0]));

            Object updateCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/hive/shellUpdateHiveConnect.fxml").getController();
            assertEquals(ShellUpdateHiveConnectController.class.getName(), updateCtrl.getClass().getName());
            setField(updateCtrl, "shellConnect", connect);
            assertEquals(connect, getField(updateCtrl, "shellConnect"));
            assertNotNull(getField(updateCtrl, "hostPort"));
            assertNotNull(getField(updateCtrl, "userName"));
            assertNotNull(getField(updateCtrl, "database"));
            assertNotNull(getField(updateCtrl, "driverPane"));
            return null;
        });
    }

    @Test
    public void g03DedicatedAndSharedFxmlLoadWithExpectedControllers() throws Exception {
        String[][] pages = {
                {"/fxml/connect/hive/shellAddHiveConnect.fxml", ShellAddHiveConnectController.class.getName()},
                {"/fxml/connect/hive/shellUpdateHiveConnect.fxml", ShellUpdateHiveConnectController.class.getName()},
                {"/tabs/hive/shellHiveTab.fxml", ShellHiveTabController.class.getName()},
                {"/tabs/hive/home/shellHiveHomeTab.fxml", ShellHiveHomeTabController.class.getName()},
                {"/tabs/hive/table/shellHiveTableOptions.fxml", ShellHiveTableOptionsController.class.getName()},
                {"/tabs/hive/table/shellHiveTableColumnExtra.fxml", ShellHiveTableColumnExtraController.class.getName()},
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
            ShellHiveTreeView treeView = new ShellHiveTreeView();
            ShellHiveTabPane tabPane = new ShellHiveTabPane();
            assertNotNull(treeView);
            assertNotNull(tabPane);
            return null;
        });
    }

    @Test
    public void g04TableOptionsPanelReadWriteAllOptions() throws Exception {
        runFx(() -> {
            ShellHiveTableOptionsController ctrl = loadController("/tabs/hive/table/shellHiveTableOptions.fxml");
            HiveTable table = new HiveTable();
            table.setDbName(DATABASE);
            table.setName("hn_ui_options");
            ctrl.init(null, table, true);
            assertFalse((Boolean) call0(getField(ctrl, "external"), "isSelected"));
            assertEquals("TEXTFILE", String.valueOf(call0(getField(ctrl, "storedAs"), "getText")));
            assertEquals("", String.valueOf(call0(getField(ctrl, "storageLocation"), "getText")));
            assertEquals("", String.valueOf(call0(getField(ctrl, "tblProperties"), "getText")));

            call1(getField(ctrl, "external"), "selected", boolean.class, true);
            call1(getField(ctrl, "storedAs"), "setText", String.class, "PARQUET");
            call1(getField(ctrl, "storageLocation"), "setText", String.class, "/warehouse/hn_ui_options");
            call1(getField(ctrl, "tblProperties"), "setText", String.class, "'owner'='hive'");
            ctrl.apply(table);
            assertTrue(table.isExternal());
            assertEquals("PARQUET", table.getStoredAs());
            assertEquals("/warehouse/hn_ui_options", table.getLocation());
            assertEquals("'owner'='hive'", table.getTblProperties());

            HiveTable existing = new HiveTable();
            existing.setDbName(DATABASE);
            existing.setName("hn_ui_existing");
            existing.setExternal(true);
            existing.setStoredAs("ORC");
            existing.setLocation("/warehouse/hn_ui_existing");
            existing.setTblProperties("'k'='v'");
            ctrl.init(null, existing, false);
            assertTrue((Boolean) call0(getField(ctrl, "external"), "isSelected"));
            assertEquals("ORC", String.valueOf(call0(getField(ctrl, "storedAs"), "getText")));
            assertEquals("/warehouse/hn_ui_existing", String.valueOf(call0(getField(ctrl, "storageLocation"), "getText")));
            assertEquals("'k'='v'", String.valueOf(call0(getField(ctrl, "tblProperties"), "getText")));
            ctrl.apply(existing);
            assertEquals("ORC", existing.getStoredAs());
            assertEquals("/warehouse/hn_ui_existing", existing.getLocation());
            assertEquals("'k'='v'", existing.getTblProperties());
            return null;
        });
    }

    @Test
    public void g05ColumnExtraSupportsPartitionAndDefaultValue() throws Exception {
        runFx(() -> {
            ShellHiveTableColumnExtraController ctrl = loadController("/tabs/hive/table/shellHiveTableColumnExtra.fxml");
            HiveColumn col = new HiveColumn("p");
            col.setType("STRING");
            col.setCreated(true);
            ctrl.init(col, null);
            invoke(ctrl, "bindListeners", new Class<?>[0]);

            assertFalse(box(ctrl, "autoIncrementBox").isVisible());
            assertTrue(box(ctrl, "defaultValueBox").isVisible());
            assertTrue(box(ctrl, "partitionBox").isVisible());

            call1(getField(ctrl, "defaultValue"), "setText", String.class, "'abc'");
            call1(getField(ctrl, "partition"), "selected", boolean.class, true);
            assertTrue(col.isPartition());
            assertNotNull(col.getDefaultValue());
            assertTrue(String.valueOf(col.getDefaultValue()).contains("abc"));

            HiveColumn complex = new HiveColumn("arr");
            complex.setType("ARRAY");
            complex.setFullType("array<string>");
            complex.setCreated(true);
            ctrl.init(complex, null);
            assertFalse(box(ctrl, "partitionBox").isVisible());
            assertTrue(box(ctrl, "defaultValueBox").isVisible());

            HiveColumn existingPartition = new HiveColumn("dt");
            existingPartition.setType("STRING");
            existingPartition.setCreated(false);
            existingPartition.setPartition(true);
            ctrl.init(existingPartition, null);
            assertTrue(box(ctrl, "partitionBox").isVisible());
            assertTrue((Boolean) call0(getField(ctrl, "partition"), "isSelected"));
            call1(getField(ctrl, "partition"), "selected", boolean.class, false);
            assertTrue("Existing partition membership must not be cleared by panel", existingPartition.isPartition());
            return null;
        });
    }

    @Test
    public void g06TreeRecordAndQueryTerminalTargetsOnRealHive() throws Exception {
        Assume.assumeTrue("HiveServer2 is not reachable at " + HOST + ":" + PORT, reachable);
        runFx(() -> {
            ShellHiveTreeView treeView = new ShellHiveTreeView();
            treeView.setClient(client);
            ShellHiveRootTreeItem root = treeView.root();
            assertTrue(root.getValue().graphic() instanceof DatabaseSVGGlyph);

            root.loadChild();
            List<ShellHiveDatabaseTreeItem> dbs = root.getChildren().stream()
                    .filter(item -> item instanceof ShellHiveDatabaseTreeItem)
                    .map(item -> (ShellHiveDatabaseTreeItem) item)
                    .toList();
            assertFalse("Root must load Hive databases", dbs.isEmpty());
            ShellHiveDatabaseTreeItem dbItem = dbs.stream()
                    .filter(item -> DATABASE.equalsIgnoreCase(item.dbName()))
                    .findFirst().orElse(null);
            assertNotNull("Tree must contain database " + DATABASE, dbItem);

            // 数据库节点的分组由公共任务框架异步挂载，这里直接取分组结果并挂到节点上以进行同步断言
            @SuppressWarnings("unchecked")
            List<TreeItem<?>> groups = (List<TreeItem<?>>) invoke(dbItem, "createGroupNodes", new Class<?>[0]);
            invoke(dbItem, "setChild", new Class<?>[]{List.class}, groups);
            assertEquals(4, dbItem.getChildren().size());
            assertTrue(dbItem.getChildren().get(0) instanceof ShellDBTablesTreeItem);
            assertTrue(dbItem.getChildren().get(1) instanceof ShellDBViewsTreeItem);
            assertTrue(dbItem.getChildren().get(2) instanceof ShellDBQueriesTreeItem);
            assertTrue(dbItem.getChildren().get(3) instanceof ShellHiveTerminalTreeItem);
            for (Object child : dbItem.getChildren()) {
                assertFalse(child instanceof ShellDBIndexesTreeItem);
                assertFalse(child instanceof ShellDBTriggersTreeItem);
                assertFalse(child instanceof ShellDBFunctionsTreeItem);
                assertFalse(child instanceof ShellDBProceduresTreeItem);
            }

            ShellDBTablesTreeItem<?> tableGroup = (ShellDBTablesTreeItem<?>) dbItem.getChildren().get(0);
            tableGroup.loadChildSync();
            ShellHiveTableTreeItem tableItem = tableGroup.unfilteredChildren().stream()
                    .filter(item -> item instanceof ShellHiveTableTreeItem)
                    .map(item -> (ShellHiveTableTreeItem) item)
                    .filter(item -> TABLE.equalsIgnoreCase(item.tableName()))
                    .findFirst().orElse(null);
            assertNotNull("Tree must contain table " + TABLE, tableItem);
            List<MenuItem> tableMenu = tableItem.getMenuItems();
            assertTrue("Hive table node must expose full menu: " + tableMenu.size(), tableMenu.size() >= 10);
            String tableSource = Files.readString(Path.of(
                    "src/main/java/cn/oyzh/easyshell/trees/hive/table/ShellHiveTableTreeItem.java"),
                    StandardCharsets.UTF_8);
            assertFalse(tableSource.contains("public List<MenuItem> getMenuItems"));
            assertTrue(tableSource.contains("loadTableInfo"));

            ShellDBViewsTreeItem<?> viewGroup = (ShellDBViewsTreeItem<?>) dbItem.getChildren().get(1);
            viewGroup.loadChildSync();
            ShellHiveViewTreeItem viewItem = viewGroup.unfilteredChildren().stream()
                    .filter(item -> item instanceof ShellHiveViewTreeItem)
                    .map(item -> (ShellHiveViewTreeItem) item)
                    .filter(item -> VIEW.equalsIgnoreCase(item.viewName()))
                    .findFirst().orElse(null);
            assertNotNull("Tree must contain view " + VIEW, viewItem);
            List<MenuItem> viewMenu = viewItem.getMenuItems();
            assertTrue("Hive view node must expose full menu: " + viewMenu.size(), viewMenu.size() >= 7);
            String viewSource = Files.readString(Path.of(
                    "src/main/java/cn/oyzh/easyshell/trees/hive/view/ShellHiveViewTreeItem.java"),
                    StandardCharsets.UTF_8);
            assertFalse(viewSource.contains("public List<MenuItem> getMenuItems"));
            assertNotNull(ShellDBViewTreeItem.class.getDeclaredMethod("renameObject", String.class, String.class));
            assertNotNull(ShellDBViewTreeItem.class.getDeclaredMethod("dropObject"));

            // 表记录页：已有记录只读，可追加新记录
            assertEquals(2, tableItem.columns().size());
            Paging<? extends DBRecord> page =
                    tableItem.recordPage(0, 10, List.of(), tableItem.columns());
            assertEquals(2L, page.count());
            assertEquals(2, page.dataList().size());
            HiveRecord first = (HiveRecord) page.dataList().get(0);
            assertTrue("Existing Hive records must be readonly", first.getProperty("name").isReadonly());

            // 新增记录落库后必须去除编辑状态并转为只读展示
            ShellRecordTarget recordTarget = ShellRecordTargets.of(tableItem);
            assertNotNull(recordTarget);
            HiveRecord newRow = (HiveRecord) recordTarget.newRecord();
            newRow.setCreated(true);
            for (DBColumn column : tableItem.columns()) {
                newRow.putValue(column, "name".equalsIgnoreCase(column.getName()) ? "three" : null);
            }
            newRow.setEditable(true);
            HiveRecordProperty newName = (HiveRecordProperty) newRow.getProperty("name");
            assertFalse("New Hive record cell must start editable", newName.isReadonly());
            assertTrue(newRow.isEditable());
            assertTrue("Editable cell should render an editing node", newName.getValue() instanceof Node);
            newRow.clearStatus();
            assertTrue("Inserted Hive record cell must become readonly", newName.isReadonly());
            assertTrue("Inserted Hive record must drop readonly editing node",
                    newName.getValue() instanceof String);
            assertEquals("three", newName.getValue());
            assertFalse("Inserted Hive record must not remain editable", newRow.isEditable());
            newRow.setEditable(true);
            assertFalse("Inserted Hive record must never become editable again", newRow.isEditable());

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

            // 视图记录页：简单单表投影视图可追加记录并映射写入基表
            assertTrue("Hive simple projection view is appendable", viewItem.isUpdatable());
            assertFalse("Hive simple projection view is not readonly", (Boolean) call0(viewItem, "recordReadonly"));
            DBColumns<HiveColumn> viewColumns = viewItem.viewColumns();
            assertEquals(2, viewColumns.size());
            Paging<? extends DBRecord> viewPage = viewItem.recordPage(0, 10, List.of(), viewColumns);
            assertEquals(3L, viewPage.count());
            assertTrue("Existing view records must be readonly",
                    ((HiveRecord) viewPage.dataList().get(0)).getProperty("name").isReadonly());
            DBRecordData viewInsertData = new DBRecordData();
            for (DBColumn column : viewColumns) {
                if ("id".equalsIgnoreCase(column.getName())) {
                    viewInsertData.put(column, 4);
                } else if ("name".equalsIgnoreCase(column.getName())) {
                    viewInsertData.put(column, "four");
                }
            }
            assertEquals(1L, viewItem.insertRecord(viewInsertData));
            assertEquals(4L, tableItem.recordPage(0, 10, List.of(), tableItem.columns()).count());

            // 查询目标：HIVE 方言、单库作用域、导出操作与 append-only 写入
            ShellQueryTarget queryTarget = ShellQueryTargets.of(dbItem);
            assertNotNull("Hive database node must create query target", queryTarget);
            assertEquals(DBDialect.HIVE, queryTarget.getDialect());
            assertEquals(DATABASE, queryTarget.scope());
            Field exportOp = queryTarget.getClass().getDeclaredField("exportOp");
            exportOp.setAccessible(true);
            assertNotNull("Hive query target must bind export operation", exportOp.get(queryTarget));

            DBQueryResult queryResult =
                    queryTarget.executeSingleSql("SELECT * FROM " + TABLE + " ORDER BY id");
            assertTrue(queryResult instanceof ShellHiveQueryResult);
            assertTrue("Hive full-column single-table query supports appending records", queryResult.isUpdatable());
            assertEquals(TABLE, ((ShellHiveQueryResult) queryResult).getUpdatableTable());
            assertEquals(4, queryResult.getRecords().size());
            for (DBRecord record : queryResult.getRecords()) {
                assertTrue("Hive query result records must be readonly", record.getProperty("name").isReadonly());
            }
            HiveRecord newRecord = (HiveRecord) queryTarget.createRecord(queryResult.columnList());
            newRecord.putValue("id", 5);
            newRecord.putValue("name", "query-insert");
            queryTarget.insertRecord(newRecord, queryResult);
            try {
                queryTarget.updateRecord(newRecord, queryResult);
                fail("Hive query target must reject record updates");
            } catch (ShellException expected) {
                assertTrue(expected.getMessage().contains("updating"));
            }
            try {
                queryTarget.deleteRecord(newRecord, queryResult);
                fail("Hive query target must reject record deletes");
            } catch (ShellException expected) {
                assertTrue(expected.getMessage().contains("deleting"));
            }
            assertEquals(5L, tableItem.recordPage(0, 10, List.of(), tableItem.columns()).count());

            // 终端目标与补全分析器
            ShellTerminalTarget terminalTarget = ShellTerminalTargets.of(dbItem);
            assertNotNull("Hive database node must create terminal target", terminalTarget);
            assertEquals(DBDialect.HIVE, terminalTarget.getDialect());
            DBTerminalPane pane = terminalTarget.newTerminalPane();
            assertTrue(pane instanceof ShellHiveTerminalPane);
            assertSame(client, ((ShellHiveTerminalPane) pane).getClient());
            assertNotNull(new ShellHiveQueryTokenAnalyzer());

            // 补全索引：激活后应包含表与视图
            ShellHiveQueryUtil.release(client);
            ShellHiveQueryUtil.activateIndex(client);
            long deadline = System.currentTimeMillis() + 20000;
            boolean indexed = false;
            while (System.currentTimeMillis() < deadline) {
                if (ShellHiveQueryUtil.getTables(connect.getId()).contains(TABLE)
                        && ShellHiveQueryUtil.getViews(connect.getId()).contains(VIEW)) {
                    indexed = true;
                    break;
                }
                Thread.sleep(200);
            }
            assertTrue("Hive query completion index should contain table and view", indexed);
            ShellHiveQueryUtil.release(client);
            return null;
        });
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

    private static boolean subtreeHasHiveGlyph(Node node) {
        if (node instanceof HiveSVGGlyph) {
            return true;
        }
        Object graphic = hasMethod(node.getClass(), "getGraphic") ? call0(node, "getGraphic") : null;
        if (graphic instanceof Node graphicNode && subtreeHasHiveGlyph(graphicNode)) {
            return true;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                if (subtreeHasHiveGlyph(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean subtreeHasText(Node node, String text) {
        if (node instanceof Labeled labeled && labeled.getText() != null && labeled.getText().contains(text)) {
            return true;
        }
        Object graphic = hasMethod(node.getClass(), "getGraphic") ? call0(node, "getGraphic") : null;
        if (graphic instanceof Node graphicNode && subtreeHasText(graphicNode, text)) {
            return true;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                if (subtreeHasText(child, text)) {
                    return true;
                }
            }
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private static <T> T loadController(String fxml) {
        return (T) FXMLLoaderExt.loadFromUrl(fxml).getController();
    }

    private static Node box(Object ctrl, String name) {
        return (Node) getField(ctrl, name);
    }

    private static Object getField(Object target, String name) {
        try {
            Field field = findField(target.getClass(), name);
            field.setAccessible(true);
            return field.get(target);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field field = findField(target.getClass(), name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static Field findField(Class<?> cls, String name) throws NoSuchFieldException {
        Class<?> current = cls;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static boolean hasMethod(Class<?> cls, String name) {
        try {
            findMethod(cls, name, new Class<?>[0]);
            return true;
        } catch (NoSuchMethodException ex) {
            return false;
        }
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>[] params) throws NoSuchMethodException {
        Class<?> current = cls;
        while (current != null) {
            try {
                return current.getDeclaredMethod(name, params);
            } catch (NoSuchMethodException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static Object call0(Object target, String name) {
        return invoke(target, name, new Class<?>[0]);
    }

    private static Object call1(Object target, String name, Class<?> type, Object value) {
        return invoke(target, name, new Class<?>[]{type}, value);
    }

    private static Object invoke(Object target, String name, Class<?>[] params, Object... args) {
        try {
            Method method = findMethod(target.getClass(), name, params);
            method.setAccessible(true);
            return method.invoke(target, args);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    private static <T> T runFx(ThrowingSupplier<T> action) throws Exception {
        AtomicReference<Object> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(action.get());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("FX action timed out", latch.await(90, TimeUnit.SECONDS));
        if (error.get() != null) {
            if (error.get() instanceof AssertionError assertionError) {
                throw assertionError;
            }
            if (error.get() instanceof Exception exception) {
                throw exception;
            }
            throw new AssertionError("JavaFX action failed", error.get());
        }
        @SuppressWarnings("unchecked")
        T value = (T) result.get();
        return value;
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }
}
