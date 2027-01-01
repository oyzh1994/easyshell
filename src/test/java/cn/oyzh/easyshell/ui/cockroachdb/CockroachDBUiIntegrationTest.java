package cn.oyzh.easyshell.ui.cockroachdb;

import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBIndex;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSequence;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBView;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.cockroachdb.ShellCockroachDBQueryEditor;
import cn.oyzh.easyshell.tabs.cockroachdb.ShellCockroachDBTabPane;
import cn.oyzh.easyshell.tabs.cockroachdb.home.ShellCockroachDBHomeTab;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTab;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTabController;
import cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTab;
import cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTabController;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQuerySelectTab;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQuerySelectTabController;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTabController;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController;
import cn.oyzh.easyshell.trees.cockroachdb.ShellCockroachDBTreeView;
import cn.oyzh.easyshell.trees.cockroachdb.database.ShellCockroachDBDatabaseTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.root.ShellCockroachDBRootTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.schema.ShellCockroachDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.table.ShellCockroachDBTableTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.view.ShellCockroachDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubKind;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBColumnUtil;
import cn.oyzh.fx.db.DBFeature;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.gui.svg.glyph.database.CockroachDBSVGGlyph;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.svg.glyph.database.CrateDBSVGGlyph;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * CockroachDB 真实 JavaFX 界面集成测试。
 * <p>
 * 连接 Docker 中的真实 CockroachDB，使用真实树节点、表设计页、视图设计页、记录页、查询页、索引设计页与终端，
 * 覆盖 FXML 绑定、图标、GUI 保存链路、生成列与约束回读。
 *
 * @author oyzh
 * @since 2027-01-01
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class CockroachDBUiIntegrationTest {

    private static final String HOST = "127.0.0.1";

    private static final int PORT = 26257;

    private static final String DATABASE = "defaultdb";

    private static final String SCHEMA = "easyshell_crdb_ui_it";

    private static final String OTHER_SCHEMA = "easyshell_crdb_ui_it_other";

    private static final String TABLE = "t_order";

    private static final String PARENT_TABLE = "t_parent";

    private static final String VIEW = "v_order";

    private static final String INDEX = "idx_ui_name";

    private static ShellCockroachDBClient client;

    @BeforeClass
    public static void startJavaFxAndClient() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("CockroachDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellCockroachDBColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setName("cockroachdb-ui-it");
        connect.setType(ShellPrototype.COCKROACHDB);
        connect.setOsType(ShellPrototype.COCKROACHDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser("root");
        connect.setPassword("");
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(10);
        ShellDBProviderConfig.select(connect, "cockroachdb-jdbc", "42.7.15", "remote");
        client = new ShellCockroachDBClient(connect);
        client.start(15000);
        assertTrue(client.isConnected());
    }

    @AfterClass
    public static void stopClient() {
        if (client != null) {
            try {
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
                client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + OTHER_SCHEMA + "\" CASCADE");
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    @Before
    public void resetFixture() {
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "DROP SCHEMA IF EXISTS \"" + OTHER_SCHEMA + "\" CASCADE");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + SCHEMA + "\"");
        client.executeSqlSimple(null, null, "CREATE SCHEMA \"" + OTHER_SCHEMA + "\"");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + PARENT_TABLE
                + "\" (\"id\" INT PRIMARY KEY, \"title\" VARCHAR(64))");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + PARENT_TABLE
                + "\" (\"id\", \"title\") VALUES (1, 'root'), (2, 'second')");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + TABLE + "\" ("
                + "\"id\" INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                + "\"name\" VARCHAR(64) NOT NULL, "
                + "\"amount\" NUMERIC(18, 4), "
                + "\"doubled\" NUMERIC(18, 4) AS (\"amount\" * 2) STORED, "
                + "\"parent_id\" INT REFERENCES \"" + SCHEMA + "\".\"" + PARENT_TABLE + "\" (\"id\"), "
                + "\"memo\" VARCHAR(256), "
                + "\"flag\" BOOL DEFAULT true, "
                + "CONSTRAINT \"chk_amount\" CHECK (\"amount\" >= 0))");
        client.executeSqlSimple(null, SCHEMA, "CREATE INDEX \"" + INDEX + "\" ON \"" + SCHEMA + "\".\"" + TABLE
                + "\" (\"name\")");
        client.executeSqlSimple(null, SCHEMA, "CREATE SEQUENCE \"" + SCHEMA + "\".\"seq_ui\" "
                + "START WITH 10 INCREMENT BY 2");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + TABLE + "\" "
                + "(\"id\", \"name\", \"amount\", \"parent_id\", \"memo\", \"flag\") VALUES "
                + "(1, 'alpha', 12.3400, 1, 'memo-a', true), "
                + "(2, 'beta', 56.7800, 2, NULL, false)");
        client.executeSqlSimple(null, SCHEMA, "CREATE VIEW \"" + SCHEMA + "\".\"" + VIEW + "\" AS "
                + "SELECT \"id\", \"name\", \"amount\", \"doubled\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\"");
        client.executeSqlSimple(null, OTHER_SCHEMA, "CREATE TABLE \"" + OTHER_SCHEMA + "\".\"" + TABLE
                + "\" (\"id\" INT PRIMARY KEY)");
    }

    @Test
    public void glyphHomeTabAndScopedTreeLoadRealObjects() throws Throwable {
        runOnFx(() -> {
            assertNotNull("CockroachDB 图标未注册", new CockroachDBSVGGlyph());
            assertTrue("连接类型下拉应返回 CockroachDB 图标",
                    ShellOsTypeComboBox.getGlyph(ShellPrototype.COCKROACHDB) instanceof CockroachDBSVGGlyph);
            assertFalse("不应误用 CrateDB 图标",
                    ShellOsTypeComboBox.getGlyph(ShellPrototype.COCKROACHDB) instanceof CrateDBSVGGlyph);
            return null;
        });
        TreeState state = this.openTree();
        runOnFx(() -> {
            assertNotNull("主页标签页未创建", state.pane.getHomeTab());
            ShellCockroachDBHomeTab home = state.pane.getHomeTab();
            String version = ((Label) getField(home.controller(), "version")).getText();
            assertNotNull("首页版本未加载", version);
            assertFalse("首页版本为空", version.isBlank());
            String type = ((Label) getField(home.controller(), "type")).getText();
            assertNotNull("首页产品未加载", type);
            assertFalse("首页产品为空", type.isBlank());
            String database = ((Label) getField(home.controller(), "database")).getText();
            assertEquals(DATABASE, database);
            return null;
        });
        runOnFx(() -> {
            ShellCockroachDBSchemaTreeItem schemaItem = state.schemaItem;
            assertNotNull("缺少 Tables 分组", schemaItem.child(ShellDBTablesTreeItem.class));
            assertNotNull("缺少 Views 分组", schemaItem.child(ShellDBViewsTreeItem.class));
            assertNotNull("缺少 Indexes 分组", schemaItem.child(ShellDBIndexesTreeItem.class));
            assertNotNull("缺少 Types 分组", schemaItem.child(ShellDBTypesTreeItem.class));
            assertNotNull("缺少 Functions 分组", schemaItem.child(ShellDBFunctionsTreeItem.class));
            assertNotNull("缺少 Procedures 分组", schemaItem.child(ShellDBProceduresTreeItem.class));
            assertNotNull("缺少 Sequences 分组", schemaItem.child(ShellDBSequencesTreeItem.class));
            assertNotNull("缺少 Queries 分组", schemaItem.child(ShellDBQueriesTreeItem.class));
            assertNull("CockroachDB 不支持触发器，不应显示触发器分组",
                    schemaItem.child(ShellDBTriggersTreeItem.class));
            ShellCockroachDBTableTreeItem scopedTable = state.treeView.findTableItem(schemaItem, TABLE);
            ShellCockroachDBTableTreeItem otherTable = state.treeView.findTableItem(state.otherSchemaItem, TABLE);
            assertNotNull("当前 schema 未找到表", scopedTable);
            assertNotNull("第二个 schema 未找到同名表", otherTable);
            assertFalse("同名表跨 schema 查找串库", scopedTable == otherTable);
            assertNotNull("视图节点未加载", state.treeView.findViewItem(schemaItem, VIEW));
            assertFalse("索引未加载", schemaItem.selectIndexes().isEmpty());
            List<ShellDBTableSubKind> tableGroups = new ArrayList<>();
            for (Object child : scopedTable.unfilteredChildren()) {
                if (child instanceof ShellDBTableSubGroupTreeItem group) {
                    tableGroups.add(group.kind());
                }
            }
            assertTrue("表树应显示字段分组: " + tableGroups, tableGroups.contains(ShellDBTableSubKind.FIELD));
            assertTrue("表树应显示索引分组: " + tableGroups, tableGroups.contains(ShellDBTableSubKind.INDEX));
            assertTrue("表树应显示检查约束分组: " + tableGroups, tableGroups.contains(ShellDBTableSubKind.CHECK));
            assertTrue("表树应显示外键分组: " + tableGroups, tableGroups.contains(ShellDBTableSubKind.FOREIGN_KEY));
            assertFalse("表树不应显示触发器分组: " + tableGroups, tableGroups.contains(ShellDBTableSubKind.TRIGGER));
            return null;
        });
    }

    @Test
    public void tableDesignLoadsMetadataAndHidesTriggerTab() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.schemaItem, TABLE);
        runOnFx(() -> {
            assertFalse("打开已有表被错误标脏", Boolean.TRUE.equals(getField(controller, "unsaved")));
            TabPane tabPane = (TabPane) getField(controller, "tabPane");
            List<String> tabIds = new ArrayList<>();
            for (Tab tab : tabPane.getTabs()) {
                tabIds.add(tab.getId());
            }
            assertTrue("CockroachDB 应保留字段页签: " + tabIds, tabIds.contains("columnTab"));
            assertTrue("CockroachDB 应保留索引页签: " + tabIds, tabIds.contains("indexTab"));
            assertTrue("CockroachDB 支持检查约束，应保留检查页签: " + tabIds, tabIds.contains("checkTab"));
            assertTrue("CockroachDB 支持外键，应保留外键页签: " + tabIds, tabIds.contains("foreignKeyTab"));
            assertFalse("CockroachDB 不支持触发器，应隐藏触发器页签: " + tabIds, tabIds.contains("triggerTab"));

            DBStatusTableView columnView = (DBStatusTableView) getField(controller, "columnTable");
            assertEquals("表设计应加载 7 个字段", 7, columnView.getItems().size());
            CockroachDBColumn generated = null;
            CockroachDBColumn identity = null;
            for (Object item : columnView.getItems()) {
                if (item instanceof CockroachDBColumn column) {
                    if ("doubled".equalsIgnoreCase(column.getName())) {
                        generated = column;
                    }
                    if ("id".equalsIgnoreCase(column.getName())) {
                        identity = column;
                    }
                }
            }
            assertNotNull("表设计未加载生成列", generated);
            assertTrue("生成列标记未识别", generated.isGenerated());
            assertNotNull("生成列表达式未解析", generated.getGeneratedExpression());
            assertTrue("生成列表达式应包含 amount: " + generated.getGeneratedExpression(),
                    generated.getGeneratedExpression().toLowerCase(Locale.ROOT).contains("amount"));
            assertNotNull("表设计未加载自增列", identity);
            assertTrue("IDENTITY 列应识别为自增", identity.isSerialAutoIncrement());

            DBStatusTableView indexView = (DBStatusTableView) getField(controller, "indexTable");
            assertEquals("表设计应加载一个索引", 1, indexView.getItems().size());
            DBStatusTableView checkView = (DBStatusTableView) getField(controller, "checkTable");
            assertEquals("表设计应加载一个检查约束", 1, checkView.getItems().size());
            DBStatusTableView fkView = (DBStatusTableView) getField(controller, "foreignKeyTable");
            assertEquals("表设计应加载一个外键", 1, fkView.getItems().size());
            return null;
        });
    }

    @Test
    public void recordTabLoadsEditsAddsAndDeletesRowsWithGeneratedColumnReadonly() throws Throwable {
        TreeState state = this.openTree();
        ShellCockroachDBTableTreeItem tableItem = runOnFx(() ->
                state.treeView.findTableItem(state.schemaItem, TABLE));
        assertNotNull(tableItem);
        ShellRecordTarget target = ShellRecordTargets.of(tableItem);
        assertNotNull(target);
        AtomicReference<ShellDBRecordTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            TestableRecordTab tab = new TestableRecordTab();
            tab.loadForTest();
            ShellDBRecordTabController controller = tab.controllerForTest();
            setField(controller, "target", target);
            controllerRef.set(controller);
            return null;
        });
        ShellDBRecordTabController controller = controllerRef.get();
        runInBackground(() -> invoke(controller, "doReload"));
        runOnFx(() -> {
            invokeWithArgs(controller, "initChangeListener", target);
            List<DBRecord> items = recordItems(controller);
            assertEquals("记录页应加载 2 行", 2, items.size());
            Node apply = (Node) getField(controller, "apply");
            assertTrue("初始 apply 应禁用", apply.isDisable());

            invoke(controller, "addRecord");
            assertEquals(3, recordItems(controller).size());
            DBRecord fresh = recordItems(controller).getLast();
            fresh.putValue("id", 3);
            fresh.putValue("name", "ui-new");
            fresh.putValue("amount", new BigDecimal("99.9900"));
            fresh.putValue("parent_id", 1);
            fresh.putValue("memo", "from-ui");
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("新增记录未落库", 1L, countWhere("id = 3 AND name = 'ui-new'"));
        assertEquals("生成列应自动计算", "199.9800", client.queryString(null, SCHEMA,
                "SELECT \"doubled\"::STRING FROM \"" + SCHEMA + "\".\"" + TABLE + "\" WHERE \"id\" = 3"));

        runOnFx(() -> {
            DBRecord first = recordItems(controller).stream()
                    .filter(r -> "1".equals(String.valueOf(r.getValue("id"))))
                    .findFirst().orElseThrow();
            DBRecordProperty nameProp = (DBRecordProperty) first.getProperties().get("name");
            assertNotNull("记录缺少 name 属性", nameProp);
            nameProp.set("alpha-ui");
            nameProp.setChanged(true);
            assertFalse("编辑后 apply 应启用", ((Node) getField(controller, "apply")).isDisable());
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("编辑记录未落库", 1L, countWhere("name = 'alpha-ui'"));

        runOnFx(() -> {
            DBRecord row = recordItems(controller).stream()
                    .filter(r -> "3".equals(String.valueOf(r.getValue("id"))))
                    .findFirst().orElseThrow();
            invokeWithArgs(controller, "deleteRecords", List.of(row));
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("删除记录未落库", 0L, countWhere("id = 3"));
        assertEquals("剩余行数不正确", 2L, rowCount(TABLE));
    }

    @Test
    public void viewDesignLoadsDefinitionAndSimpleViewSupportsEditing() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBViewDesignTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            TestableViewDesignTab tab = new TestableViewDesignTab();
            tab.loadForTest();
            ShellDBViewDesignTabController controller = tab.controllerForTest();
            CockroachDBView view = new CockroachDBView();
            view.setSchema(SCHEMA);
            view.setName(VIEW);
            setField(controller, "target", state.schemaItem);
            setField(controller, "view", view);
            setField(controller, "newData", false);
            controllerRef.set(controller);
            return null;
        });
        ShellDBViewDesignTabController controller = controllerRef.get();
        runInBackground(() -> invoke(controller, "doInit"));
        runOnFx(() -> {
            TabPane tabPane = (TabPane) getField(controller, "tabPane");
            assertFalse("CockroachDB 不支持视图注释，应隐藏注释页签",
                    tabPane.getTabs().contains(getField(controller, "commentTab")));
            Editor definitionEditor = (Editor) getField(controller, "definition");
            String definition = definitionEditor.getTextTrim();
            assertNotNull(definition);
            assertTrue("视图定义未回填 SELECT: " + definition,
                    definition.toUpperCase(Locale.ROOT).contains("SELECT"));
            return null;
        });
        ShellCockroachDBViewTreeItem viewItem = runOnFx(() -> state.treeView.findViewItem(state.schemaItem, VIEW));
        assertNotNull(viewItem);
        assertTrue("简单单表查询的视图应支持编辑", runOnFx(viewItem::isUpdatable));
        ShellRecordTarget target = ShellRecordTargets.of(viewItem);
        assertNotNull(target);
        assertTrue("简单视图记录页应可编辑", target.editable());

        AtomicReference<ShellDBRecordTabController> recordRef = new AtomicReference<>();
        runOnFx(() -> {
            TestableRecordTab tab = new TestableRecordTab();
            tab.loadForTest();
            ShellDBRecordTabController tabController = tab.controllerForTest();
            setField(tabController, "target", target);
            recordRef.set(tabController);
            return null;
        });
        ShellDBRecordTabController recordController = recordRef.get();
        runInBackground(() -> invoke(recordController, "doReload"));
        runOnFx(() -> {
            invokeWithArgs(recordController, "initChangeListener", target);
            List<DBRecord> items = recordItems(recordController);
            assertEquals("视图记录页应加载 2 行", 2, items.size());
            DBRecord first = items.stream()
                    .filter(r -> "1".equals(String.valueOf(r.getValue("id"))))
                    .findFirst().orElseThrow();
            DBRecordProperty nameProp = (DBRecordProperty) first.getProperties().get("name");
            assertNotNull("视图记录缺少 name 属性", nameProp);
            nameProp.set("alpha-view");
            nameProp.setChanged(true);
            invoke(recordController, "apply");
            return null;
        });
        this.waitApplyFinished(recordController);
        assertEquals("通过简单视图编辑未写回基表", 1L, countWhere("name = 'alpha-view'"));

        runOnFx(() -> {
            invoke(recordController, "addRecord");
            DBRecord fresh = recordItems(recordController).getLast();
            fresh.putValue("id", 3);
            fresh.putValue("name", "view-new");
            fresh.putValue("amount", new BigDecimal("20.0000"));
            invoke(recordController, "apply");
            return null;
        });
        this.waitApplyFinished(recordController);
        assertEquals("通过简单视图新增未写回基表", 1L, countWhere("id = 3 AND name = 'view-new'"));
        assertEquals("基表生成列应自动计算", "40.0000", client.queryString(null, SCHEMA,
                "SELECT \"doubled\"::STRING FROM \"" + SCHEMA + "\".\"" + TABLE + "\" WHERE \"id\" = 3"));

        runOnFx(() -> {
            DBRecord row = recordItems(recordController).stream()
                    .filter(r -> "3".equals(String.valueOf(r.getValue("id"))))
                    .findFirst().orElseThrow();
            invokeWithArgs(recordController, "deleteRecords", List.of(row));
            return null;
        });
        this.waitApplyFinished(recordController);
        assertEquals("通过简单视图删除未写回基表", 0L, countWhere("id = 3"));
        assertEquals("基表剩余行数不正确", 2L, rowCount(TABLE));
    }

    @Test
    public void queryTabExecutesSqlAndRendersResult() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBQueryMainTabController> controllerRef = new AtomicReference<>();
        String sql = "SELECT \"id\", \"name\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\" ORDER BY \"id\"";
        runOnFx(() -> {
            ShellDBQueryMainTab tab = new ShellDBQueryMainTab();
            state.pane.addTab(tab);
            state.pane.select(tab);
            ShellQuery query = new ShellQuery();
            tab.init(query, ShellQueryTargets.of(state.schemaItem));
            ShellDBQueryMainTabController controller = tab.controller();
            assertTrue("查询编辑器不是 CockroachDB 实现",
                    getField(controller, "queryArea") instanceof ShellCockroachDBQueryEditor);
            ((Editor) getField(controller, "queryArea")).text(sql);
            controllerRef.set(controller);
            return null;
        });
        ShellDBQueryMainTabController controller = controllerRef.get();
        runInBackground(() -> invokeWithArgs(controller, "doRun", sql));
        runOnFx(() -> {
            TabPane resultTabs = (TabPane) getField(controller, "resultTabPane");
            assertEquals("查询结果应渲染信息页 + 结果页", 2, resultTabs.getTabs().size());
            assertNotNull(getField(controller, "infoTab"));
            return null;
        });
    }

    @Test
    public void terminalTabExecutesSqlAndShowsTables() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBTerminalTab> tabRef = new AtomicReference<>();
        runOnFx(() -> {
            ShellDBTerminalTab tab = new ShellDBTerminalTab();
            state.pane.addTab(tab);
            tab.init(ShellTerminalTargets.of(state.schemaItem));
            state.pane.select(tab);
            tabRef.set(tab);
            return null;
        });
        ShellDBTerminalTab tab = tabRef.get();
        DBTerminalPane terminal = runOnFx(() -> (DBTerminalPane) getField(tab.controller(), "terminal"));
        assertNotNull(terminal);
        TerminalExecuteResult select = terminal.eval("SELECT count(*) FROM \"" + SCHEMA + "\".\"" + TABLE + "\"");
        assertTrue("终端 SQL 执行失败: " + select.getErrMsg(), select.isSuccess());
        assertTrue("终端输出应包含行数 2: " + select.result(), select.result().contains("2"));
    }

    @Test
    public void indexDesignLoadsSavesRenamesAndCreatesIndex() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBIndexDesignTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            DBIndex index = state.schemaItem.selectIndexes().stream()
                    .filter(i -> INDEX.equalsIgnoreCase(i.getName()))
                    .findFirst().orElseThrow();
            TestableIndexDesignTab tab = new TestableIndexDesignTab();
            tab.loadForTest();
            ShellDBIndexDesignTabController controller = tab.controllerForTest();
            setField(controller, "target", state.schemaItem);
            setField(controller, "index", index);
            setField(controller, "newData", false);
            controllerRef.set(controller);
            return null;
        });
        ShellDBIndexDesignTabController controller = controllerRef.get();
        runInBackground(() -> invoke(controller, "doInit"));
        AtomicReference<String> definitionRef = new AtomicReference<>();
        runOnFx(() -> {
            definitionRef.set(((Editor) getField(controller, "definition")).getTextTrim());
            return null;
        });
        String definition = definitionRef.get();
        assertTrue("索引定义未回填 CREATE INDEX: " + definition,
                definition.toUpperCase(Locale.ROOT).startsWith("CREATE INDEX")
                        && definition.contains(INDEX));
        assertFalse("索引定义不应包含非法 USING prefix: " + definition,
                definition.toUpperCase(Locale.ROOT).contains("USING PREFIX"));

        runOnFx(() -> {
            ((Editor) getField(controller, "definition")).text(definition.replace(INDEX, "idx_ui_renamed"));
            return null;
        });
        runInBackground(() -> invoke(controller, "doSave"));
        // 与 PostgreSQL 一致：设计页把定义里的索引名改成新名称时按「新建对象」处理，原索引保持不变
        assertNotNull("改名定义保存后旧索引应保留", findIndex(INDEX));
        DBIndex renamed = findIndex("idx_ui_renamed");
        assertNotNull("改名定义保存后新索引不存在", renamed);
        assertEquals("新建索引不应丢数据", 2L, rowCount(TABLE));

        // 同名修改走重建链路：追加部分索引条件，验证旧索引被替换且数据保留
        AtomicReference<ShellDBIndexDesignTabController> rebuildRef = new AtomicReference<>();
        runOnFx(() -> {
            DBIndex existing = findIndex("idx_ui_renamed");
            assertNotNull(existing);
            TestableIndexDesignTab tab = new TestableIndexDesignTab();
            tab.loadForTest();
            ShellDBIndexDesignTabController rebuildController = tab.controllerForTest();
            setField(rebuildController, "target", state.schemaItem);
            setField(rebuildController, "index", existing);
            setField(rebuildController, "newData", false);
            rebuildRef.set(rebuildController);
            return null;
        });
        ShellDBIndexDesignTabController rebuildController = rebuildRef.get();
        runInBackground(() -> invoke(rebuildController, "doInit"));
        AtomicReference<String> rebuildDefinitionRef = new AtomicReference<>();
        runOnFx(() -> {
            String loaded = ((Editor) getField(rebuildController, "definition")).getTextTrim();
            assertTrue("同名重建前定义应包含索引名: " + loaded, loaded.contains("idx_ui_renamed"));
            rebuildDefinitionRef.set(loaded);
            return null;
        });
        runOnFx(() -> {
            // 在 WHERE/GROUP/ORDER 子句前追加 WHERE 条件形成部分索引
            String loaded = rebuildDefinitionRef.get();
            int orderIndex = loaded.toUpperCase(Locale.ROOT).lastIndexOf(" WHERE ");
            String original = orderIndex >= 0 ? loaded.substring(0, orderIndex) : loaded;
            original = original.replaceAll(";\\s*$", "");
            ((Editor) getField(rebuildController, "definition")).text(original + " WHERE \"flag\" = true");
            return null;
        });
        runInBackground(() -> invoke(rebuildController, "doSave"));
        DBIndex rebuilt = findIndex("idx_ui_renamed");
        assertNotNull("同名重建后索引不存在", rebuilt);
        String rebuiltDefinition = client.selectIndexDefinition(rebuilt);
        assertNotNull("同名重建后索引定义未读取到", rebuiltDefinition);
        assertTrue("部分索引条件未落库: " + rebuiltDefinition,
                rebuiltDefinition.toLowerCase(Locale.ROOT).contains("where")
                        && rebuiltDefinition.contains("flag"));
        assertEquals("同名重建索引不应丢数据", 2L, rowCount(TABLE));

        AtomicReference<ShellDBIndexDesignTabController> newControllerRef = new AtomicReference<>();
        runOnFx(() -> {
            CockroachDBIndex index = (CockroachDBIndex) state.schemaItem.newIndex();
            index.setSchema(SCHEMA);
            index.setTableName(TABLE);
            index.setName("idx_ui_new");
            index.setCreated(true);
            TestableIndexDesignTab tab = new TestableIndexDesignTab();
            tab.loadForTest();
            ShellDBIndexDesignTabController newController = tab.controllerForTest();
            setField(newController, "target", state.schemaItem);
            setField(newController, "index", index);
            setField(newController, "newData", true);
            newControllerRef.set(newController);
            return null;
        });
        ShellDBIndexDesignTabController newController = newControllerRef.get();
        runInBackground(() -> invoke(newController, "doInit"));
        runOnFx(() -> {
            String template = ((Editor) getField(newController, "definition")).getTextTrim();
            assertTrue("新建模板应提示 CREATE INDEX: " + template,
                    template.toUpperCase(Locale.ROOT).contains("CREATE INDEX"));
            ((Editor) getField(newController, "definition")).text(
                    "CREATE INDEX \"idx_ui_new\" ON \"" + SCHEMA + "\".\"" + TABLE + "\" (\"memo\");");
            return null;
        });
        runInBackground(() -> invoke(newController, "doSave"));
        DBIndex created = findIndex("idx_ui_new");
        assertNotNull("新索引未落库", created);
        assertEquals("新建索引不应丢数据", 2L, rowCount(TABLE));
    }

    @Test
    public void sequenceDesignDisablesCycleAndSavesWithoutCycleClause() throws Throwable {
        TreeState state = this.openTree();
        runOnFx(() -> {
            assertFalse("CockroachDB 不支持序列循环",
                    state.schemaItem.supportsSequenceField(null, ShellSequenceTarget.SequenceField.CYCLE));
            assertTrue("CockroachDB 应支持序列缓存",
                    state.schemaItem.supportsSequenceField(null, ShellSequenceTarget.SequenceField.CACHE));
            assertFalse("CockroachDB 不支持序列 ORDER", state.schemaItem.supportsSequenceOrder());
            return null;
        });

        AtomicReference<ShellDBSequenceDesignTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            CockroachDBSequence sequence = new CockroachDBSequence();
            sequence.setDbName(DATABASE);
            sequence.setSchema(SCHEMA);
            sequence.setName("seq_ui");
            TestableSequenceDesignTab tab = new TestableSequenceDesignTab();
            tab.loadForTest();
            ShellDBSequenceDesignTabController controller = tab.controllerForTest();
            setField(controller, "target", state.schemaItem);
            setField(controller, "sequence", sequence);
            setField(controller, "newData", false);
            controllerRef.set(controller);
            return null;
        });
        ShellDBSequenceDesignTabController controller = controllerRef.get();
        runInBackground(() -> invoke(controller, "doInit"));
        runOnFx(() -> {
            FXCheckBox cycle = (FXCheckBox) getField(controller, "cycle");
            FXCheckBox order = (FXCheckBox) getField(controller, "order");
            assertTrue("CockroachDB 序列设计页应禁用循环复选框", cycle.isDisable());
            assertTrue("CockroachDB 序列设计页应禁用顺序复选框", order.isDisable());
            assertFalse("CockroachDB 序列循环不应被选中", cycle.isSelected());
            invoke(controller, "initPreview");
            String preview = ((Editor) getField(controller, "preview")).getTextTrim();
            assertNotNull("序列修改预览不应为空", preview);
            assertTrue("序列修改预览应生成 ALTER SEQUENCE: " + preview,
                    preview.toUpperCase(Locale.ROOT).contains("ALTER SEQUENCE"));
            assertFalse("序列修改预览不应包含 CYCLE: " + preview,
                    preview.toUpperCase(Locale.ROOT).contains("CYCLE"));
            ((NumberTextField) getField(controller, "incrementBy")).setValue(BigInteger.valueOf(4));
            invoke(controller, "initPreview");
            return null;
        });
        runInBackground(() -> invoke(controller, "doSave"));

        CockroachDBSequence saved = client.selectSequence(
                new DBSequenceSelectParam(DATABASE, SCHEMA, "seq_ui"));
        assertNotNull("序列修改后应可回读", saved);
        assertEquals("序列增量修改未保存", BigInteger.valueOf(4), saved.getIncrementBy());
        assertFalse("CockroachDB 序列不应回读为循环", saved.isCycle());
        String createSql = client.showCreateSequence(saved);
        assertFalse("序列定义不应包含 CYCLE: " + createSql,
                createSql.toUpperCase(Locale.ROOT).contains("CYCLE"));
    }

    // ===== UI 打开与夹具辅助 =====

    private TreeState openTree() throws Throwable {
        AtomicReference<TreeState> stateRef = new AtomicReference<>();
        runOnFx(() -> {
            ShellCockroachDBTabPane pane = new ShellCockroachDBTabPane();
            pane.setClient(client);
            pane.initNode();
            ShellCockroachDBTreeView treeView = new ShellCockroachDBTreeView();
            treeView.setClient(client);
            ShellCockroachDBRootTreeItem root = treeView.root();
            root.loadChild();
            ShellCockroachDBDatabaseTreeItem databaseItem = null;
            for (Object child : root.unfilteredChildren()) {
                if (child instanceof ShellCockroachDBDatabaseTreeItem item && DATABASE.equalsIgnoreCase(item.dbName())) {
                    databaseItem = item;
                    break;
                }
            }
            assertNotNull("树根未加载 defaultdb 数据库节点", databaseItem);
            databaseItem.loadChild();
            stateRef.set(new TreeState(pane, treeView, databaseItem));
            return null;
        });
        TreeState state = stateRef.get();
        waitUntil(() -> runOnFx(() -> state.databaseItem.unfilteredChildren().stream()
                .anyMatch(child -> child instanceof ShellCockroachDBSchemaTreeItem item
                        && SCHEMA.equalsIgnoreCase(item.schema()))));
        runOnFx(() -> {
            ShellCockroachDBSchemaTreeItem schemaItem = null;
            ShellCockroachDBSchemaTreeItem otherItem = null;
            for (Object child : state.databaseItem.unfilteredChildren()) {
                if (child instanceof ShellCockroachDBSchemaTreeItem item) {
                    if (SCHEMA.equalsIgnoreCase(item.schema())) {
                        schemaItem = item;
                    } else if (OTHER_SCHEMA.equalsIgnoreCase(item.schema())) {
                        otherItem = item;
                    }
                }
            }
            assertNotNull("树中缺少测试 schema", schemaItem);
            assertNotNull("树中缺少第二个测试 schema", otherItem);
            state.schemaItem = schemaItem;
            state.otherSchemaItem = otherItem;
            for (ShellCockroachDBSchemaTreeItem item : List.of(schemaItem, otherItem)) {
                item.loadChild();
            }
            return null;
        });
        waitUntil(() -> runOnFx(() ->
                state.schemaItem.child(ShellDBTablesTreeItem.class) != null
                        && state.otherSchemaItem.child(ShellDBTablesTreeItem.class) != null));
        runOnFx(() -> {
            for (ShellCockroachDBSchemaTreeItem item : List.of(state.schemaItem, state.otherSchemaItem)) {
                item.child(ShellDBTablesTreeItem.class).loadChildSync();
                item.child(ShellDBViewsTreeItem.class).loadChildSync();
            }
            state.schemaItem.child(ShellDBQueriesTreeItem.class).loadChild();
            return null;
        });
        waitUntil(() -> runOnFx(() ->
                state.treeView.findTableItem(state.schemaItem, TABLE) != null
                        && state.treeView.findTableItem(state.otherSchemaItem, TABLE) != null
                        && state.treeView.findViewItem(state.schemaItem, VIEW) != null
                        && !state.schemaItem.child(ShellDBQueriesTreeItem.class).isLoading()));
        return state;
    }

    private interface ConditionCheck {
        boolean check() throws Throwable;
    }

    private static void waitUntil(ConditionCheck condition) throws Throwable {
        long deadline = System.currentTimeMillis() + 15000;
        while (System.currentTimeMillis() < deadline) {
            if (condition.check()) {
                return;
            }
            Thread.sleep(30);
        }
        throw new AssertionError("等待树节点加载超时");
    }

    private ShellDBTableDesignTabController openTableDesign(ShellCockroachDBSchemaTreeItem schemaItem,
                                                            String tableName) throws Throwable {
        AtomicReference<ShellDBTableDesignTabController> ref = new AtomicReference<>();
        runOnFx(() -> {
            TestableTableDesignTab tab = new TestableTableDesignTab();
            tab.loadForTest();
            ShellDBTableDesignTabController controller = tab.controllerForTest();
            setField(controller, "target", schemaItem);
            setField(controller, "tableName", tableName);
            setField(controller, "originalName", tableName);
            setField(controller, "newData", false);
            ref.set(controller);
            return null;
        });
        runInBackground(() -> invoke(ref.get(), "doInit"));
        return ref.get();
    }

    private static long rowCount(String tableName) {
        return countWhere(tableName, "1 = 1");
    }

    private static long countWhere(String condition) {
        return countWhere(TABLE, condition);
    }

    private static long countWhere(String tableName, String condition) {
        return Long.parseLong(client.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM \"" + SCHEMA + "\".\"" + tableName + "\" WHERE " + condition));
    }

    private static DBIndex findIndex(String name) {
        DBIndexSelectParam param = new DBIndexSelectParam(null, SCHEMA, null);
        param.setTableName(TABLE);
        for (DBIndex index : client.selectIndexes(param)) {
            if (name.equalsIgnoreCase(index.getName())) {
                return index;
            }
        }
        return null;
    }

    private static List<DBRecord> recordItems(ShellDBRecordTabController controller) {
        ShellDBRecordTableView<DBRecord> view =
                (ShellDBRecordTableView<DBRecord>) getFieldUnchecked(controller, "recordTable");
        return new ArrayList<>(view.getItems());
    }

    private void waitApplyFinished(ShellDBRecordTabController controller) throws Throwable {
        long deadline = System.currentTimeMillis() + 15000;
        while (System.currentTimeMillis() < deadline) {
            Boolean disabled = runOnFx(() -> ((Node) getField(controller, "apply")).isDisable());
            if (Boolean.TRUE.equals(disabled)) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("记录 apply 超时未完成");
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static final class TreeState {
        private final ShellCockroachDBTabPane pane;

        private final ShellCockroachDBTreeView treeView;

        private final ShellCockroachDBDatabaseTreeItem databaseItem;

        private ShellCockroachDBSchemaTreeItem schemaItem;

        private ShellCockroachDBSchemaTreeItem otherSchemaItem;

        private TreeState(ShellCockroachDBTabPane pane, ShellCockroachDBTreeView treeView,
                          ShellCockroachDBDatabaseTreeItem databaseItem) {
            this.pane = pane;
            this.treeView = treeView;
            this.databaseItem = databaseItem;
        }
    }

    private interface ThrowingRunnable {
        void run() throws Throwable;
    }

    private static void runInBackground(ThrowingRunnable runnable) throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread thread = new Thread(() -> {
            try {
                runnable.run();
            } catch (Throwable ex) {
                error.set(ex);
            }
        }, "cockroachdb-ui-worker");
        thread.start();
        thread.join(30_000);
        assertFalse("后台 UI 初始化线程超时", thread.isAlive());
        if (error.get() != null) {
            throw error.get();
        }
    }

    private static <T> T runOnFx(Callable<T> task) throws Throwable {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("FX 执行超时", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }

    private static Object getFieldUnchecked(Object target, String name) {
        try {
            return getField(target, name);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static Object getField(Object target, String name) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static Field findField(Class<?> clazz, String name) throws NoSuchFieldException {
        Class<?> current = clazz;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = findField(target.getClass(), name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object invoke(Object target, String name) throws Exception {
        Method method = findMethod(target.getClass(), name);
        method.setAccessible(true);
        return method.invoke(target);
    }

    private static Object invokeWithArgs(Object target, String name, Object... args) throws Exception {
        Method method = null;
        Class<?> current = target.getClass();
        while (current != null && method == null) {
            for (Method candidate : current.getDeclaredMethods()) {
                if (candidate.getName().equals(name) && candidate.getParameterCount() == args.length) {
                    method = candidate;
                    break;
                }
            }
            current = current.getSuperclass();
        }
        if (method == null) {
            throw new NoSuchMethodException(name);
        }
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    private static Method findMethod(Class<?> clazz, String name, Class<?>... parameterTypes) throws NoSuchMethodException {
        Class<?> current = clazz;
        while (current != null) {
            try {
                return current.getDeclaredMethod(name, parameterTypes);
            } catch (NoSuchMethodException ignored) {
                current = current.getSuperclass();
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static class TestableTableDesignTab extends ShellDBTableDesignTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBTableDesignTabController controllerForTest() {
            return this.controller();
        }
    }

    private static class TestableViewDesignTab extends ShellDBViewDesignTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBViewDesignTabController controllerForTest() {
            return this.controller();
        }
    }

    private static class TestableRecordTab extends ShellDBRecordTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBRecordTabController controllerForTest() {
            return this.controller();
        }
    }

    private static class TestableIndexDesignTab extends ShellDBIndexDesignTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBIndexDesignTabController controllerForTest() {
            return this.controller();
        }
    }

    private static class TestableSequenceDesignTab extends ShellDBSequenceDesignTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBSequenceDesignTabController controllerForTest() {
            return this.controller();
        }
    }
}
