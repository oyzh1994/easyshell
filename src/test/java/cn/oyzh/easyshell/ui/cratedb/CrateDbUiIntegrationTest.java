package cn.oyzh.easyshell.ui.cratedb;

import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.cratedb.object.CrateDBIndex;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.fx.db.table.ShellDBIndexFieldTextFiled;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.cratedb.ShellCrateDBQueryEditor;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.tabs.cratedb.ShellCrateDBTabPane;
import cn.oyzh.easyshell.tabs.cratedb.home.ShellCrateDBHomeTab;
import cn.oyzh.easyshell.tabs.cratedb.table.ShellCrateDBTableOptionsController;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTab;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTabController;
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
import cn.oyzh.easyshell.trees.cratedb.ShellCrateDBTreeView;
import cn.oyzh.easyshell.trees.cratedb.root.ShellCrateDBRootTreeItem;
import cn.oyzh.easyshell.trees.cratedb.schema.ShellCrateDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.cratedb.table.ShellCrateDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubKind;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextInputControl;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * CrateDB 真实 JavaFX 界面集成测试。
 * <p>
 * 连接 Docker 中的真实 CrateDB，使用真实树节点、设计页、记录页、查询页、索引设计页与终端，
 * 覆盖 FXML 绑定、GUI 保存链路、生成列面板与数据库回读。
 *
 * @author oyzh
 * @since 2026-12-31
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class CrateDbUiIntegrationTest {

    private static final String HOST = "127.0.0.1";

    private static final int PORT = 15436;

    private static final String SCHEMA = "easyshell_cratedb_ui_it";

    private static final String OTHER_SCHEMA = "easyshell_cratedb_ui_it_other";

    private static final String TABLE = "t_order";

    private static final String VIEW = "v_order";

    private static final String COMPLEX_TABLE = "t_complex";

    private static final String OPTIONS_TABLE = "t_options";

    private static final String INDEX = "idx_ui_name";

    private static ShellCrateDBClient client;

    @BeforeClass
    public static void startJavaFxAndClient() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("CrateDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellCrateDBColumnUtil.init();
        QaDefaults.Endpoint endpoint = QaDefaults.endpoint("CRATEDB");
        ShellConnect connect = new ShellConnect();
        connect.setName("cratedb-ui-it");
        connect.setType(ShellPrototype.CRATEDB);
        connect.setOsType(ShellPrototype.CRATEDB);
        connect.setHost(endpoint.host() + ":" + endpoint.port());
        connect.setUser(endpoint.user());
        connect.setPassword(endpoint.password());
        connect.setConnectTimeOut(10);
        client = new ShellCrateDBClient(connect);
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
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + TABLE + "\" ("
                + "\"id\" INTEGER PRIMARY KEY, \"name\" TEXT NOT NULL, \"amount\" NUMERIC(18, 4), "
                + "\"memo\" TEXT, \"flag\" BOOLEAN DEFAULT true, \"tags\" ARRAY(TEXT), \"metadata\" OBJECT(DYNAMIC), "
                + "CONSTRAINT \"chk_amount\" CHECK (\"amount\" >= 0), "
                + "INDEX \"" + INDEX + "\" USING FULLTEXT (\"name\") WITH (analyzer = 'standard')) "
                + "WITH (number_of_replicas = '0', column_policy = 'dynamic')");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + TABLE + "\" "
                + "(\"id\", \"name\", \"amount\", \"memo\", \"flag\", \"tags\", \"metadata\") VALUES "
                + "(1, 'alpha', 12.3400, 'memo-a', true, ['a', 'b'], {k = 7, text = 'v'}), "
                + "(2, 'beta', 56.7800, NULL, false, ['c'], {k = 8})");
        client.executeSqlSimple(null, SCHEMA, "REFRESH TABLE \"" + SCHEMA + "\".\"" + TABLE + "\"");
        client.executeSqlSimple(null, SCHEMA, "CREATE VIEW \"" + SCHEMA + "\".\"" + VIEW + "\" AS "
                + "SELECT \"id\", \"name\", \"amount\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\"");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + OPTIONS_TABLE + "\" ("
                + "\"id\" INTEGER PRIMARY KEY, \"name\" TEXT) CLUSTERED INTO 4 SHARDS "
                + "WITH (number_of_replicas = '0', column_policy = 'dynamic')");
        client.executeSqlSimple(null, SCHEMA, "CREATE TABLE \"" + SCHEMA + "\".\"" + COMPLEX_TABLE + "\" ("
                + "\"id\" INTEGER PRIMARY KEY, \"tags\" ARRAY(TEXT), \"nums\" ARRAY(INTEGER), "
                + "\"attrs\" OBJECT(DYNAMIC), \"generated\" INTEGER GENERATED ALWAYS AS 1)");
        client.executeSqlSimple(null, SCHEMA, "INSERT INTO \"" + SCHEMA + "\".\"" + COMPLEX_TABLE + "\" "
                + "(\"id\", \"tags\", \"nums\", \"attrs\") VALUES (1, ['a', 'b'], [1, 2, 3], {k = 7})");
        client.executeSqlSimple(null, SCHEMA, "REFRESH TABLE \"" + SCHEMA + "\".\"" + COMPLEX_TABLE + "\"");
        client.executeSqlSimple(null, OTHER_SCHEMA, "CREATE TABLE \"" + OTHER_SCHEMA + "\".\"" + TABLE
                + "\" (\"id\" INTEGER PRIMARY KEY)");
    }

    @Test
    public void homeTabAndScopedTreeLoadRealObjects() throws Throwable {
        TreeState state = this.openTree();
        runOnFx(() -> {
            assertNotNull("主页标签页未创建", state.pane.getHomeTab());
            ShellCrateDBHomeTab home = state.pane.getHomeTab();
            String version = ((javafx.scene.control.Label) getField(home.controller(), "version")).getText();
            assertNotNull("首页版本未加载", version);
            assertFalse("首页版本为空", version.isBlank());
            return null;
        });
        runOnFx(() -> {
            ShellCrateDBSchemaTreeItem schemaItem = state.schemaItem;
            assertEquals(DBDialect.CRATEDB, schemaItem.getDialect());
            assertNotNull("缺少 Tables 分组", schemaItem.child(ShellDBTablesTreeItem.class));
            assertNotNull("缺少 Views 分组", schemaItem.child(ShellDBViewsTreeItem.class));
            assertNotNull("缺少 Queries 分组", schemaItem.child(ShellDBQueriesTreeItem.class));
            ShellCrateDBTableTreeItem scopedTable = state.treeView.findTableItem(schemaItem, TABLE);
            ShellCrateDBTableTreeItem otherTable = state.treeView.findTableItem(state.otherSchemaItem, TABLE);
            assertNotNull("当前 schema 未找到表", scopedTable);
            assertNotNull("第二个 schema 未找到同名表", otherTable);
            assertFalse("同名表跨 schema 查找串库", scopedTable == otherTable);
            ShellCrateDBRootTreeItem root = state.treeView.root();
            assertNotNull("根节点未加载 schema", root.schemaItem(SCHEMA));
            assertNotNull("根节点未加载第二个 schema", root.schemaItem(OTHER_SCHEMA));
            assertNotNull("无显式作用域时应回退到非系统 schema", root.schemaItem(null));
            assertFalse("无显式作用域时不应选择系统 schema",
                    root.schemaItem(null).schema().equalsIgnoreCase("information_schema")
                            || root.schemaItem(null).schema().equalsIgnoreCase("sys"));
            assertNotNull("视图节点未加载", state.treeView.findViewItem(schemaItem, VIEW));
            assertFalse("索引未加载", schemaItem.selectIndexes().isEmpty());
            List<ShellDBTableSubKind> tableGroups = new ArrayList<>();
            for (Object child : scopedTable.unfilteredChildren()) {
                if (child instanceof ShellDBTableSubGroupTreeItem group) {
                    tableGroups.add(group.kind());
                }
            }
            assertEquals("CrateDB 表树应显示字段、索引与检查约束分组",
                    List.of(ShellDBTableSubKind.FIELD, ShellDBTableSubKind.INDEX, ShellDBTableSubKind.CHECK),
                    tableGroups);
            return null;
        });
    }

    @Test
    public void tableDesignLoadsColumnsIndexesChecksOptionsAndSavesOptions() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.schemaItem, TABLE);
        AtomicReference<DBTableAlertParam> paramRef = new AtomicReference<>();
        AtomicReference<String> previewRef = new AtomicReference<>();
        runOnFx(() -> {
            assertFalse("打开已有表被错误标脏", Boolean.TRUE.equals(getField(controller, "unsaved")));
            TabPane tabPane = (TabPane) getField(controller, "tabPane");
            List<String> tabIds = new ArrayList<>();
            for (Tab tab : tabPane.getTabs()) {
                tabIds.add(tab.getId());
            }
            assertTrue("CrateDB 应保留字段页签: " + tabIds, tabIds.contains("columnTab"));
            assertTrue("CrateDB 应保留索引页签: " + tabIds, tabIds.contains("indexTab"));
            assertTrue("CrateDB 支持检查约束，应保留检查页签: " + tabIds, tabIds.contains("checkTab"));
            assertFalse("CrateDB 不支持外键，应隐藏外键页签: " + tabIds, tabIds.contains("foreignKeyTab"));
            assertFalse("CrateDB 不支持触发器，应隐藏触发器页签: " + tabIds, tabIds.contains("triggerTab"));
            assertFalse("CrateDB 不支持表注释，应隐藏注释页签: " + tabIds, tabIds.contains("commentTab"));

            DBStatusTableView columnView = (DBStatusTableView) getField(controller, "columnTable");
            assertTrue("表设计未加载字段", columnView.getItems().size() >= 6);
            DBStatusTableView indexView = (DBStatusTableView) getField(controller, "indexTable");
            assertEquals("表设计应加载一个索引", 1, indexView.getItems().size());
            DBStatusTableView checkView = (DBStatusTableView) getField(controller, "checkTable");
            assertEquals("表设计应加载一个检查约束", 1, checkView.getItems().size());

            Object options = getField(controller, "options");
            assertTrue("未加载 CrateDB 专用表选项面板", options instanceof ShellCrateDBTableOptionsController);
            ShellCrateDBTableOptionsController optionsController = (ShellCrateDBTableOptionsController) options;
            FXTextField replicas = (FXTextField) getField(optionsController, "numberOfReplicas");
            FXTextField policy = (FXTextField) getField(optionsController, "columnPolicy");
            FXTextField shards = (FXTextField) getField(optionsController, "numberOfShards");
            assertEquals("副本数未回填", "0", replicas.getTextTrim());
            assertEquals("列策略未回填", "dynamic", policy.getTextTrim());
            shards.setText("5");
            DBTableAlertParam param = (DBTableAlertParam) invoke(controller, "alertParam");
            paramRef.set(param);
            invoke(controller, "initPreview");
            previewRef.set((String) invoke(getField(controller, "preview"), "getTextTrim"));
            return null;
        });
        assertTrue("修改分片数预览缺少 INTO 5 SHARDS: " + previewRef.get(),
                previewRef.get().toUpperCase(Locale.ROOT).contains("INTO 5 SHARDS"));
        client.alertTable(paramRef.get());
        DBTableSelectParam select = new DBTableSelectParam(null, SCHEMA);
        select.setTableName(TABLE);
        DBTable updated = client.selectTable(select);
        assertNotNull(updated);
        String ddl = client.showCreateTable(updated);
        assertTrue("分片数修改未落库: " + ddl, ddl.toUpperCase(Locale.ROOT).contains("INTO 5 SHARDS"));
        assertTrue("表索引应保留: " + ddl, ddl.contains(INDEX));
        assertTrue("检查约束应保留: " + ddl, ddl.toUpperCase(Locale.ROOT).contains("CHECK"));
        assertEquals("重建表不应丢数据", 2L, rowCount(TABLE));

        ShellDBTableDesignTabController reopened = this.openTableDesign(state.schemaItem, TABLE);
        runOnFx(() -> {
            ShellCrateDBTableOptionsController options =
                    (ShellCrateDBTableOptionsController) getField(reopened, "options");
            FXTextField shards = (FXTextField) getField(options, "numberOfShards");
            assertEquals("重新打开设计页未回读分片数", "5", shards.getTextTrim());
            return null;
        });
    }

    @Test
    public void tableDesignIndexCandidatesExcludeNonStringColumnsAndRejectInvalidIndex() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.schemaItem, TABLE);
        AtomicReference<DBTableAlertParam> paramRef = new AtomicReference<>();
        runOnFx(() -> {
            DBStatusTableView indexView = (DBStatusTableView) getField(controller, "indexTable");
            assertEquals("表设计应加载一个索引", 1, indexView.getItems().size());
            CrateDBIndex loadedIndex = (CrateDBIndex) indexView.getItems().get(0);
            ShellDBIndexFieldTextFiled field = loadedIndex.getColumnControl();
            List<?> candidates = (List<?>) getField(field, "columnList");
            List<String> names = new ArrayList<>();
            for (Object candidate : candidates) {
                names.add(((DBColumn) candidate).getName());
            }
            assertTrue("索引字段候选应包含 TEXT 列 name: " + names, names.contains("name"));
            assertTrue("索引字段候选应包含 TEXT 列 memo: " + names, names.contains("memo"));
            assertFalse("索引字段候选不应包含 INTEGER 列 id: " + names, names.contains("id"));
            assertFalse("索引字段候选不应包含 NUMERIC 列 amount: " + names, names.contains("amount"));
            assertFalse("索引字段候选不应包含 BOOLEAN 列 flag: " + names, names.contains("flag"));
            assertFalse("索引字段候选不应包含 ARRAY 列 tags: " + names, names.contains("tags"));
            assertFalse("索引字段候选不应包含 OBJECT 列 metadata: " + names, names.contains("metadata"));

            // 模拟绕过/旧数据中存在的非法索引，验证 UI 保存链路在真正重建表前拦截
            CrateDBIndex badIndex = new CrateDBIndex("idx_ui_bad_int");
            badIndex.setMethod("FULLTEXT");
            badIndex.setTableName(TABLE);
            badIndex.setSchema(SCHEMA);
            badIndex.setCreated(true);
            badIndex.addColumn("id");
            indexView.getItems().add(badIndex);
            paramRef.set((DBTableAlertParam) invoke(controller, "alertParam"));
            return null;
        });
        ShellException error = assertThrows(ShellException.class, () -> client.alertTable(paramRef.get()));
        assertTrue("非法索引应被保存前校验拦截并指出列类型: " + error.getMessage(),
                error.getMessage().contains("idx_ui_bad_int")
                        && error.getMessage().contains("\"id\"")
                        && error.getMessage().contains("INTEGER")
                        && error.getMessage().contains("TEXT or VARCHAR without length"));
        DBTableSelectParam select = new DBTableSelectParam(null, SCHEMA);
        select.setTableName(TABLE);
        DBTable table = client.selectTable(select);
        String ddl = client.showCreateTable(table);
        assertTrue("失败保存不应破坏原索引: " + ddl, ddl.toUpperCase(Locale.ROOT).contains("FULLTEXT")
                && ddl.contains(INDEX));
        assertFalse("失败保存不应写入非法索引: " + ddl, ddl.contains("idx_ui_bad_int"));
        assertTrue("失败保存不应改变字段类型: " + ddl, ddl.contains("\"name\" TEXT"));
        assertEquals("失败保存不应丢失数据", 2L, rowCount(TABLE));
    }

    @Test
    public void tableDesignLoadsGeneratedColumnAndCheckMetadata() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.schemaItem, COMPLEX_TABLE);
        runOnFx(() -> {
            DBStatusTableView columnView = (DBStatusTableView) getField(controller, "columnTable");
            CrateDBColumn generated = null;
            for (Object item : columnView.getItems()) {
                if (item instanceof CrateDBColumn column && "generated".equalsIgnoreCase(column.getName())) {
                    generated = column;
                    break;
                }
            }
            assertNotNull("表设计未加载生成列", generated);
            assertTrue("生成列标记未识别", generated.isGenerated());
            assertTrue("生成列表达式未解析: " + generated.getGeneratedExpression(),
                    generated.getGeneratedExpression() != null
                            && generated.getGeneratedExpression().contains("1"));
            return null;
        });
    }

    @Test
    public void viewDesignLoadsDefinitionSavesAndHidesUnsupportedTabs() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBViewDesignTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            TestableViewDesignTab tab = new TestableViewDesignTab();
            tab.loadForTest();
            ShellDBViewDesignTabController controller = tab.controllerForTest();
            CrateDBView view = new CrateDBView();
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
            assertFalse("CrateDB 视图不应显示注释页签",
                    tabPane.getTabs().contains(getField(controller, "commentTab")));
            assertFalse("CrateDB 视图不应显示空白高级页签",
                    tabPane.getTabs().contains(getField(controller, "advancedTab")));
            Editor definitionEditor = (Editor) getField(controller, "definition");
            String definition = definitionEditor.getTextTrim();
            assertNotNull(definition);
            assertTrue("视图定义未回填 SELECT: " + definition,
                    definition.toUpperCase(Locale.ROOT).contains("SELECT"));
            definitionEditor.text("SELECT \"id\", \"name\" FROM \"" + SCHEMA + "\".\"" + TABLE
                    + "\" WHERE \"amount\" > 20");
            invoke(controller, "initPreview");
            String preview = ((Editor) getField(controller, "preview")).getTextTrim();
            assertTrue("视图预览缺少 CREATE OR REPLACE VIEW: " + preview,
                    preview.toUpperCase(Locale.ROOT).contains("CREATE OR REPLACE VIEW"));
            DBView temp = (DBView) invoke(controller, "tempData");
            state.schemaItem.designAlertView(temp);
            return null;
        });
        DBView saved = client.selectView(new DBViewSelectParam(null, SCHEMA, VIEW));
        assertNotNull("视图保存后不存在", saved);
        assertTrue("视图定义未写入条件: " + saved.getDefinition(),
                saved.getDefinition() != null && saved.getDefinition().contains("amount"));
        assertEquals("修改视图不应改变底层数据", 2L, rowCount(TABLE));
        assertEquals("视图应可查询", "1", client.queryString(null, SCHEMA,
                "SELECT COUNT(*) FROM \"" + SCHEMA + "\".\"" + VIEW + "\""));
    }

    @Test
    public void recordTabLoadsEditsAddsAndDeletesRows() throws Throwable {
        TreeState state = this.openTree();
        ShellCrateDBTableTreeItem tableItem = runOnFx(() ->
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
            invoke(controller, "initChangeListener", target);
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
            fresh.putValue("memo", "from-ui");
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("新增记录未落库", 1L, countWhere("id = 3 AND name = 'ui-new'"));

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
            invoke(controller, "deleteRecords", List.of(row));
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("删除记录未落库", 0L, countWhere("id = 3"));
        assertEquals("剩余行数不正确", 2L, rowCount(TABLE));
    }

    @Test
    public void viewRecordTabEditsSimpleViewThroughBaseTable() throws Throwable {
        TreeState state = this.openTree();
        ShellDBViewTreeItem<?, ?, ?, ?> viewItem = runOnFx(() ->
                state.treeView.findViewItem(state.schemaItem, VIEW));
        assertNotNull("视图节点未加载", viewItem);
        assertTrue("单表字段投影视图应可映射到基表编辑", runOnFx(viewItem::isUpdatable));
        ShellRecordTarget target = ShellRecordTargets.of(viewItem);
        assertNotNull(target);
        assertTrue("视图记录目标应可编辑", target.editable());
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
            invoke(controller, "initChangeListener", target);
            List<DBRecord> items = recordItems(controller);
            assertEquals("视图记录页应加载 2 行", 2, items.size());
            assertNotNull("视图记录应标记主键", target.primaryKey());
            assertEquals("id", target.primaryKey().getName());

            invoke(controller, "addRecord");
            assertEquals(3, recordItems(controller).size());
            DBRecord fresh = recordItems(controller).getLast();
            fresh.putValue("id", 3);
            fresh.putValue("name", "ui-view-new");
            fresh.putValue("amount", new BigDecimal("99.9900"));
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("通过视图新增记录未写入基表", 1L, countWhere("id = 3 AND name = 'ui-view-new'"));

        runOnFx(() -> {
            DBRecord first = recordItems(controller).stream()
                    .filter(r -> "1".equals(String.valueOf(r.getValue("id"))))
                    .findFirst().orElseThrow();
            DBRecordProperty nameProp = (DBRecordProperty) first.getProperties().get("name");
            assertNotNull("视图记录缺少 name 属性", nameProp);
            nameProp.set("alpha-view-ui");
            nameProp.setChanged(true);
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("通过视图编辑记录未写入基表", 1L, countWhere("name = 'alpha-view-ui'"));

        runOnFx(() -> {
            DBRecord row = recordItems(controller).stream()
                    .filter(r -> "2".equals(String.valueOf(r.getValue("id"))))
                    .findFirst().orElseThrow();
            invoke(controller, "deleteRecords", List.of(row));
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("通过视图删除记录未写入基表", 0L, countWhere("id = 2"));
        assertEquals("剩余行数不正确", 2L, rowCount(TABLE));
    }

    @Test
    public void wildcardViewWithGeneratedAndObjectColumnsIsEditable() throws Throwable {
        String viewName = "v_complex_all";
        client.executeSqlSimple(null, SCHEMA, "CREATE VIEW \"" + SCHEMA + "\".\"" + viewName + "\" AS "
                + "SELECT * FROM \"" + SCHEMA + "\".\"" + COMPLEX_TABLE + "\"");
        TreeState state = this.openTree();
        ShellDBViewTreeItem<?, ?, ?, ?> viewItem = runOnFx(() ->
                state.treeView.findViewItem(state.schemaItem, viewName));
        assertNotNull("视图节点未加载", viewItem);
        assertTrue("SELECT * 单表视图应可映射到基表编辑", runOnFx(viewItem::isUpdatable));
        ShellRecordTarget target = ShellRecordTargets.of(viewItem);
        assertNotNull(target);
        assertTrue("视图记录目标应可编辑", target.editable());
        AtomicReference<ShellDBRecordTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            List<? extends DBColumn> columns = target.columns();
            DBColumn pk = target.primaryKey();
            assertNotNull("视图应标记基表主键列", pk);
            assertEquals("id", pk.getName());
            DBColumn generated = columns.stream()
                    .filter(column -> "generated".equals(column.getName()))
                    .findFirst().orElseThrow();
            assertTrue("基表生成列在视图中应保持只读", generated.isGenerated());
            assertFalse("基表生成列不应被标记为主键", generated.isPrimaryKey());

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
            invoke(controller, "initChangeListener", target);
            List<DBRecord> items = recordItems(controller);
            assertEquals("视图记录页应加载 1 行", 1, items.size());
            DBRecord row = items.getFirst();
            assertEquals("1", String.valueOf(row.getValue("generated")));
            DBRecordProperty attrsProp = (DBRecordProperty) row.getProperties().get("attrs");
            ((FXTextField) attrsProp.getValue()).setText("{\"k\": 11}");
            attrsProp.setChanged(true);
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        DBRecordSelectParam<DBColumn, ?> param = new DBRecordSelectParam<>(null, SCHEMA, COMPLEX_TABLE);
        DBRecord reloaded = client.<DBRecord>selectRecords(param).getFirst();
        assertEquals(Map.of("k", 11), reloaded.getValue("attrs"));
    }

    @Test
    public void aliasedFilteredViewEditsMappedColumnsAndKeepsComputedColumnReadonly() throws Throwable {
        String viewName = "v_order_alias";
        client.executeSqlSimple(null, SCHEMA, "CREATE VIEW \"" + SCHEMA + "\".\"" + viewName + "\" AS "
                + "SELECT \"id\" AS \"vid\", \"name\" AS \"vname\", \"amount\" * 2 AS \"doubled\" "
                + "FROM \"" + SCHEMA + "\".\"" + TABLE + "\" WHERE \"name\" <> 'skip'");
        TreeState state = this.openTree();
        ShellDBViewTreeItem<?, ?, ?, ?> viewItem = runOnFx(() ->
                state.treeView.findViewItem(state.schemaItem, viewName));
        assertNotNull("视图节点未加载", viewItem);
        assertTrue("带过滤、字段别名和计算列的单表视图应可映射编辑", runOnFx(viewItem::isUpdatable));
        ShellRecordTarget target = ShellRecordTargets.of(viewItem);
        assertNotNull(target);
        assertTrue("视图记录目标应可编辑", target.editable());
        AtomicReference<ShellDBRecordTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            List<? extends DBColumn> columns = target.columns();
            DBColumn pk = target.primaryKey();
            assertNotNull("视图主键应映射到基表主键", pk);
            assertEquals("vid", pk.getName());
            DBColumn doubled = columns.stream()
                    .filter(column -> "doubled".equals(column.getName()))
                    .findFirst().orElseThrow();
            assertTrue("计算列在视图中应为只读生成列", doubled.isGenerated());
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
            invoke(controller, "initChangeListener", target);
            assertEquals(2, recordItems(controller).size());
            invoke(controller, "addRecord");
            DBRecord fresh = recordItems(controller).getLast();
            fresh.putValue("vid", 3);
            fresh.putValue("vname", "ui-view-alias");
            fresh.putValue("doubled", new BigDecimal("10.0000"));
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("通过别名视图新增记录未写入基表", 1L, countWhere("id = 3 AND name = 'ui-view-alias'"));

        runOnFx(() -> {
            DBRecord first = recordItems(controller).stream()
                    .filter(r -> "1".equals(String.valueOf(r.getValue("vid"))))
                    .findFirst().orElseThrow();
            DBRecordProperty nameProp = (DBRecordProperty) first.getProperties().get("vname");
            assertNotNull(nameProp);
            nameProp.set("alpha-alias-ui");
            nameProp.setChanged(true);
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("通过别名视图编辑记录未写入基表", 1L, countWhere("name = 'alpha-alias-ui'"));
        assertEquals("计算列不应写回基表", 1L, countWhere("id = 1 AND amount = 12.3400"));
    }

    @Test
    public void aggregatedViewStaysReadonly() throws Throwable {
        String viewName = "v_order_agg";
        client.executeSqlSimple(null, SCHEMA, "CREATE VIEW \"" + SCHEMA + "\".\"" + viewName + "\" AS "
                + "SELECT \"name\", count(*) AS \"cnt\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\" GROUP BY \"name\"");
        TreeState state = this.openTree();
        ShellDBViewTreeItem<?, ?, ?, ?> viewItem = runOnFx(() ->
                state.treeView.findViewItem(state.schemaItem, viewName));
        assertNotNull("视图节点未加载", viewItem);
        assertFalse("聚合视图应保持只读", runOnFx(viewItem::isUpdatable));
        ShellRecordTarget target = ShellRecordTargets.of(viewItem);
        assertNotNull(target);
        assertFalse("聚合视图记录目标不应可编辑", target.editable());
    }

    @Test
    public void recordTabDisplaysAndUpdatesComplexValues() throws Throwable {
        TreeState state = this.openTree();
        ShellCrateDBTableTreeItem tableItem = runOnFx(() ->
                state.treeView.findTableItem(state.schemaItem, COMPLEX_TABLE));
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
            invoke(controller, "initChangeListener", target);
            List<DBRecord> items = recordItems(controller);
            assertEquals(1, items.size());
            DBRecord row = items.getFirst();
            assertEquals(List.of("a", "b"), row.getValue("tags"));
            assertEquals(List.of(1, 2, 3), row.getValue("nums"));
            assertEquals(Map.of("k", 7), row.getValue("attrs"));
            assertEquals("1", String.valueOf(row.getValue("generated")));
            String numsText = ((FXTextField) ((DBRecordProperty) row.getProperties().get("nums"))
                    .getValue()).getText();
            assertTrue(numsText, numsText.replaceAll("\\s+", "").contains("[1,2,3]"));
            DBRecordProperty numsProp = (DBRecordProperty) row.getProperties().get("nums");
            ((FXTextField) numsProp.getValue()).setText("[7, 8, 9]");
            numsProp.setChanged(true);
            DBRecordProperty attrsProp = (DBRecordProperty) row.getProperties().get("attrs");
            ((FXTextField) attrsProp.getValue()).setText("{\"k\": 9}");
            attrsProp.setChanged(true);
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        DBRecordSelectParam<DBColumn, ?> param = new DBRecordSelectParam<>(null, SCHEMA, COMPLEX_TABLE);
        DBRecord reloaded = client.<DBRecord>selectRecords(param).getFirst();
        assertEquals(List.of(7, 8, 9), reloaded.getValue("nums"));
        assertEquals(Map.of("k", 9), reloaded.getValue("attrs"));
    }

    @Test
    public void queryTabExecutesSqlAndRendersResult() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBQueryMainTabController> controllerRef = new AtomicReference<>();
        String sql = "SELECT \"id\", \"name\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\" ORDER BY \"id\"";
        runOnFx(() -> {
            state.pane.openQuery(null, state.schemaItem);
            ShellDBQueryMainTab tab = state.pane.getTab(ShellDBQueryMainTab.class);
            assertNotNull("查询标签页未创建", tab);
            ShellDBQueryMainTabController controller = tab.controller();
            assertTrue("查询编辑器不是 CrateDB 实现",
                    getField(controller, "queryArea") instanceof ShellCrateDBQueryEditor);
            assertEquals(DBDialect.CRATEDB, controller.getTarget().getDialect());
            ((Editor) getField(controller, "queryArea")).text(sql);
            controllerRef.set(controller);
            return null;
        });
        ShellDBQueryMainTabController controller = controllerRef.get();
        runInBackground(() -> {
            Method method = findMethod(controller.getClass(), "doRun", String.class);
            method.setAccessible(true);
            method.invoke(controller, sql);
        });
        runOnFx(() -> {
            TabPane resultTabs = (TabPane) getField(controller, "resultTabPane");
            assertEquals("查询结果应渲染信息页 + 结果页", 2, resultTabs.getTabs().size());
            assertNotNull(getField(controller, "infoTab"));
            return null;
        });
    }

    @Test
    public void queryResultTabUpdatesRecordWithPrimaryKey() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBQueryMainTabController> controllerRef = new AtomicReference<>();
        String sql = "SELECT \"id\", \"name\", \"amount\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\" ORDER BY \"id\"";
        runOnFx(() -> {
            state.pane.openQuery(null, state.schemaItem);
            ShellDBQueryMainTab tab = state.pane.getTab(ShellDBQueryMainTab.class);
            ShellDBQueryMainTabController controller = tab.controller();
            ((Editor) getField(controller, "queryArea")).text(sql);
            controllerRef.set(controller);
            return null;
        });
        ShellDBQueryMainTabController controller = controllerRef.get();
        runInBackground(() -> {
            Method method = findMethod(controller.getClass(), "doRun", String.class);
            method.setAccessible(true);
            method.invoke(controller, sql);
        });
        runOnFx(() -> {
            TabPane resultTabs = (TabPane) getField(controller, "resultTabPane");
            assertEquals(2, resultTabs.getTabs().size());
            assertTrue(resultTabs.getTabs().get(1) instanceof ShellDBQuerySelectTab);
            ShellDBQuerySelectTabController selectController =
                    ((ShellDBQuerySelectTab) resultTabs.getTabs().get(1)).controller();
            DBQueryResult result = (DBQueryResult) getField(selectController, "result");
            assertTrue("查询结果应可更新", result.isUpdatable());
            assertNotNull("查询结果应识别主键", result.getPrimaryKey());
            assertEquals("id", result.getPrimaryKey().getName());
            assertTrue(result.getPrimaryKey().isPrimaryKey());
            List<DBRecord> records = queryRecordItems(selectController);
            assertEquals(2, records.size());
            DBRecord row = records.stream()
                    .filter(r -> "1".equals(String.valueOf(r.getValue("id"))))
                    .findFirst().orElseThrow();
            DBRecordProperty nameProp = (DBRecordProperty) row.getProperties().get("name");
            nameProp.set("alpha-query");
            nameProp.setChanged(true);
            assertFalse("查询结果编辑后 apply 应启用",
                    ((Node) getField(selectController, "apply")).isDisable());
            invoke(selectController, "apply");
            return null;
        });
        long deadline = System.currentTimeMillis() + 10000;
        while (System.currentTimeMillis() < deadline) {
            if ("alpha-query".equals(client.queryString(null, SCHEMA,
                    "SELECT \"name\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\" WHERE \"id\" = 1"))) {
                return;
            }
            Thread.sleep(100);
        }
        assertEquals("alpha-query", client.queryString(null, SCHEMA,
                "SELECT \"name\" FROM \"" + SCHEMA + "\".\"" + TABLE + "\" WHERE \"id\" = 1"));
    }

    @Test
    public void terminalTabExecutesSqlAndShowsTables() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBTerminalTab> tabRef = new AtomicReference<>();
        runOnFx(() -> {
            state.pane.openTerminal(state.schemaItem);
            ShellDBTerminalTab tab = state.pane.getTab(ShellDBTerminalTab.class);
            assertNotNull("终端标签页未创建", tab);
            tabRef.set(tab);
            return null;
        });
        ShellDBTerminalTab tab = tabRef.get();
        DBTerminalPane terminal = runOnFx(() -> (DBTerminalPane) getField(tab.controller(), "terminal"));
        assertNotNull(terminal);
        TerminalExecuteResult select = terminal.eval("SELECT count(*) FROM \"" + SCHEMA + "\".\"" + TABLE + "\"");
        assertTrue("终端 SQL 执行失败: " + select.getErrMsg(), select.isSuccess());
        assertTrue("终端输出应包含行数 2: " + select.result(), select.result().contains("2"));
        TerminalExecuteResult show = terminal.eval("show tables");
        assertTrue("终端 show tables 失败: " + show.getErrMsg(), show.isSuccess());
        assertTrue("终端 show tables 应显示当前 schema 的表: " + show.result(), show.result().contains(TABLE));
    }

    @Test
    public void indexDesignLoadsSavesRebuildsRenamesAndCreatesIndex() throws Throwable {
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
                        && definition.contains(INDEX) && definition.contains("FULLTEXT"));
        runOnFx(() -> {
            ((Editor) getField(controller, "definition")).text(definition.replace("'standard'", "'english'"));
            return null;
        });
        runInBackground(() -> invoke(controller, "doSave"));
        DBIndex rebuilt = findIndex(INDEX);
        assertNotNull("重建后索引不存在", rebuilt);
        assertTrue("重建后分析器未更新: " + definitionOf(rebuilt), definitionOf(rebuilt).contains("english"));
        assertEquals("重建索引不应丢数据", 2L, rowCount(TABLE));

        runOnFx(() -> {
            ((Editor) getField(controller, "definition")).text(
                    definition.replace("'standard'", "'english'").replace(INDEX, "idx_ui_renamed"));
            return null;
        });
        runInBackground(() -> invoke(controller, "doSave"));
        assertNull("改名后旧索引仍存在", findIndex(INDEX));
        DBIndex renamed = findIndex("idx_ui_renamed");
        assertNotNull("改名后新索引不存在", renamed);
        assertTrue(definitionOf(renamed).contains("english"));

        AtomicReference<ShellDBIndexDesignTabController> newControllerRef = new AtomicReference<>();
        runOnFx(() -> {
            CrateDBIndex index = (CrateDBIndex) state.schemaItem.newIndex();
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
                    "CREATE INDEX \"idx_ui_new\" ON \"" + SCHEMA + "\".\"" + TABLE + "\" USING PLAIN (\"memo\");");
            return null;
        });
        runInBackground(() -> invoke(newController, "doSave"));
        DBIndex created = findIndex("idx_ui_new");
        assertNotNull("新索引未落库", created);
        assertNotNull("新索引定义未读取到", definitionOf(created));
        assertEquals("新建索引不应丢数据", 2L, rowCount(TABLE));
    }

    // ===== UI 打开与夹具辅助 =====

    private TreeState openTree() throws Throwable {
        AtomicReference<TreeState> stateRef = new AtomicReference<>();
        runOnFx(() -> {
            ShellCrateDBTabPane pane = new ShellCrateDBTabPane();
            pane.setClient(client);
            ShellCrateDBTreeView treeView = new ShellCrateDBTreeView();
            treeView.setClient(client);
            treeView.setTabPane(pane);
            pane.setTreeView(treeView);
            ShellCrateDBRootTreeItem root = treeView.root();
            root.loadChild();
            root.expend();
            ShellCrateDBSchemaTreeItem schemaItem = root.schemaItem(SCHEMA);
            ShellCrateDBSchemaTreeItem otherItem = root.schemaItem(OTHER_SCHEMA);
            assertNotNull("树中缺少测试 schema", schemaItem);
            assertNotNull("树中缺少第二个测试 schema", otherItem);
            stateRef.set(new TreeState(pane, treeView, schemaItem, otherItem));
            return null;
        });
        TreeState state = stateRef.get();
        runOnFx(() -> {
            for (ShellCrateDBSchemaTreeItem item : List.of(state.schemaItem, state.otherSchemaItem)) {
                item.loadChild();
            }
            return null;
        });
        waitUntil(() -> runOnFx(() ->
                state.schemaItem.child(ShellDBTablesTreeItem.class) != null
                        && state.otherSchemaItem.child(ShellDBTablesTreeItem.class) != null));
        runOnFx(() -> {
            for (ShellCrateDBSchemaTreeItem item : List.of(state.schemaItem, state.otherSchemaItem)) {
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

    private ShellDBTableDesignTabController openTableDesign(ShellCrateDBSchemaTreeItem schemaItem,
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

    private static String definitionOf(DBIndex index) {
        return client.selectIndexDefinition(index);
    }

    private static List<DBRecord> recordItems(ShellDBRecordTabController controller) {
        ShellDBRecordTableView<DBRecord> view =
                (ShellDBRecordTableView<DBRecord>) getFieldUnchecked(controller, "recordTable");
        return new ArrayList<>(view.getItems());
    }

    private static List<DBRecord> queryRecordItems(ShellDBQuerySelectTabController controller) {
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
        private final ShellCrateDBTabPane pane;
        private final ShellCrateDBTreeView treeView;
        private final ShellCrateDBSchemaTreeItem schemaItem;
        private final ShellCrateDBSchemaTreeItem otherSchemaItem;

        private TreeState(ShellCrateDBTabPane pane, ShellCrateDBTreeView treeView,
                          ShellCrateDBSchemaTreeItem schemaItem,
                          ShellCrateDBSchemaTreeItem otherSchemaItem) {
            this.pane = pane;
            this.treeView = treeView;
            this.schemaItem = schemaItem;
            this.otherSchemaItem = otherSchemaItem;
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
        }, "cratedb-ui-worker");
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

    private static Object invoke(Object target, String name, Object... args) throws Exception {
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
}
