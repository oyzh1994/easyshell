package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.controller.connect.iris.ShellAddIrisConnectController;
import cn.oyzh.easyshell.controller.connect.iris.ShellUpdateIrisConnectController;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.db.table.ShellDBTableDesignData;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.iris.condition.IrisConditionUtil;
import cn.oyzh.easyshell.iris.object.IrisCheck;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisDatabase;
import cn.oyzh.easyshell.iris.object.IrisForeignKey;
import cn.oyzh.easyshell.iris.object.IrisFunction;
import cn.oyzh.easyshell.iris.object.IrisIndex;
import cn.oyzh.easyshell.iris.object.IrisProcedure;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordProperty;
import cn.oyzh.easyshell.iris.object.IrisRoutineParam;
import cn.oyzh.easyshell.iris.object.IrisSchema;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.iris.object.IrisTrigger;
import cn.oyzh.easyshell.iris.object.IrisView;
import cn.oyzh.easyshell.query.iris.ShellIrisExecuteResult;
import cn.oyzh.easyshell.query.iris.ShellIrisQueryEditor;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTabController;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBFunctionDesignTabController;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBProcedureDesignTabController;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.easyshell.tabs.iris.ShellIrisTab;
import cn.oyzh.easyshell.tabs.iris.ShellIrisTabController;
import cn.oyzh.easyshell.tabs.iris.ShellIrisTabPane;
import cn.oyzh.easyshell.tabs.iris.function.ShellIrisFunctionAdvancedController;
import cn.oyzh.easyshell.tabs.iris.home.ShellIrisHomeTab;
import cn.oyzh.easyshell.tabs.iris.home.ShellIrisHomeTabController;
import cn.oyzh.easyshell.tabs.iris.procedure.ShellIrisProcedureAdvancedController;
import cn.oyzh.easyshell.tabs.iris.table.ShellIrisTableColumnExtraController;
import cn.oyzh.easyshell.tabs.iris.table.ShellIrisTableOptionsController;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.iris.ShellIrisTreeView;
import cn.oyzh.easyshell.trees.iris.database.ShellIrisDatabaseTreeItem;
import cn.oyzh.easyshell.trees.iris.schema.ShellIrisSchemaTreeItem;
import cn.oyzh.easyshell.util.db.ShellDBParamModeUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisColumnUtil;
import cn.oyzh.easyshell.util.iris.ShellIrisRecordUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.plus.gui.text.field.BooleanTextFiled;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverRegistry;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.database.IrisSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.control.TreeItem;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
 * InterSystems IRIS 专用协议 GUI 与页面设计全细节真库集成测试。
 * <p>覆盖图标/SVG 资源约束、连接引导、专用连接页默认值与主机拼接、全部专用 FXML 加载、
 * 列额外信息能力显隐与自增行为、表选项面板、统一表设计页（注释页签隐藏、SQL 预览真库执行、dirty 追踪）、
 * 模式树分组与工厂方法、例程高级页签隐藏、参数模式、主 TabPane/主页/查询结果开页语义与查询编辑器。</p>
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisDesignAndUiIntegrationTest {

    private static final String NS = "USER";

    private static final String SCH = "IRS_UI";

    private static final String BASE_TABLE = "T_UI_BOOK";

    private static ShellIrisClient client;

    private static ShellConnect connect;

    @BeforeClass
    public static void setUpClass() throws Throwable {
        startJavaFx();
        ShellJdbcDriverContext.initialize();
        ensureIrisDriverInstalled();
        ShellIrisColumnUtil.init();
        IrisConditionUtil.ensureRegistered();
        connect = new ShellConnect();
        connect.setId("iris-ui-" + UUID.randomUUID());
        connect.setType("Iris");
        connect.setOsType("Iris");
        connect.setHost("127.0.0.1:11972");
        connect.setDatabase(NS);
        connect.setUser("_SYSTEM");
        connect.setPassword("Iris#Pass2026");
        connect.setConnectTimeOut(15);
        ShellDBProviderConfig.select(connect, "iris-jdbc", "3.11.1", JdbcDriverVersion.SOURCE_REMOTE);
        client = new ShellIrisClient(connect);
        client.start(30000);
        client.executeSqlList(NS, null, List.of(
                "DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE",
                "CREATE SCHEMA \"" + SCH + "\""));
        client.executeSqlList(NS, SCH, List.of(
                "CREATE TABLE \"" + SCH + "\".\"" + BASE_TABLE + "\" (\"ID\" INTEGER NOT NULL AUTO_INCREMENT, \"NAME\" VARCHAR(100) NOT NULL %Description '图书名称', PRIMARY KEY (\"ID\"))",
                "INSERT INTO \"" + SCH + "\".\"" + BASE_TABLE + "\" (\"NAME\") VALUES ('iris-a')",
                "CREATE VIEW \"" + SCH + "\".\"V_UI_BOOK\" AS SELECT \"ID\", \"NAME\" FROM \"" + SCH + "\".\"" + BASE_TABLE + "\""));
    }

    @AfterClass
    public static void tearDownClass() throws Exception {
        if (client != null) {
            try {
                client.executeSql(NS, SCH, "DROP SCHEMA IF EXISTS \"" + SCH + "\" CASCADE");
            } catch (Exception ignored) {
            }
            client.close();
            client = null;
        }
    }

    @Test
    public void u01IconGlyphSvgAndMainTabContracts() throws Exception {
        runFx(() -> {
            IrisSVGGlyph glyph = new IrisSVGGlyph();
            assertNotNull(glyph.getUrl());
            assertTrue(glyph.getUrl().endsWith("iris.svg"));
            assertTrue(new IrisSVGGlyph("22").getUrl().endsWith("iris.svg"));
            assertTrue(ShellOsTypeComboBox.getGlyph("iris") instanceof IrisSVGGlyph);
            assertEquals("Iris", ShellPrototype.IRIS);
            return null;
        });
        try (InputStream in = IrisSVGGlyph.class.getResourceAsStream("/fx-svg/database/iris.svg")) {
            assertNotNull("iris.svg resource must exist", in);
            String svg = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(svg.contains("<path"));
            assertFalse("SVGLoader only parses path nodes", svg.contains("<rect") || svg.contains("<circle") || svg.contains("<g "));
        }
        ShellIrisTab tab = new ShellIrisTab();
        assertNotNull(tab.getTabId());
        assertNotNull(tab.getToolsFunc());
    }

    @Test
    public void u02GuidanceCardAndConnectPagesDefaults() throws Exception {
        runFx(() -> {
            Object guidCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/shellAddConnectGuid.fxml").getController();
            @SuppressWarnings("unchecked")
            Map<String, Node> cards = (Map<String, Node>) getField(guidCtrl, "cards");
            assertTrue("Guidance controller cards map must be populated", cards.size() > 20);
            Node card = cards.get("iris");
            assertNotNull("Guidance page must contain iris card", card);
            assertTrue("Iris card must render IrisSVGGlyph", subtreeHasIrisGlyph(card));
            assertTrue(subtreeHasText(card, "IRIS"));

            Object addCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/iris/shellAddIrisConnect.fxml").getController();
            assertEquals(ShellAddIrisConnectController.class.getName(), addCtrl.getClass().getName());
            Object hostPort = getField(addCtrl, "hostPort");
            Object database = getField(addCtrl, "database");
            Object connectTimeOut = getField(addCtrl, "connectTimeOut");
            assertEquals("1972", String.valueOf(call0(hostPort, "getValue")));
            assertEquals("USER", call0(database, "getText"));
            assertEquals("5", String.valueOf(call0(connectTimeOut, "getValue")));

            Object hostIp = getField(addCtrl, "hostIp");
            call1(hostIp, "setText", String.class, "127.0.0.1");
            call1(hostPort, "setText", String.class, "11972");
            Object host = invoke(addCtrl, "getHost", new Class<?>[0]);
            assertEquals("127.0.0.1:11972", host);
            assertNotNull(getField(addCtrl, "driverPane"));

            Object updateCtrl = FXMLLoaderExt.loadFromUrl("/fxml/connect/iris/shellUpdateIrisConnect.fxml").getController();
            assertEquals(ShellUpdateIrisConnectController.class.getName(), updateCtrl.getClass().getName());
            setField(updateCtrl, "shellConnect", connect);
            assertEquals(connect, getField(updateCtrl, "shellConnect"));
            assertEquals("1972", String.valueOf(call0(getField(updateCtrl, "hostPort"), "getValue")));
            return null;
        });
    }

    @Test
    public void u03DedicatedAndSharedFxmlLoadWithExpectedControllers() throws Exception {
        String[][] pages = {
                {"/fxml/connect/iris/shellAddIrisConnect.fxml", ShellAddIrisConnectController.class.getName()},
                {"/fxml/connect/iris/shellUpdateIrisConnect.fxml", ShellUpdateIrisConnectController.class.getName()},
                {"/tabs/iris/shellIrisTab.fxml", ShellIrisTabController.class.getName()},
                {"/tabs/iris/home/shellIrisHomeTab.fxml", ShellIrisHomeTabController.class.getName()},
                {"/tabs/iris/function/shellIrisFunctionAdvanced.fxml", ShellIrisFunctionAdvancedController.class.getName()},
                {"/tabs/iris/procedure/shellIrisProcedureAdvanced.fxml", ShellIrisProcedureAdvancedController.class.getName()},
                {"/tabs/iris/table/shellIrisTableColumnExtra.fxml", ShellIrisTableColumnExtraController.class.getName()},
                {"/tabs/iris/table/shellIrisTableOptions.fxml", ShellIrisTableOptionsController.class.getName()},
                {"/tabs/db/table/shellDBTableDesignTab.fxml", ShellDBTableDesignTabController.class.getName()},
                {"/tabs/db/routine/shellDBFunctionDesignTab.fxml", ShellDBFunctionDesignTabController.class.getName()},
                {"/tabs/db/routine/shellDBProcedureDesignTab.fxml", ShellDBProcedureDesignTabController.class.getName()}
        };
        for (String[] page : pages) {
            Object controller = runFx(() -> FXMLLoaderExt.loadFromUrl(page[0]).getController());
            assertNotNull("Controller missing for " + page[0], controller);
            assertEquals("Controller mismatch for " + page[0], page[1], controller.getClass().getName());
        }
        assertNull("IRIS view has no unsupported advanced FXML",
                getClass().getResource("/tabs/iris/view/shellIrisViewAdvanced.fxml"));
    }

    @Test
    public void u04ColumnExtraPanelHidesUnsupportedAndHandlesAutoIncrement() throws Exception {
        runFx(() -> {
            ShellIrisTableColumnExtraController ctrl = loadController("/tabs/iris/table/shellIrisTableColumnExtra.fxml");
            IrisColumn col = new IrisColumn();
            col.setName("ID");
            col.setSchema(SCH);
            col.setTableName(BASE_TABLE);
            col.setType("INTEGER");
            col.setCreated(true);
            ctrl.init(col, client);

            assertFalse(box(ctrl, "columnKindBox").isVisible());
            assertFalse(box(ctrl, "unsignedBox").isVisible());
            assertFalse(box(ctrl, "currentTimestampBox").isVisible());
            assertFalse(box(ctrl, "primaryKeySizeBox").isVisible());
            assertFalse(box(ctrl, "valueBox").isVisible());
            assertFalse(box(ctrl, "generatedExpressionBox").isVisible());
            assertTrue(box(ctrl, "defaultValueBox").isVisible());
            assertTrue(box(ctrl, "autoIncrementBox").isVisible());
            assertFalse(Boolean.TRUE.equals(call0(getField(ctrl, "autoIncrement"), "isDisable")));

            Object autoBox = getField(ctrl, "autoIncrement");
            call1(autoBox, "setSelected", boolean.class, true);
            invoke(ctrl, "apply", new Class<?>[0]);
            assertTrue(col.isAutoIncrement());
            assertEquals("AUTO_INCREMENT", col.getAutoIncrementType());
            call1(autoBox, "setSelected", boolean.class, false);
            invoke(ctrl, "apply", new Class<?>[0]);
            assertFalse(col.isAutoIncrement());

            col.setCreated(false);
            ctrl.init(col, client);
            assertFalse(box(ctrl, "autoIncrementBox").isVisible());

            col.setAutoIncrement(true);
            ctrl.init(col, client);
            assertTrue(box(ctrl, "autoIncrementBox").isVisible());
            assertTrue(Boolean.TRUE.equals(call0(getField(ctrl, "autoIncrement"), "isDisable")));

            col.setAutoIncrement(false);
            col.setCreated(true);
            ctrl.init(col, client);
            col.setType("VARCHAR");
            col.setSize(80);
            assertFalse(box(ctrl, "autoIncrementBox").isVisible());
            col.setType("NUMERIC");
            col.setSize(16);
            assertTrue(box(ctrl, "autoIncrementBox").isVisible());
            col.setType("VARCHAR");
            col.setSize(80);
            assertFalse(box(ctrl, "autoIncrementBox").isVisible());

            Object defaultField = getField(ctrl, "defaultValue");
            call1(defaultField, "setText", String.class, "'book'");
            invoke(ctrl, "apply", new Class<?>[0]);
            assertFalse(col.isGenerated());
            assertFalse(col.isAutoIncrement());
            assertNotNull(col.getDefaultValue());
            assertTrue(String.valueOf(col.getDefaultValue()).contains("book"));
            return null;
        });
    }

    @Test
    public void u05TableOptionsAndTargetCapabilities() throws Exception {
        assertFalse(client.isSupportCheckFeature());
        assertTrue(client.tableSpaces().isEmpty());
        IrisTableTarget target = new IrisTableTarget();
        assertEquals(DBDialect.IRIS, target.getDialect());
        assertFalse(target.supportTableComment());
        assertTrue(target.showColumnComment());
        assertFalse(target.isSupportCheckFeature());
        assertEquals("/tabs/iris/table/shellIrisTableOptions.fxml", target.tableOptionsFxml());
        assertEquals("/tabs/iris/table/shellIrisTableColumnExtra.fxml", target.tableColumnExtraFxml());
        assertTrue(target.newTable() instanceof IrisTable);
        assertTrue(target.newColumn() instanceof IrisColumn);
        assertTrue(target.newIndex() instanceof IrisIndex);
        assertTrue(target.newForeignKey() instanceof IrisForeignKey);
        assertTrue(target.newTrigger() instanceof IrisTrigger);
        assertTrue(target.newCheck() instanceof IrisCheck);

        runFx(() -> {
            ShellIrisTableOptionsController ctrl = loadController(target.tableOptionsFxml());
            IrisTable table = new IrisTable();
            table.setSchema(SCH);
            table.setDbName(NS);
            table.setName("T_OPT");
            ctrl.init(target, table, true);
            assertNotNull(call0(getField(ctrl, "tableSpace"), "getItems"));
            ctrl.apply(table);
            assertNotNull(table);
            return null;
        });
    }

    @Test
    public void u06UnifiedTableDesignPreviewExecutesOnDocker() throws Exception {
        IrisTableTarget target = new IrisTableTarget();
        String tableName = "T_UI_TARGET";
        runFx(() -> {
            client.executeSql(NS, SCH, "DROP TABLE IF EXISTS \"" + SCH + "\".\"" + tableName + "\"");
            return null;
        });
        IrisTable table = new IrisTable();
        table.setDbName(NS);
        table.setSchema(SCH);
        table.setName(tableName);
        table.setCreated(false);

        IrisColumn id = new IrisColumn();
        id.setName("ID");
        id.setType("INTEGER");
        id.setSize(11);
        id.setNullable(false);
        id.setPrimaryKey(true);
        id.setAutoIncrement(true);
        id.setCreated(false);

        IrisColumn name = new IrisColumn();
        name.setName("NAME");
        name.setType("VARCHAR");
        name.setSize(64);
        name.setNullable(true);
        name.setComment("图书名称");
        name.setCreated(false);

        DBColumns<DBColumn> columns = new DBColumns<>(new ArrayList<>(List.of(id, name)));
        DBTableCreateParam<?> param = target.createTableDesignParam(table, columns,
                new DBIndexs<>(), new DBForeignKeys<>(), new DBTriggers<>(), new DBChecks<>());
        String previewSql = target.createTableDesignSql(param);
        assertNotNull(previewSql);
        assertTrue("Preview SQL must use schema-qualified name: " + previewSql, previewSql.contains("\"" + SCH + "\"."));
        assertFalse(previewSql.contains("COMMENT ON"));

        DBQueryResults<?> createResult = client.executeSql(NS, SCH, previewSql);
        assertTrue("Preview SQL must execute on real IRIS: " + createResult.getErrMsg(), createResult.isSuccess());
        DBQueryResults<?> insertResult = client.executeSql(NS, SCH,
                "INSERT INTO \"" + SCH + "\".\"" + tableName + "\" (\"NAME\") VALUES ('from-preview')");
        assertTrue(insertResult.getErrMsg(), insertResult.isSuccess());
        DBQueryResults<?> countResult = client.executeSql(NS, SCH,
                "SELECT \"NAME\" FROM \"" + SCH + "\".\"" + tableName + "\" WHERE \"NAME\" = 'from-preview'");
        assertTrue(countResult.getErrMsg(), countResult.isSuccess());
        assertEquals(1, countResult.getResults().get(0).getRecords().size());
        assertEquals(2, param.getColumns().size());
    }

    @Test
    public void u07UnifiedTableDesignTabHidesCommentAndTracksDirty() throws Exception {
        ShellDBTableDesignTabController ctrlRef = runFx(() -> {
            ShellDBTableDesignTabController c = loadController("/tabs/db/table/shellDBTableDesignTab.fxml");
            setField(c, "target", new IrisTableTarget());
            invoke(c, "initCommentTab", new Class<?>[0]);
            return c;
        });
        Thread.sleep(300);
        runFx(() -> {
            IrisTableTarget target = new IrisTableTarget();
            ShellDBTableDesignTabController controller = ctrlRef;
            setField(controller, "target", target);
            assertFalse("IRIS table comment tab must be removed", containsTab(controller, "commentTab"));
            invoke(controller, "initTables", new Class<?>[0]);
            invoke(controller, "initDBListener", new Class<?>[0]);

            IrisColumn col = new IrisColumn();
            col.setName("C_DIRTY");
            col.setType("VARCHAR");
            DBStatusTableView<?> columnTable = (DBStatusTableView<?>) getField(controller, "columnTable");
            List<Object> items = itemsOf(columnTable);
            items.add(col);
            setField(controller, "unsaved", false);
            items.remove(col);
            assertTrue("Removing column must mark table design dirty", controller.isUnsaved());

            DBStatusTableView<?> indexTable = (DBStatusTableView<?>) getField(controller, "indexTable");
            IrisIndex idx = new IrisIndex();
            idx.setName("IX_DIRTY");
            List<Object> idxItems = itemsOf(indexTable);
            idxItems.add(idx);
            setField(controller, "unsaved", false);
            idxItems.remove(idx);
            assertTrue("Removing index must mark table design dirty", controller.isUnsaved());

            assertFalse("IRIS has no table CHECK feature", target.isSupportCheckFeature());
            return null;
        });
    }

    @Test
    public void u08SchemaTreeGroupsFactoriesAndNodeTypes() throws Exception {
        runFx(() -> {
            ShellIrisTreeView tree = new ShellIrisTreeView();
            tree.setClient(client);
            IrisSchema schema = new IrisSchema();
            schema.setName(SCH);
            schema.setDbName(NS);
            ShellIrisSchemaTreeItem item = new ShellIrisSchemaTreeItem(schema, tree);

            List<?> groups = (List<?>) invoke(item, "createGroupNodes", new Class<?>[0]);
            assertEquals(8, groups.size());
            List<String> names = new ArrayList<>();
            for (Object g : groups) {
                names.add(g.getClass().getSimpleName());
            }
            assertEquals(List.of("ShellDBTablesTreeItem", "ShellDBViewsTreeItem", "ShellDBIndexesTreeItem",
                    "ShellDBTriggersTreeItem", "ShellDBFunctionsTreeItem", "ShellDBProceduresTreeItem",
                    "ShellDBQueriesTreeItem", "ShellIrisTerminalTreeItem"), names);

            assertTrue(item.newTable() instanceof IrisTable);
            assertTrue(item.newView() instanceof IrisView);
            assertTrue(item.newFunction() instanceof IrisFunction);
            assertTrue(item.newProcedure() instanceof IrisProcedure);
            assertTrue(item.newIndex() instanceof IrisIndex);
            assertTrue(item.newTrigger() instanceof IrisTrigger);
            assertFalse(item.supportsSequenceOrder());
            assertEquals(IrisDataAdapter.scopeName(item.dbName(), SCH), item.dataScope());
            assertEquals(SCH, item.schema());

            IrisTable t = new IrisTable();
            t.setName(BASE_TABLE);
            t.setSchema(SCH);
            t.setDbName(NS);
            TreeItem<?> tableNode = item.newTableNode(t);
            assertNotNull(tableNode);
            assertTrue(tableNode instanceof ShellDBTableTreeItem);

            IrisView v = new IrisView();
            v.setName("V_UI_BOOK");
            v.setSchema(SCH);
            TreeItem<?> viewNode = item.newViewNode(v);
            assertNotNull(viewNode);

            ShellDBFunctionTreeItem<?> fnNode = new ShellDBFunctionTreeItem<>(new IrisFunction(), tree);
            assertEquals(DBDialect.IRIS, fnNode.getDialect());
            assertNull("IRIS function advanced tab must be hidden (SQL SECURITY unsupported)", fnNode.functionAdvancedFxml());
            ShellDBProcedureTreeItem<?> prNode = new ShellDBProcedureTreeItem<>(new IrisProcedure(), tree);
            assertEquals(DBDialect.IRIS, prNode.getDialect());
            assertNull("IRIS procedure advanced tab must be hidden", prNode.procedureAdvancedFxml());
            return null;
        });
    }

    @Test
    public void u08bDatabaseTreeSchemaNodesIncludeEmptySchemaAndRejectDuplicate() throws Exception {
        String emptyName = "IRIS_UI_EMPTY_" + System.currentTimeMillis() % 100000;
        IrisSchema schema = new IrisSchema();
        schema.setName(emptyName);
        schema.setDbName(NS);
        try {
            runFx(() -> {
                ShellIrisTreeView tree = new ShellIrisTreeView();
                tree.setClient(client);
                IrisDatabase db = new IrisDatabase();
                db.setName(NS);
                ShellIrisDatabaseTreeItem dbItem = new ShellIrisDatabaseTreeItem(db, tree);
                client.createSchema(schema);
                assertTrue("tree item must detect created empty schema", dbItem.existSchema(emptyName));
                List<?> nodes = (List<?>) invoke(dbItem, "createSchemaNodes", new Class<?>[0]);
                assertTrue("reloaded tree must include empty schema " + emptyName,
                        nodes.stream().anyMatch(n -> n instanceof ShellIrisSchemaTreeItem item
                                && emptyName.equalsIgnoreCase(item.schema())));
                IrisSchema dup = new IrisSchema();
                dup.setName(emptyName.toLowerCase());
                dup.setDbName(NS);
                dbItem.createSchema(dup);
                assertTrue(dbItem.existSchema(emptyName));
                return null;
            });
        } finally {
            client.dropSchema(NS, emptyName);
        }
        runFx(() -> assertFalse("empty schema must be removed after drop", client.existSchema(NS, emptyName)));
    }

    @Test
    public void u09RoutineDesignPagesRemoveAdvancedTabAndParamModes() throws Exception {
        List<String> procModes = ShellDBParamModeUtil.items(DBDialect.IRIS, false, false);
        assertTrue(procModes.contains("IN"));
        assertTrue(procModes.contains("OUT"));
        assertTrue(procModes.contains("INOUT"));
        assertEquals(List.of("IN"), ShellDBParamModeUtil.items(DBDialect.IRIS, true, true));
        assertFalse("IRIS routine comment tab is governed by whitelist", new SimpleRoutineTarget().supportRoutineComment());

        ShellDBFunctionDesignTabController fnCtrl = runFx(() -> {
            ShellDBFunctionDesignTabController c = loadController("/tabs/db/routine/shellDBFunctionDesignTab.fxml");
            setField(c, "target", new SimpleRoutineTarget());
            invoke(c, "initAdvancedPane", new Class<?>[0]);
            return c;
        });
        ShellDBProcedureDesignTabController prCtrl = runFx(() -> {
            ShellDBProcedureDesignTabController c = loadController("/tabs/db/routine/shellDBProcedureDesignTab.fxml");
            setField(c, "target", new SimpleRoutineTarget());
            invoke(c, "initAdvancedPane", new Class<?>[0]);
            return c;
        });
        Thread.sleep(300);
        runFx(() -> {
            assertFalse(containsTab(fnCtrl, "advancedTab"));
            assertFalse(containsTab(prCtrl, "advancedTab"));

            ShellIrisFunctionAdvancedController adv = loadController("/tabs/iris/function/shellIrisFunctionAdvanced.fxml");
            IrisFunction fn = new IrisFunction();
            adv.init(null, fn, true);
            adv.apply(fn);
            assertNotNull(fn.getSecurityType());
            return null;
        });
    }

    @Test
    public void u10TabPaneHomeLookupQueryResultAndEditor() throws Exception {
        runFx(() -> {
            ShellIrisTabPane pane = new ShellIrisTabPane();
            pane.setClient(client);
            assertEquals(client, pane.getClient());
            assertEquals(DBDialect.IRIS, pane.getDialect());
            assertNull(invoke(pane, "getQueryMainTab", new Class<?>[]{String.class}, "no-such-query"));
            assertNull(invoke(pane, "getRecordTab", new Class<?>[]{Object.class, String.class}, new Object(), "NO_TABLE"));
            pane.initHomeTab();
            assertNotNull(pane.getHomeTab());
            assertTrue(pane.getHomeTab() instanceof ShellIrisHomeTab);
            pane.closeHomeTab();

            ShellIrisQueryEditor editor = new ShellIrisQueryEditor();
            editor.initNode();
            assertNotNull(editor.getMenuItems());
            assertFalse(editor.getMenuItems().isEmpty());
            return null;
        });

        DBQueryResults<?> select = client.executeSql(NS, SCH,
                "SELECT \"ID\", \"NAME\" FROM \"" + SCH + "\".\"" + BASE_TABLE + "\"");
        assertTrue(select.getErrMsg(), select.isSuccess());
        assertEquals(1, select.getResults().size());
        assertTrue(select.getResults().get(0) instanceof ShellIrisExecuteResult);
        assertFalse(select.getResults().get(0).columnList().isEmpty());
        assertEquals(1, select.getResults().get(0).getRecords().size());

        DBQueryResults<?> insert = client.executeSql(NS, SCH,
                "INSERT INTO \"" + SCH + "\".\"" + BASE_TABLE + "\" (\"NAME\") VALUES ('tab-check')");
        assertTrue(insert.getErrMsg(), insert.isSuccess());
        assertTrue(insert.getResults().get(0).columnList().isEmpty());

        assertEquals("ShellDBQueryMainTab", ShellDBQueryMainTab.class.getSimpleName());
        assertEquals("ShellDBRecordTab", ShellDBRecordTab.class.getSimpleName());
    }

    @Test
    public void u11ViewRecordEditEnablesApplyAndSaves() throws Exception {
        IrisSchema schema = new IrisSchema();
        schema.setName(SCH);
        schema.setDbName(NS);
        IrisView view = client.selectView(new DBViewSelectParam(NS, SCH, "V_UI_BOOK"));
        assertNotNull("IRIS 视图 V_UI_BOOK 不存在", view);
        assertTrue("IRIS 视图应为可更新", view.isUpdatable());
        ShellIrisTreeView tree = new ShellIrisTreeView();
        tree.setClient(client);

        AtomicReference<ShellDBRecordTabController> controllerRef = new AtomicReference<>();
        AtomicReference<ShellRecordTarget> targetRef = new AtomicReference<>();
        runFx(() -> {
            ShellIrisSchemaTreeItem schemaItem = new ShellIrisSchemaTreeItem(schema, tree);
            ShellDBViewsTreeItem<ShellIrisClient> viewsGroup = new ShellDBViewsTreeItem<>(tree);
            schemaItem.addChild(viewsGroup);
            ShellDBViewTreeItem<?, ?, ShellIrisClient, ?> viewItem = schemaItem.newViewNode(view);
            assertNotNull(viewItem);
            viewsGroup.addChild(viewItem);

            ShellRecordTarget target = ShellRecordTargets.of(viewItem);
            assertNotNull(target);
            assertTrue("视图记录页应为可编辑", target.editable());
            assertEquals(SCH, target.scope());
            assertEquals("V_UI_BOOK", target.objectName());
            targetRef.set(target);

            TestableRecordTab tab = new TestableRecordTab();
            tab.loadForTest();
            ShellDBRecordTabController controller = tab.controllerForTest();
            setField(controller, "target", target);
            controllerRef.set(controller);
            return null;
        });
        ShellDBRecordTabController controller = controllerRef.get();
        ShellRecordTarget target = targetRef.get();
        runFx(() -> {
            invoke(controller, "doReload", new Class<?>[0]);
            invoke(controller, "initChangeListener", new Class<?>[]{ShellRecordTarget.class}, target);
            return null;
        });
        runFx(() -> {
            List<DBRecord> items = recordItems(controller);
            DBRecord row = items.stream()
                    .filter(r -> "iris-a".equals(String.valueOf(r.getValue("NAME"))))
                    .findFirst().orElse(null);
            assertNotNull("视图记录页应加载 iris-a 记录", row);
            IrisRecordProperty nameProp = (IrisRecordProperty) row.getProperty("NAME");
            assertNotNull("视图记录缺少 NAME 属性", nameProp);
            // 视图查询结果字段归属必须是视图名，保存按钮的变更监听按「模式:视图名」注册
            assertEquals("V_UI_BOOK", nameProp.getColumn().getTableName());
            assertEquals(SCH, nameProp.getColumn().getSchema());
            Node apply = (Node) getField(controller, "apply");
            assertTrue("初始保存按钮应禁用", apply.isDisable());
            nameProp.set("iris-ui-view");
            nameProp.setChanged(true);
            assertFalse("编辑视图记录后保存按钮应启用", apply.isDisable());
            invoke(controller, "apply", new Class<?>[0]);
            return null;
        });
        waitApplyFinished(controller);
        DBQueryResults<?> check = client.executeSql(NS, SCH,
                "SELECT \"NAME\" FROM \"" + SCH + "\".\"" + BASE_TABLE + "\" WHERE \"ID\" = 1");
        assertTrue(check.getErrMsg(), check.isSuccess());
        String nameColumn = check.getResults().get(0).columnList().get(0).getName();
        assertEquals("视图记录编辑未落库", "iris-ui-view",
                String.valueOf(check.getResults().get(0).getRecords().get(0).getValue(nameColumn)));

        runFx(() -> {
            invoke(controller, "addRecord", new Class<?>[0]);
            List<DBRecord> items = recordItems(controller);
            DBRecord fresh = items.get(items.size() - 1);
            assertTrue("应新增一条待创建记录", fresh.isCreated());
            fresh.putValue("NAME", "iris-ui-added");
            IrisRecordProperty newNameProp = (IrisRecordProperty) fresh.getProperty("NAME");
            newNameProp.setChanged(true);
            assertFalse("新增视图记录后保存按钮应启用", ((Node) getField(controller, "apply")).isDisable());
            invoke(controller, "apply", new Class<?>[0]);
            return null;
        });
        waitApplyFinished(controller);
        DBQueryResults<?> added = client.executeSql(NS, SCH,
                "SELECT \"ID\", \"NAME\" FROM \"" + SCH + "\".\"V_UI_BOOK\" WHERE \"NAME\" = 'iris-ui-added'");
        assertTrue(added.getErrMsg(), added.isSuccess());
        assertEquals("视图新增记录未落库", 1, added.getResults().get(0).getRecords().size());
    }

    @SuppressWarnings("unchecked")
    @Test
    public void u12IrisBitColumnUsesNumericBooleanControl() throws Exception {
        runFx(() -> {
            IrisColumn column = new IrisColumn("C_BOOL");
            column.setType("BIT");
            assertTrue(column.supportBit());
            BooleanTextFiled field = (BooleanTextFiled) DBNodeUtil.getNode(Integer.valueOf(1), column);
            assertTrue(field.isNumberStyle());
            assertEquals("1", field.getText());
            assertEquals(Boolean.TRUE, field.getValue());
            field.setValue(Integer.valueOf(0));
            assertEquals("0", field.getText());
            assertEquals(Boolean.FALSE, field.getValue());
            assertEquals("1", ShellIrisRecordUtil.formatValue(Boolean.TRUE, column));
            assertEquals("0", ShellIrisRecordUtil.formatValue(Boolean.FALSE, column));
        });
    }

    @Test
    public void u13IrisViewTreeSimpleListKeepsEditableTarget() throws Exception {
        List<IrisView> views = client.selectViewsSimple(NS, SCH);
        IrisView simple = views.stream()
                .filter(v -> "V_UI_BOOK".equals(v.getName()))
                .findFirst()
                .orElse(null);
        assertNotNull("IRIS 简要视图列表应包含 V_UI_BOOK", simple);
        assertTrue("IRIS 简要视图列表应携带可更新标识", simple.isUpdatable());
        IrisSchema schema = new IrisSchema();
        schema.setName(SCH);
        schema.setDbName(NS);
        ShellIrisTreeView tree = new ShellIrisTreeView();
        tree.setClient(client);
        runFx(() -> {
            ShellIrisSchemaTreeItem schemaItem = new ShellIrisSchemaTreeItem(schema, tree);
            ShellDBViewsTreeItem<ShellIrisClient> viewsGroup = new ShellDBViewsTreeItem<>(tree);
            schemaItem.addChild(viewsGroup);
            ShellDBViewTreeItem<?, ?, ShellIrisClient, ?> viewItem = schemaItem.newViewNode(simple);
            viewsGroup.addChild(viewItem);
            ShellRecordTarget target = ShellRecordTargets.of(viewItem);
            assertNotNull(target);
            assertTrue("IRIS 视图树节点的记录页应为可编辑", target.editable());
            return null;
        });
    }

    private static List<DBRecord> recordItems(ShellDBRecordTabController controller) {
        ShellDBRecordTableView<DBRecord> view =
                (ShellDBRecordTableView<DBRecord>) getField(controller, "recordTable");
        return new ArrayList<>(view.getItems());
    }

    private static void waitApplyFinished(ShellDBRecordTabController controller) throws Exception {
        long deadline = System.currentTimeMillis() + 15000;
        while (System.currentTimeMillis() < deadline) {
            Boolean disabled = runFx(() -> ((Node) getField(controller, "apply")).isDisable());
            if (Boolean.TRUE.equals(disabled)) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("IRIS 记录 apply 超时未完成");
    }

    private static class TestableRecordTab extends ShellDBRecordTab {
        private void loadForTest() {
            this.loadContent();
        }

        private ShellDBRecordTabController controllerForTest() {
            return this.controller();
        }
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

    private static void ensureIrisDriverInstalled() throws Exception {
        JdbcDriver driver = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertNotNull("iris-jdbc missing in drivers.json", driver);
        JdbcDriverVersion installed = driver.findVersion("3.11.1");
        if (installed == null || !installed.isInstalled()) {
            Path jarSource = Paths.get(System.getProperty("user.home"), ".m2", "repository", "com", "intersystems",
                    "intersystems-jdbc", "3.11.1", "intersystems-jdbc-3.11.1.jar");
            assertTrue("IRIS JDBC jar not found locally", Files.isRegularFile(jarSource));
            Path versionDir = ShellJdbcDriverContext.REGISTRY.versionDir(driver, JdbcDriverVersion.SOURCE_REMOTE, "3.11.1");
            Files.createDirectories(versionDir);
            Files.copy(jarSource, versionDir.resolve("intersystems-jdbc-3.11.1.jar"), StandardCopyOption.REPLACE_EXISTING);
            JdbcDriverVersion version = new JdbcDriverVersion();
            version.setVersion("3.11.1");
            version.setCoordinate("com.intersystems:intersystems-jdbc:3.11.1");
            version.setJarFile("intersystems-jdbc-3.11.1.jar");
            version.setDriverClass("com.intersystems.jdbc.IRISDriver");
            version.setSource(JdbcDriverVersion.SOURCE_REMOTE);
            version.setDepFiles(List.of());
            ShellJdbcDriverContext.REGISTRY.writeMetadata(versionDir, driver, version);
        }
        JdbcDriver refreshed = JdbcDriverRegistry.findById(ShellJdbcDriverContext.MANAGER.list(), "iris-jdbc");
        assertNotNull(refreshed);
        JdbcDriverVersion installedVersion = refreshed.findVersion("3.11.1");
        assertNotNull(installedVersion);
        assertTrue(installedVersion.isInstalled());
    }

    private static boolean subtreeHasIrisGlyph(Node node) {
        if (node instanceof IrisSVGGlyph) {
            return true;
        }
        Object graphic = hasMethod(node.getClass(), "getGraphic") ? call0(node, "getGraphic") : null;
        if (graphic instanceof Node graphicNode && subtreeHasIrisGlyph(graphicNode)) {
            return true;
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                if (subtreeHasIrisGlyph(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean subtreeHasText(Node node, String text) {
        Object labelText = hasMethod(node.getClass(), "getText") ? call0(node, "getText") : null;
        if (labelText != null && labelText.toString().contains(text)) {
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

    private static boolean hasMethod(Class<?> cls, String name) {
        try {
            findMethod(cls, name, new Class<?>[0]);
            return true;
        } catch (NoSuchMethodException ex) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T loadController(String fxml) {
        return (T) FXMLLoaderExt.loadFromUrl(fxml).getController();
    }

    private static Node box(Object ctrl, String name) {
        return (Node) getField(ctrl, name);
    }

    private static boolean containsTab(Object controller, String tabField) {
        Object tabPane = getField(controller, "tabPane");
        Object tab = getField(controller, tabField);
        Object tabs = call0(tabPane, "getTabs");
        return ((List<?>) tabs).contains(tab);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> itemsOf(Object tableView) {
        return (List<Object>) call0(tableView, "getItems");
    }

    private static Object call0(Object target, String methodName) {
        try {
            Method m = findMethod(target.getClass(), methodName, new Class<?>[0]);
            m.setAccessible(true);
            return m.invoke(target);
        } catch (Exception ex) {
            throw new RuntimeException("call0 failed: " + methodName, ex);
        }
    }

    private static Object call1(Object target, String methodName, Class<?> type, Object arg) {
        try {
            Method m = findMethod(target.getClass(), methodName, new Class<?>[]{type});
            m.setAccessible(true);
            return m.invoke(target, arg);
        } catch (Exception ex) {
            throw new RuntimeException("call1 failed: " + methodName, ex);
        }
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>[] types) throws NoSuchMethodException {
        Class<?> current = cls;
        while (current != null) {
            try {
                return current.getDeclaredMethod(name, types);
            } catch (NoSuchMethodException ignored) {
                current = current.getSuperclass();
            }
        }
        return cls.getMethod(name, types);
    }

    private static Object getField(Object target, String name) {
        try {
            Field f = findField(target.getClass(), name);
            f.setAccessible(true);
            return f.get(target);
        } catch (Exception ex) {
            throw new RuntimeException("getField failed: " + name, ex);
        }
    }

    private static void setField(Object target, String name, Object value) {
        try {
            Field f = findField(target.getClass(), name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception ex) {
            throw new RuntimeException("setField failed: " + name, ex);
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

    private static Object invoke(Object target, String name, Class<?>[] types, Object... args) {
        try {
            Method m = findMethod(target.getClass(), name, types);
            m.setAccessible(true);
            return m.invoke(target, args);
        } catch (Exception ex) {
            throw new RuntimeException("invoke failed: " + name, ex);
        }
    }

    private static <T> T runFx(Callable<T> callable) throws Exception {
        AtomicReference<Object> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(callable.call());
            } catch (Throwable t) {
                error.set(t);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("FX task timed out", latch.await(45, TimeUnit.SECONDS));
        if (error.get() != null) {
            Throwable t = error.get();
            if (t instanceof Exception e) {
                throw e;
            }
            throw new RuntimeException(t);
        }
        @SuppressWarnings("unchecked")
        T value = (T) result.get();
        return value;
    }

    private static void runFx(Runnable runnable) throws Exception {
        runFx(() -> {
            runnable.run();
            return null;
        });
    }

    private static final class IrisTableTarget implements ShellTableTarget<ShellIrisClient> {
        @Override
        public ShellIrisClient client() {
            return client;
        }

        @Override
        public String dbName() {
            return NS;
        }

        @Override
        public String schema() {
            return SCH;
        }

        @Override
        public DBDialect getDialect() {
            return DBDialect.IRIS;
        }

        @Override
        public String connectName() {
            return connect.getName();
        }

        @Override
        public ShellDBTablesTreeItem<ShellIrisClient> getTableTypeChild() {
            return null;
        }

        @Override
        public String tableOptionsFxml() {
            return "/tabs/iris/table/shellIrisTableOptions.fxml";
        }

        @Override
        public String tableColumnExtraFxml() {
            return "/tabs/iris/table/shellIrisTableColumnExtra.fxml";
        }

        @Override
        public DBTable newTable() {
            return new IrisTable();
        }

        @Override
        public DBColumn newColumn() {
            return new IrisColumn();
        }

        @Override
        public DBIndex newIndex() {
            return new IrisIndex();
        }

        @Override
        public DBForeignKey newForeignKey() {
            return new IrisForeignKey();
        }

        @Override
        public DBTrigger newTrigger() {
            return new IrisTrigger();
        }

        @Override
        public DBCheck newCheck() {
            return new IrisCheck();
        }

        @Override
        public void initDesignIndex(DBIndex index, List<DBColumn> columns, String tableName) {
        }

        @Override
        public void initDesignForeignKey(DBForeignKey foreignKey, List<DBColumn> columns, String tableName) {
        }

        @Override
        public void initDesignTrigger(DBTrigger trigger, String tableName) {
        }

        @Override
        public void loadDesignData(ShellDBTableDesignData data, String tableName) {
        }
    }

    private static final class SimpleRoutineTarget implements ShellFunctionTarget<ShellIrisClient>,
            ShellProcedureTarget<ShellIrisClient> {
        @Override
        public ShellIrisClient client() {
            return client;
        }

        @Override
        public String dbName() {
            return NS;
        }

        @Override
        public String schema() {
            return SCH;
        }

        @Override
        public String connectName() {
            return connect.getName();
        }

        @Override
        public DBDialect getDialect() {
            return DBDialect.IRIS;
        }

        @Override
        public IrisFunction newFunction() {
            return new IrisFunction();
        }

        @Override
        public IrisProcedure newProcedure() {
            return new IrisProcedure();
        }

        @Override
        public ShellDBFunctionsTreeItem<?> getFunctionTypeChild() {
            return null;
        }

        @Override
        public RichTreeItem<?> getProcedureTypeChild() {
            return null;
        }

        @Override
        public DBRoutineParam newRoutineParam(boolean functionParam) {
            IrisRoutineParam p = new IrisRoutineParam();
            p.setFunctionParam(functionParam);
            return p;
        }

        @Override
        public void initRoutineParam(DBRoutineParam param, boolean functionParam) {
            if (param instanceof IrisRoutineParam ip) {
                ip.setFunctionParam(functionParam);
            }
        }
    }
}
