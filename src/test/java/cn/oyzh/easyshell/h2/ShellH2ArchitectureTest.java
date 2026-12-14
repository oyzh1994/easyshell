package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.controller.connect.h2.ShellAddH2ConnectController;
import cn.oyzh.easyshell.controller.connect.h2.ShellUpdateH2ConnectController;
import cn.oyzh.easyshell.controller.db.info.ShellDBTableInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBViewInfoController;
import cn.oyzh.easyshell.controller.h2.schema.ShellH2SchemaAddController;
import cn.oyzh.easyshell.controller.h2.schema.ShellH2SchemaUpdateController;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2Record;
import cn.oyzh.easyshell.h2.object.H2RecordPrimaryKey;
import cn.oyzh.easyshell.h2.object.H2RecordProperty;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBQueryTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBQueriesTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.h2.terminal.ShellH2TerminalTreeItem;
import cn.oyzh.easyshell.trees.h2.view.ShellH2ViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.event.FXEventListener;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import org.junit.Test;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.easyshell.data.h2.dto.H2DataExportTable;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.tabs.h2.ShellH2Tab;
import cn.oyzh.easyshell.tabs.h2.ShellH2TabPane;
import cn.oyzh.easyshell.util.h2.ShellH2ViewFactory;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * H2 架构与资源完整性测试。
 *
 * @since 2026-11-29
 */
public class ShellH2ArchitectureTest {

    static {
        // 测试进程不会走应用启动流程，需要手动注册 JDBC Provider
        ShellJdbcDriverContext.initialize();
    }

    private static final List<String> I18N_RESOURCES = List.of(
            "/i18n_en.properties",
            "/i18n_zh_CN.properties",
            "/i18n_zh_TW.properties",
            "/i18n_de.properties",
            "/i18n_fr_FR.properties",
            "/i18n_it_IT.properties",
            "/i18n_ja_JP.properties",
            "/i18n_ko_KR.properties"
    );

    private static final String[] FXML_RESOURCES = {
            "/fxml/connect/h2/shellAddH2Connect.fxml",
            "/fxml/connect/h2/shellUpdateH2Connect.fxml",
            "/tabs/h2/shellH2Tab.fxml",
            "/tabs/h2/home/shellH2HomeTab.fxml",
            "/tabs/db/query/shellDBQueryMainTab.fxml",
            "/tabs/db/query/shellDBQueryInfoTab.fxml",
            "/tabs/db/query/shellDBQuerySelectTab.fxml",
            "/tabs/db/query/shellDBQueryExplainTab.fxml",
            "/tabs/h2/terminal/shellH2TerminalTab.fxml",
            "/fxml/h2/schema/shellH2SchemaAdd.fxml",
            "/fxml/h2/schema/shellH2SchemaUpdate.fxml",
            "/tabs/h2/function/shellH2FunctionDesignTab.fxml",
            "/tabs/h2/sequence/shellH2SequenceDesignTab.fxml",
            "/tabs/h2/table/shellH2TableDesignTab.fxml",
            "/tabs/h2/table/shellH2TableColumnExtra.fxml",
            "/tabs/h2/table/shellH2TableRecordTab.fxml",
            "/tabs/db/view/shellDBViewDesignTab.fxml",
            "/tabs/h2/view/shellH2ViewRecordTab.fxml",
            "/fxml/db/info/shellDBTableInfo.fxml",
            "/fxml/db/info/shellDBViewInfo.fxml"
    };

    /**
     * 测试客户端类型Routing
     */
    @Test
    public void testClientTypeRouting() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.H2);
        connect.setHost("sample.mv.db");
        assertTrue(connect.isH2Type());
        assertTrue(ShellClientUtil.newClient(connect) instanceof ShellH2Client);
    }

    /**
     * 测试连接ControllerResources
     */
    @Test
    public void testConnectionControllerResources() {
        StageAttribute add = ShellAddH2ConnectController.class.getAnnotation(StageAttribute.class);
        StageAttribute update = ShellUpdateH2ConnectController.class.getAnnotation(StageAttribute.class);
        assertNotNull(add);
        assertNotNull(update);
        assertEquals("/fxml/connect/h2/shellAddH2Connect.fxml", add.value());
        assertEquals("/fxml/connect/h2/shellUpdateH2Connect.fxml", update.value());
        assertEquals(StageController.class, ShellAddH2ConnectController.class.getSuperclass());
        assertEquals(StageController.class, ShellUpdateH2ConnectController.class.getSuperclass());
    }

    /**
     * 测试信息ControllerResources
     */
    @Test
    public void testInfoControllerResources() {
        StageAttribute table = ShellDBTableInfoController.class.getAnnotation(StageAttribute.class);
        StageAttribute view = ShellDBViewInfoController.class.getAnnotation(StageAttribute.class);
        assertNotNull(table);
        assertNotNull(view);
        assertEquals("/fxml/db/info/shellDBTableInfo.fxml", table.value());
        assertEquals("/fxml/db/info/shellDBViewInfo.fxml", view.value());
        assertTrue(StageController.class.isAssignableFrom(ShellDBTableInfoController.class));
        assertTrue(StageController.class.isAssignableFrom(ShellDBViewInfoController.class));
        for (StageAttribute attribute : List.of(table, view)) {
            assertTrue(attribute.multipliable());
            assertEquals(FXStageStyle.EXTENDED, attribute.stageStyle());
            assertEquals(Modality.APPLICATION_MODAL, attribute.modality());
        }
    }

    /**
     * 测试事件HandlingInfrastructure
     */
    @Test
    public void testEventHandlingInfrastructure() {
        assertTrue(FXEventListener.class.isAssignableFrom(ShellH2TabPane.class));
        long handlers = Arrays.stream(ShellH2TabPane.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(EventSubscribe.class))
                .count();
        assertTrue("H2 tab event handlers are missing", handlers >= 9);
        assertTrue(LLMTabCapability.class.isAssignableFrom(ShellH2Tab.class));
        assertNotNull(ShellH2ArchitectureTest.class.getResourceAsStream("/llm/h2_tool.txt"));
    }

    /**
     * 测试H2I18nKeysAreCompleteForAllLocales
     *
     * @throws Exception 异常
     */
    @Test
    public void testH2I18nKeysAreCompleteForAllLocales() throws Exception {
        Set<String> english = this.h2Keys("/i18n_en.properties");
        for (String resource : I18N_RESOURCES) {
            assertEquals(resource, english, this.h2Keys(resource));
        }
        assertFalse("shell.h2 i18n keys are missing", english.isEmpty());
    }

    /**
     * 测试H2I18nDoesNotContainSqliteSpecific文本
     *
     * @throws Exception 异常
     */
    @Test
    public void testH2I18nDoesNotContainSqliteSpecificText() throws Exception {
        for (String resource : I18N_RESOURCES) {
            Properties properties = new Properties();
            try (InputStream input = ShellH2ArchitectureTest.class.getResourceAsStream(resource)) {
                assertNotNull(input);
                properties.load(input);
            }
            for (String key : properties.stringPropertyNames()) {
                if (key.startsWith("shell.h2.")) {
                    String value = properties.getProperty(key);
                    assertFalse(resource + ":" + key,
                            value.toLowerCase(java.util.Locale.ROOT).contains("sqlite"));
                }
            }
            assertFalse(properties.containsKey("shell.h2.busyTimeout"));
            assertFalse(properties.containsKey("shell.h2.journalMode"));
            assertFalse(properties.containsKey("shell.h2.withoutRowid"));
            assertFalse(properties.containsKey("shell.h2.strict"));
        }
    }

    /**
     * 测试连接FormsKeepSameLayout
     *
     * @throws Exception 异常
     */
    @Test
    public void testConnectionFormsKeepTheSameLayout() throws Exception {
        String add = this.resourceText("/fxml/connect/h2/shellAddH2Connect.fxml")
                .replace("ShellAddH2ConnectController", "H2ConnectController")
                .replace("onAction=\"#add\"", "onAction=\"#submit\"");
        String update = this.resourceText("/fxml/connect/h2/shellUpdateH2Connect.fxml")
                .replace("ShellUpdateH2ConnectController", "H2ConnectController")
                .replace("onAction=\"#update\"", "onAction=\"#submit\"");
        assertEquals(add, update);
    }

    /**
     * 测试连接FormSupports文件TcpModes
     *
     * @throws Exception 异常
     */
    @Test
    public void testConnectionFormSupportsFileAndTcpModes() throws Exception {
        for (String resource : List.of(
                "/fxml/connect/h2/shellAddH2Connect.fxml",
                "/fxml/connect/h2/shellUpdateH2Connect.fxml")) {
            String content = this.resourceText(resource);
            assertTrue(resource, content.contains("fx:id=\"modeFile\""));
            assertFalse(resource, content.contains("fx:id=\"modeMem\""));
            assertTrue(resource, content.contains("fx:id=\"modeTcp\""));
            assertTrue(resource, content.contains("fx:id=\"filePane\""));
            assertFalse(resource, content.contains("fx:id=\"memPane\""));
            assertTrue(resource, content.contains("fx:id=\"tcpPane\""));
            assertTrue(resource, content.contains("fx:id=\"filePath\""));
            assertFalse(resource, content.contains("fx:id=\"memName\""));
            assertTrue(resource, content.contains("fx:id=\"host\""));
            assertTrue(resource, content.contains("fx:id=\"port\""));
            assertFalse(resource, content.contains("fx:id=\"schema\""));
            assertTrue(resource, content.contains("fx:id=\"createIfMissing\""));
            assertTrue(resource, content.contains("fx:id=\"readOnly\""));
        }
    }

    /**
     * 测试数据库根树Shape
     *
     * @throws Throwable 异常
     */
    @Test
    public void testDatabaseRootTreeShape() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-h2-root-");
        Path file = directory.resolve("root");
        ShellConnect connect = new ShellConnect();
        connect.setId("h2-root-test");
        connect.setName("root");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client client = new ShellH2Client(connect);
        client.start();
        CountDownLatch startup = new CountDownLatch(1);
        try {
            try {
                Platform.startup(startup::countDown);
            } catch (IllegalStateException ex) {
                startup.countDown();
            }
            assertTrue(startup.await(10, TimeUnit.SECONDS));
            AtomicReference<ShellH2SchemaTreeItem> schemas = new AtomicReference<>();
            this.onFx(() -> {
                ShellH2TreeView treeView = new ShellH2TreeView();
                treeView.setClient(client);
                ShellH2RootTreeItem root = treeView.root();
                root.loadChild();
                assertTrue(root.getChildren().stream()
                        .allMatch(ShellH2SchemaTreeItem.class::isInstance));
                ShellH2SchemaTreeItem schema = root.schemaGroup("PUBLIC");
                assertEquals("PUBLIC", schema.schema());
                schemas.set(schema);
                schema.loadChild();
            });
            // 作用域节点异步创建分组节点
            this.awaitTruthy(() -> schemas.get().getChildren().size() == 9);
            this.onFx(() -> {
                ShellH2SchemaTreeItem schema = schemas.get();
                assertEquals(9, schema.getChildren().size());
                assertTrue(schema.getMenuItems().size() >= 5);
                assertTrue(schema.getChildren().get(0) instanceof ShellDBTablesTreeItem<?>);
                assertTrue(schema.getChildren().get(1) instanceof ShellDBViewsTreeItem<?>);
                assertTrue(schema.getChildren().get(7) instanceof ShellDBQueriesTreeItem);
                assertTrue(schema.getChildren().get(8) instanceof ShellH2TerminalTreeItem);
            });
        } finally {
            client.close();
            Files.walk(directory).sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }

    /**
     * 测试作用域值UsesSharedRich子级颜色Rules
     *
     * @throws Throwable 异常
     */
    @Test
    public void testScopeValueUsesSharedRichAndChildColorRules() throws Throwable {
        this.onFx(() -> {
            H2Schema schema = new H2Schema();
            schema.setName("PUBLIC");
            ShellH2TreeView treeView = new ShellH2TreeView();
            ShellH2SchemaTreeItem schemaItem = new ShellH2SchemaTreeItem(schema, treeView);

            assertTrue(schemaItem.getValue().isRichMode());
            schemaItem.addChild(new ShellDBTablesTreeItem<ShellH2Client>(treeView));
            assertEquals(Color.GREEN, schemaItem.getValue().graphicColor());
        });
    }

    /**
     * 测试Find表DoesNot加载OtherSchemas
     *
     * @throws Throwable 异常
     */
    @Test
    public void testFindTableDoesNotLoadOtherSchemas() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-h2-find-table-");
        Path file = directory.resolve("find-table");
        ShellConnect connect = new ShellConnect();
        connect.setId("h2-find-table-test");
        connect.setName("find-table");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client client = new ShellH2Client(connect);
        client.start();
        try {
            for (int i = 0; i < 35; i++) {
                client.executeSqlSimple(null, client.schema(), "CREATE TABLE T_" + i + "(ID INT PRIMARY KEY)");
            }
            CountDownLatch startup = new CountDownLatch(1);
            try {
                Platform.startup(startup::countDown);
            } catch (IllegalStateException ex) {
                startup.countDown();
            }
            assertTrue(startup.await(10, TimeUnit.SECONDS));
            AtomicReference<ShellH2TreeView> treeViews = new AtomicReference<>();
            AtomicReference<ShellH2SchemaTreeItem> schemas = new AtomicReference<>();
            AtomicReference<ShellDBTablesTreeItem<ShellH2Client>> tablesGroup = new AtomicReference<>();
            AtomicReference<ShellH2SchemaTreeItem> systemSchemas = new AtomicReference<>();
            this.onFx(() -> {
                ShellH2TreeView treeView = new ShellH2TreeView();
                treeView.setClient(client);
                ShellH2RootTreeItem root = treeView.root();
                root.loadChild();
                ShellH2SchemaTreeItem publicSchema = root.schemaGroup("PUBLIC");
                assertNotNull(publicSchema);
                systemSchemas.set(root.schemaGroup("INFORMATION_SCHEMA"));
                treeViews.set(treeView);
                schemas.set(publicSchema);
                publicSchema.loadChild();
            });
            this.awaitTruthy(() -> schemas.get().getChildren().size() == 9);
            this.onFx(() -> {
                ShellDBTablesTreeItem<ShellH2Client> tables =
                        (ShellDBTablesTreeItem<ShellH2Client>) schemas.get().getChildren().get(0);
                tablesGroup.set(tables);
                tables.loadChild();
            });
            this.awaitTruthy(() -> tablesGroup.get().getObjectSize() != null);
            this.onFx(() -> {
                ShellDBTablesTreeItem<ShellH2Client> tables = tablesGroup.get();
                String lastTable = ((ShellH2TableTreeItem) tables.getChildren().getLast()).tableName();
                assertNotNull(treeViews.get().findTableItem("PUBLIC", lastTable));
                assertFalse(systemSchemas.get().isLoaded());
                assertTrue(systemSchemas.get().getChildren().isEmpty());
            });
        } finally {
            client.close();
            Files.walk(directory).sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }


    /**
     * 测试Simple视图记录Edits写入ThroughBase表
     *
     * @throws Throwable 异常
     */
    @Test
    public void testSimpleViewRecordEditsWriteThroughBaseTable() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-h2-view-editable-");
        Path file = directory.resolve("view-editable");
        ShellConnect connect = new ShellConnect();
        connect.setId("h2-view-editable-test");
        connect.setName("view-editable");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client client = new ShellH2Client(connect);
        client.start();
        try {
            client.executeSqlSimple(null, client.schema(), "CREATE TABLE VIEW_EDIT("
                    + "ID INT PRIMARY KEY, NAME VARCHAR(40), NOTE VARCHAR(40), "
                    + "TITLE_UPPER VARCHAR(40) GENERATED ALWAYS AS (UPPER(NAME)))");
            client.executeSqlSimple(null, client.schema(), "INSERT INTO VIEW_EDIT(ID, NAME, NOTE) "
                    + "VALUES(1, 'before', 'keep')");
            client.executeSqlSimple(null, client.schema(), "CREATE VIEW VIEW_EDIT_SIMPLE AS "
                    + "SELECT ID AS VIEW_ID, NAME, TITLE_UPPER FROM VIEW_EDIT");

            CountDownLatch startup = new CountDownLatch(1);
            try {
                Platform.startup(startup::countDown);
            } catch (IllegalStateException ex) {
                startup.countDown();
            }
            assertTrue(startup.await(10, TimeUnit.SECONDS));
            AtomicReference<ShellH2SchemaTreeItem> schemas = new AtomicReference<>();
            AtomicReference<ShellDBViewsTreeItem<ShellH2Client>> viewGroups = new AtomicReference<>();
            this.onFx(() -> {
                ShellH2TreeView treeView = new ShellH2TreeView();
                treeView.setClient(client);
                ShellH2RootTreeItem root = treeView.root();
                root.loadChild();
                ShellH2SchemaTreeItem schema = root.schemaGroup("PUBLIC");
                schemas.set(schema);
                schema.loadChild();
            });
            this.awaitTruthy(() -> schemas.get().getChildren().size() == 9);
            this.onFx(() -> {
                ShellDBViewsTreeItem<ShellH2Client> views =
                        (ShellDBViewsTreeItem<ShellH2Client>) schemas.get().getChildren().get(1);
                viewGroups.set(views);
                views.loadChild();
            });
            this.awaitTruthy(() -> viewGroups.get().getObjectSize() != null);
            this.onFx(() -> {
                ShellDBViewsTreeItem<ShellH2Client> views = viewGroups.get();
                ShellH2ViewTreeItem view = views.richChildren().stream()
                        .filter(ShellH2ViewTreeItem.class::isInstance)
                        .map(ShellH2ViewTreeItem.class::cast)
                        .filter(item -> "VIEW_EDIT_SIMPLE".equalsIgnoreCase(item.viewName()))
                        .findFirst().orElseThrow();

                DBColumns<H2Column> viewColumns = view.columns();
                assertTrue(view.isUpdatable());
                H2Column viewId = viewColumns.column("VIEW_ID");
                H2Column viewName = viewColumns.column("NAME");
                H2Column titleUpper = viewColumns.column("TITLE_UPPER");
                assertTrue(viewId.isPrimaryKey());
                assertTrue(titleUpper.isGenerated());

                DBRecordSelectParam<H2Column, H2RecordPrimaryKey> page = new DBRecordSelectParam<>(null, "PUBLIC");
                page.setDbName("PUBLIC");
                page.setTableName("VIEW_EDIT_SIMPLE");
                page.setColumns(viewColumns);
                page.setReadonly(false);
                H2Record row = client.selectRecords(page).getFirst();
                assertTrue(row.getProperties().get(titleUpper.getName()).isReadonly());
                H2RecordPrimaryKey primaryKey = new H2RecordPrimaryKey();
                primaryKey.init(viewId, row);
                H2RecordProperty nameProperty = row.getProperties().get(viewName.getName());
                nameProperty.set("after");
                nameProperty.setChanged(true);
                assertEquals(1, view.updateRecord(row.getChangedRecordData(), primaryKey));

                H2Record created = new H2Record(viewColumns);
                created.putValue(viewId, 2);
                created.putValue(viewName, "inserted");
                assertEquals(1, view.insertRecord(created.getRecordData(), null));

                H2RecordPrimaryKey insertedKey = new H2RecordPrimaryKey();
                insertedKey.setColumnName("VIEW_ID");
                insertedKey.setData(2);
                insertedKey.setOriginalData(2);
                assertEquals(1, view.deleteRecord(insertedKey));

                List<H2Column> baseColumns = client.<H2Column>selectColumns(new DBColumnSelectParam(null, client.schema(), "VIEW_EDIT"));
                List<java.util.Map<String, Object>> records =
                        client.selectRecords(null, client.schema(), "VIEW_EDIT", baseColumns, 0, 10);
                assertEquals(1, records.size());
                assertEquals("after", records.getFirst().get("NAME"));
                assertEquals("keep", records.getFirst().get("NOTE"));
            });
        } finally {
            client.close();
            Files.walk(directory).sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }


    /**
     * 测试组Nodes加载OnDoubleClick
     *
     * @throws Exception 异常
     */
    @Test
    public void testGroupNodesLoadOnDoubleClick() throws Exception {
        assertNotNull(ShellH2SchemaTreeItem.class.getMethod("onPrimaryDoubleClick"));
        assertNotNull(ShellDBTablesTreeItem.class.getMethod("onPrimaryDoubleClick"));
        assertNotNull(ShellDBViewsTreeItem.class.getMethod("onPrimaryDoubleClick"));
        assertNotNull(ShellDBQueriesTreeItem.class.getMethod("onPrimaryDoubleClick"));
        assertNotNull(ShellDBFunctionsTreeItem.class.getMethod(
                "addFunction", DBFunction.class));
        assertNotNull(ShellDBProceduresTreeItem.class.getMethod(
                "addProcedure", DBProcedure.class));
        assertNotNull(ShellH2TabPane.class.getDeclaredMethod(
                "openFunctionDesign", H2Routine.class,
                Class.forName("cn.oyzh.easyshell.db.routine.ShellFunctionTarget")));
        assertNotNull(ShellH2TabPane.class.getDeclaredMethod(
                "openProcedureDesign", H2Routine.class,
                Class.forName("cn.oyzh.easyshell.db.routine.ShellProcedureTarget")));
        assertNotNull(ShellDBSequencesTreeItem.class.getMethod(
                "addSequence", DBSequence.class));
        assertNotNull(ShellH2TabPane.class.getMethod(
                "openSequenceDesign", DBSequence.class,
                ShellSequenceTarget.class));
        assertNotNull(ShellH2ViewFactory.class.getMethod(
                "exportData", ShellH2Client.class, String.class, String.class,
                int.class, H2DataExportTable.class));
    }

    /**
     * 测试H2查询ExportUsesSchemaInsteadSqliteMain
     *
     * @throws Exception 异常
     */
    @Test
    public void testH2QueryExportUsesSchemaInsteadOfSqliteMain() throws Exception {
        String content = this.resourceText("/fxml/db/data/shellDBDataExport.fxml");
        assertTrue(content.contains("fx:id=\"database\""));
        assertFalse(content.contains("text=\"main\""));
        assertNotNull(ShellH2RootTreeItem.class.getMethod(
                "executeSql", String.class, String.class));
    }

    /**
     * 测试SchemaPagesAlignOracleStructure
     *
     * @throws Exception 异常
     */
    @Test
    public void testSchemaPagesAlignOracleStructure() throws Exception {
        StageAttribute add = ShellH2SchemaAddController.class.getAnnotation(StageAttribute.class);
        StageAttribute update = ShellH2SchemaUpdateController.class.getAnnotation(StageAttribute.class);
        assertNotNull(add);
        assertNotNull(update);
        assertEquals("/fxml/h2/schema/shellH2SchemaAdd.fxml", add.value());
        assertEquals("/fxml/h2/schema/shellH2SchemaUpdate.fxml", update.value());
        assertEquals(StageController.class, ShellH2SchemaAddController.class.getSuperclass());
        assertEquals(StageController.class, ShellH2SchemaUpdateController.class.getSuperclass());

        for (String resource : List.of(
                "/fxml/h2/schema/shellH2SchemaAdd.fxml",
                "/fxml/h2/schema/shellH2SchemaUpdate.fxml")) {
            String content = this.resourceText(resource);
            assertTrue(resource, content.contains("realWidth=\"750\""));
            assertTrue(resource, content.contains("realHeight=\"300\""));
            assertTrue(resource, content.contains("FXHeaderBar"));
            assertTrue(resource, content.contains("InfoLabel"));
            assertTrue(resource, content.contains("fx:id=\"name\""));
            assertTrue(resource, content.contains("fx:id=\"owner\""));
            assertTrue(resource, content.contains("SubmitButton"));
            assertTrue(resource, content.contains("CancelButton"));
            assertFalse(resource, content.contains("fx:id=\"password\""));
        }
    }

    /**
     * 测试树PackagesAreAlignedSqlite
     */
    @Test
    public void testTreePackagesAreAlignedWithSqlite() {
        assertEquals("cn.oyzh.easyshell.trees.h2.root",
                ShellH2RootTreeItem.class.getPackageName());
        // 表/视图分组已统一到公共实现，不再有方言专属分组包
        assertEquals("cn.oyzh.easyshell.trees.db.group",
                ShellDBTablesTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.h2.table",
                ShellH2TableTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.db.group",
                ShellDBViewsTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.h2.view",
                ShellH2ViewTreeItem.class.getPackageName());
        // 查询分组与查询节点已统一到公共实现，不再有方言专属查询包
        assertEquals("cn.oyzh.easyshell.trees.db.object",
                ShellDBQueriesTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.db.object",
                ShellDBQueryTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.h2.terminal",
                ShellH2TerminalTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.h2",
                ShellH2TreeView.class.getPackageName());
        // 节点值已统一到公共层，各数据库不再维护重复的 XxxTreeItemValue
        assertEquals(ShellDBRootTreeItemValue.class,
                this.superTypeArg(ShellH2RootTreeItem.class, 0));
        assertEquals(ShellDBScopeTreeItemValue.class,
                this.superTypeArg(ShellH2SchemaTreeItem.class, 0));
        // 表分组基类直接继承数据库树节点基类，节点值类型固定在公共分组内部
        assertEquals(ShellDBTreeItem.class,
                ShellDBTablesTreeItem.class.getSuperclass());
        assertEquals(ShellDBTableTreeItemValue.class,
                this.superTypeArg(ShellH2TableTreeItem.class, 0));
        assertEquals(ShellDBTreeItem.class,
                ShellDBViewsTreeItem.class.getSuperclass());
        assertEquals(ShellDBViewTreeItemValue.class,
                this.superTypeArg(ShellH2ViewTreeItem.class, 0));
        // 查询分组继承公共查询分组，值类型固定为 ShellDBQueriesTreeItemValue
        assertEquals(ShellDBQueriesTreeItemValue.class,
                this.queryGroupValueType());
        assertEquals(ShellDBQueryTreeItemValue.class,
                this.superTypeArg(ShellDBQueryTreeItem.class, 0));
        assertEquals(ShellDBTerminalTreeItemValue.class,
                this.superTypeArg(ShellH2TerminalTreeItem.class, 0));
    }

    /**
     * 获取公共查询分组节点持有的值类型。
     *
     * @return 值类型
     */
    private Class<?> queryGroupValueType() {
        return (Class<?>) ((java.lang.reflect.ParameterizedType)
                ShellDBQueriesTreeItem.class.getGenericSuperclass())
                .getActualTypeArguments()[0];
    }

    /**
     * 获取节点类"直接父类"声明中的第 index 个泛型实参。
     *
     * @param clazz 节点类
     * @param index 泛型实参下标
     * @return 泛型实参类型
     */
    private Class<?> superTypeArg(Class<?> clazz, int index) {
        java.lang.reflect.Type superType = clazz.getGenericSuperclass();
        java.lang.reflect.Type arg = ((java.lang.reflect.ParameterizedType) superType).getActualTypeArguments()[index];
        // 泛型实参本身也可能是参数化类型（例如父节点泛型写成 ShellDBTablesTreeItem<XxxClient>）
        if (arg instanceof java.lang.reflect.ParameterizedType parameterized) {
            return (Class<?>) parameterized.getRawType();
        }
        return (Class<?>) arg;
    }

    /**
     * 测试树NodesAreStructuredLikeSqlite
     *
     * @throws Exception 异常
     */
    @Test
    public void testTreeNodesAreStructuredLikeSqlite() throws Exception {
        // 父节点类型由公共泛型声明表达（parent() 因泛型擦除返回公共基类）
        assertEquals(ShellDBTablesTreeItem.class, this.superTypeArg(ShellH2TableTreeItem.class, 3));
        assertEquals(ShellDBViewsTreeItem.class, this.superTypeArg(ShellH2ViewTreeItem.class, 3));
        // 查询分组已统一到公共实现，分组查找进一步上移到树节点基类（库节点与模式节点共用）
        assertEquals(ShellDBTreeItem.class,
                ShellH2SchemaTreeItem.class.getMethod("getQueryTypeChild").getDeclaringClass());
        // 表/视图分组已是单泛型公共实现，父节点类型由 parent() 统一收窄
        assertEquals(ShellDBTreeItem.class, ShellDBTablesTreeItem.class.getSuperclass());
        assertEquals(ShellDBTreeItem.class, ShellDBViewsTreeItem.class.getSuperclass());
        assertEquals(ShellH2RootTreeItem.class, this.superTypeArg(ShellH2SchemaTreeItem.class, 3));
        assertEquals(ShellH2TerminalTreeItem.class.getSuperclass(),
                ShellDBTreeItem.class);

        assertNotNull(ShellH2TableTreeItem.class
                .getConstructor(H2Table.class, RichTreeView.class));
        assertNotNull(ShellH2ViewTreeItem.class
                .getConstructor(H2View.class, RichTreeView.class));
        assertNotNull(ShellDBQueryTreeItem.class
                .getConstructor(ShellQuery.class,
                        RichTreeView.class));

        assertNotNull(ShellDBTablesTreeItem.class.getMethod("addTable", DBTable.class));
        assertNotNull(ShellDBViewsTreeItem.class.getMethod("addView", DBView.class));
        assertNotNull(ShellDBQueriesTreeItem.class.getMethod("addQuery",
                ShellQuery.class));
    }

    /**
     * 测试New表视图AppendToLoadedGroupsWithoutRebuilding树
     *
     * @throws Throwable 异常
     */
    @Test
    public void testNewTableAndViewAppendToLoadedGroupsWithoutRebuildingTree() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-h2-object-add-");
        Path file = directory.resolve("object-add");
        ShellConnect connect = new ShellConnect();
        connect.setId("h2-object-add-test");
        connect.setName("object-add");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client client = new ShellH2Client(connect);
        client.start();
        try {
            client.executeSqlSimple(null, client.schema(), "CREATE TABLE item (id INT PRIMARY KEY)");
            client.executeSqlSimple(null, client.schema(), "CREATE VIEW old_view AS SELECT \"ID\" FROM item");
            CountDownLatch startup = new CountDownLatch(1);
            try {
                Platform.startup(startup::countDown);
            } catch (IllegalStateException ex) {
                startup.countDown();
            }
            assertTrue(startup.await(10, TimeUnit.SECONDS));
            AtomicReference<ShellH2RootTreeItem> roots = new AtomicReference<>();
            AtomicReference<ShellH2SchemaTreeItem> schemas = new AtomicReference<>();
            AtomicReference<ShellDBTablesTreeItem<ShellH2Client>> tablesGroup = new AtomicReference<>();
            AtomicReference<ShellDBViewsTreeItem<ShellH2Client>> viewsGroup = new AtomicReference<>();
            this.onFx(() -> {
                ShellH2TreeView treeView = new ShellH2TreeView();
                treeView.setClient(client);
                ShellH2RootTreeItem root = treeView.root();
                root.loadChild();
                // 根节点首个模式是 INFORMATION_SCHEMA，必须显式取业务模式
                ShellH2SchemaTreeItem schema = root.schemaGroup("PUBLIC");
                roots.set(root);
                schemas.set(schema);
                schema.loadChild();
            });
            this.awaitTruthy(() -> schemas.get().getChildren().size() == 9);
            this.onFx(() -> {
                ShellH2SchemaTreeItem schema = schemas.get();
                ShellDBTablesTreeItem<ShellH2Client> tableGroup =
                        (ShellDBTablesTreeItem<ShellH2Client>) schema.unfilteredChildren().get(0);
                ShellDBViewsTreeItem<ShellH2Client> viewGroup =
                        (ShellDBViewsTreeItem<ShellH2Client>) schema.unfilteredChildren().get(1);
                tablesGroup.set(tableGroup);
                viewsGroup.set(viewGroup);
                tableGroup.loadChild();
                viewGroup.loadChild();
            });
            this.awaitTruthy(() -> tablesGroup.get().getObjectSize() != null
                    && viewsGroup.get().getObjectSize() != null);
            this.onFx(() -> {
                ShellH2RootTreeItem root = roots.get();
                ShellH2SchemaTreeItem schema = schemas.get();
                ShellDBTablesTreeItem<ShellH2Client> tableGroup = tablesGroup.get();
                ShellDBViewsTreeItem<ShellH2Client> viewGroup = viewsGroup.get();
                assertEquals(1, tableGroup.unfilteredChildrenSize());
                assertEquals(1, viewGroup.unfilteredChildrenSize());

                client.executeSqlSimple(null, client.schema(), "CREATE VIEW new_view AS SELECT \"ID\" FROM item");
                root.addView("PUBLIC", "new_view");
                client.executeSqlSimple(null, client.schema(), "CREATE TABLE new_table (id INT PRIMARY KEY)");
                root.addTable("PUBLIC", "new_table");

                assertSame(tableGroup, schema.unfilteredChildren().get(0));
                assertSame(viewGroup, schema.unfilteredChildren().get(1));
                assertEquals(2, tableGroup.unfilteredChildrenSize());
                assertTrue(tableGroup.unfilteredChildren().stream()
                        .filter(ShellH2TableTreeItem.class::isInstance)
                        .map(ShellH2TableTreeItem.class::cast)
                        // INFORMATION_SCHEMA 返回大写名，忽略大小写匹配
                        .anyMatch(item -> "new_table".equalsIgnoreCase(item.tableName())));
                assertEquals(2, viewGroup.unfilteredChildrenSize());
                assertTrue(viewGroup.unfilteredChildren().stream()
                        .filter(ShellH2ViewTreeItem.class::isInstance)
                        .map(ShellH2ViewTreeItem.class::cast)
                        .anyMatch(item -> "new_view".equalsIgnoreCase(item.viewName())));

                root.addView("PUBLIC", "new_view");
                root.addTable("PUBLIC", "new_table");
                assertEquals(2, tableGroup.unfilteredChildrenSize());
                assertEquals(2, viewGroup.unfilteredChildrenSize());
            });
        } finally {
            client.close();
            Files.walk(directory).sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }


    /**
     * 测试查询组UpsertsRemovesNodesWithoutRebuilding树
     *
     * @throws Throwable 异常
     */
    @Test
    public void testQueryGroupUpsertsAndRemovesNodesWithoutRebuildingTree() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-h2-query-tree-");
        Path file = directory.resolve("query-tree");
        ShellConnect connect = new ShellConnect();
        connect.setId("h2-query-tree-test");
        connect.setName("query-tree");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client client = new ShellH2Client(connect);
        client.start();
        CountDownLatch startup = new CountDownLatch(1);
        try {
            try {
                Platform.startup(startup::countDown);
            } catch (IllegalStateException ex) {
                startup.countDown();
            }
            assertTrue(startup.await(10, TimeUnit.SECONDS));
            AtomicReference<ShellH2RootTreeItem> roots = new AtomicReference<>();
            AtomicReference<ShellH2SchemaTreeItem> schemas = new AtomicReference<>();
            AtomicReference<ShellDBQueriesTreeItem> queryGroups = new AtomicReference<>();
            this.onFx(() -> {
                ShellH2TreeView treeView = new ShellH2TreeView();
                treeView.setClient(client);
                ShellH2RootTreeItem root = treeView.root();
                root.loadChild();
                ShellH2SchemaTreeItem schema = root.schemaGroup("PUBLIC");
                roots.set(root);
                schemas.set(schema);
                schema.loadChild();
            });
            this.awaitTruthy(() -> schemas.get().getChildren().size() == 9);
            this.onFx(() -> {
                ShellH2RootTreeItem root = roots.get();
                ShellH2SchemaTreeItem schema = schemas.get();
                ShellDBQueriesTreeItem queryGroup =
                        (ShellDBQueriesTreeItem) schema.unfilteredChildren().get(7);
                queryGroups.set(queryGroup);

                ShellQuery query = new ShellQuery();
                query.setUid("query-1");
                query.setName("first");
                query.setDbName("PUBLIC");
                root.upsertQuery(query);

                assertSame(queryGroup, schema.unfilteredChildren().get(7));
                assertEquals(1, queryGroup.unfilteredChildrenSize());
                ShellDBQueryTreeItem item =
                        (ShellDBQueryTreeItem) queryGroup.unfilteredChildren().getFirst();
                assertEquals("first", item.queryName());

                ShellQuery renamed = new ShellQuery();
                renamed.setUid("query-1");
                renamed.setName("renamed");
                renamed.setContent("SELECT 2");
                renamed.setDbName("PUBLIC");
                root.upsertQuery(renamed);
                assertEquals(1, queryGroup.unfilteredChildrenSize());
                assertEquals("renamed", item.queryName());
                assertEquals("SELECT 2", item.value().getContent());

                root.removeQuery(query);
                assertEquals(0, queryGroup.unfilteredChildrenSize());
                assertSame(queryGroup, schema.unfilteredChildren().get(7));
            });
        } finally {
            client.close();
            Files.walk(directory).sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }

    /**
     * 模式节点必须能构建查询页目标。
     * <p>
     * H2 查询分组挂在模式节点下，新增/打开查询事件携带的是 {@link ShellH2SchemaTreeItem}；
     * 该类不是 {@link ShellH2RootTreeItem} 的子类，若查询目标工厂只识别根节点会返回
     * {@code null}，导致新建查询在 ShellDBQueryMainTabController#init 处 NPE。
     */
    @Test
    public void testQueryTargetBuildsFromSchemaTreeItem() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-h2-query-target-");
        Path file = directory.resolve("target");
        ShellConnect connect = new ShellConnect();
        connect.setId("h2-query-target-test");
        connect.setName("target");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        ShellH2Client client = new ShellH2Client(connect);
        client.start();
        try {
            CountDownLatch startup = new CountDownLatch(1);
            try {
                Platform.startup(startup::countDown);
            } catch (IllegalStateException ex) {
                startup.countDown();
            }
            assertTrue(startup.await(10, TimeUnit.SECONDS));
            AtomicReference<ShellQueryTarget> target = new AtomicReference<>();
            this.onFx(() -> {
                ShellH2TreeView treeView = new ShellH2TreeView();
                treeView.setClient(client);
                ShellH2RootTreeItem root = treeView.root();
                root.loadChild();
                ShellH2SchemaTreeItem schema = root.schemaGroup("PUBLIC");
                assertNotNull(schema);
                // 复现新增/打开查询事件的入参：模式节点而非根节点
                target.set(ShellQueryTargets.of(schema));
            });
            assertNotNull("H2 模式节点应能构建查询页目标，否则新建查询 NPE", target.get());
            assertEquals(DBDialect.H2, target.get().getDialect());
        } finally {
            client.close();
            Files.walk(directory).sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> path.toFile().delete());
        }
    }


    /**
     * 测试H2表PagesMatchSqliteStructure
     *
     * @throws Exception 异常
     */
    @Test
    public void testH2TablePagesMatchSqliteStructure() throws Exception {
        String design = this.resourceText("/tabs/h2/table/shellH2TableDesignTab.fxml");
        assertTrue(design.contains("DBStatusTableView"));
        assertTrue(design.contains("fx:id=\"columnTable\""));
        assertTrue(design.contains("fx:id=\"indexTable\""));
        assertTrue(design.contains("fx:id=\"triggerTable\""));
        assertTrue(design.contains("fx:id=\"foreignKeyTable\""));
        assertTrue(design.contains("fx:id=\"checkTable\""));
        assertTrue(design.contains("fx:id=\"preview\""));
        assertTrue(design.contains("#doMoveUp"));
        assertTrue(design.contains("#doMoveDown"));
        assertTrue(design.contains("#refresh"));
        assertTrue(design.contains("valueName=\"commentControl\""));

        String extra = this.resourceText("/tabs/h2/table/shellH2TableColumnExtra.fxml");
        assertTrue(extra.contains("fx:id=\"defaultValue\""));
        assertTrue(extra.contains("fx:id=\"autoIncrement\""));
        assertTrue(extra.contains("fx:id=\"check\""));
        assertTrue(extra.contains("fx:id=\"generatedExpression\""));
        assertFalse(extra.contains("generatedStorage"));
        assertFalse(extra.contains("fx:id=\"comment\""));

        assertFalse(design.contains("WITHOUT ROWID"));
        assertFalse(design.contains("fx:id=\"strict\""));
        assertFalse(design.contains("valueName=\"whereControl\""));
        assertFalse(design.contains("valueName=\"methodControl\""));
        assertTrue(design.contains("valueName=\"typeControl\" text=\"%base.indexType\""));
        assertTrue(design.contains("valueName=\"uniqueControl\" text=\"%shell.h2.unique\""));
        assertTrue(design.contains("valueName=\"digitsControl\""));

        String records = this.resourceText("/tabs/db/record/shellDBRecordTab.fxml");
        assertTrue(records.contains("PageBox"));
        assertTrue(records.contains("ShellDBRecordTableView"));
        assertTrue(records.contains("fx:id=\"apply\""));
        assertTrue(records.contains("fx:id=\"discard\""));

        String viewDesign = this.resourceText("/tabs/db/view/shellDBViewDesignTab.fxml");
        assertTrue(viewDesign.contains("fx:id=\"comment\""));
        assertTrue(viewDesign.contains("fx:id=\"advancedTab\""));
        assertTrue(viewDesign.contains("text=\"%base.definition\""));
        assertFalse(viewDesign.contains("ShellH2QueryEditor"));

        // 旧方言查询页已统一到 tabs/db/query
        String query = this.resourceText("/tabs/db/query/shellDBQueryMainTab.fxml");
        assertTrue(query.contains("ShellDBQueryInfoTab"));
        assertTrue(query.contains("fx:id=\"infoTab\""));
        String querySelect = this.resourceText("/tabs/db/query/shellDBQuerySelectTab.fxml");
        assertTrue(querySelect.contains("ShellDBRecordTableView"));
        assertTrue(querySelect.contains("fx:id=\"apply\""));
        // H2 支持 EXPLAIN PLAN FOR，保留 explain 页签
        assertTrue(query.contains("ExplainSVGGlyph"));
    }

    /**
     * 测试数据ToolsUseWizardLayout
     *
     * @throws Exception 异常
     */
    @Test
    public void testDataToolsUseWizardLayout() throws Exception {
        for (String resource : List.of(
                "/fxml/db/data/shellDBDataExport.fxml",
                "/fxml/db/data/shellDBDataImport.fxml")) {
            String content = this.resourceText(resource);
            assertTrue(resource, content.contains("FXHeaderBar"));
            assertTrue(resource, content.contains("fx:id=\"step1\""));
            assertTrue(resource, content.contains("fx:id=\"step5\""));
        }
        String dump = this.resourceText("/fxml/db/data/shellDBDataDump.fxml");
        assertTrue(dump.contains("FXHeaderBar"));
        assertTrue(dump.contains("DBDataDumpTypeComboBox"));

        String runSql = this.resourceText("/fxml/db/data/shellDBDataRunFile.fxml");
        assertTrue(runSql.contains("FXHeaderBar"));
        assertTrue(runSql.contains("ChooseFileTextField"));

        String transport = this.resourceText("/fxml/db/data/shellDBDataTransport.fxml");
        assertTrue(transport.contains("FXHeaderBar"));
        assertTrue(transport.contains("DBDataTransportNameListView"));
        assertTrue(transport.contains("fx:id=\"sourceInfo\""));
        assertTrue(transport.contains("fx:id=\"targetInfo\""));
    }

    /**
     * 在 JavaFX 线程执行一段操作并等待结束。
     *
     * @param action 操作
     */
    private void onFx(Runnable action) throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                failure.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        if (failure.get() != null) {
            throw new AssertionError("FX step failed", failure.get());
        }
    }

    /**
     * 等待条件在 JavaFX 线程上成立。
     * <p>
     * 树节点为异步创建子节点，测试需要等待完成后再断言。
     *
     * @param condition 条件
     */
    private void awaitTruthy(java.util.function.BooleanSupplier condition) throws Exception {
        for (int i = 0; i < 300; i++) {
            CountDownLatch latch = new CountDownLatch(1);
            boolean[] result = new boolean[1];
            Platform.runLater(() -> {
                try {
                    result[0] = condition.getAsBoolean();
                } finally {
                    latch.countDown();
                }
            });
            assertTrue(latch.await(5, TimeUnit.SECONDS));
            if (result[0]) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("condition not satisfied in time");
    }

    /**
     * 获取resource文本
     *
     * @param resource 参数
     * @return 结果字符串
     * @throws Exception 异常
     */
    private String resourceText(String resource) throws Exception {
        try (InputStream input = ShellH2ArchitectureTest.class.getResourceAsStream(resource)) {
            assertNotNull("Missing resource: " + resource, input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 获取h2Keys
     *
     * @param resource 参数
     * @return 结果字符串
     * @throws Exception 异常
     */
    private Set<String> h2Keys(String resource) throws Exception {
        Properties properties = new Properties();
        try (InputStream input = ShellH2ArchitectureTest.class.getResourceAsStream(resource)) {
            assertNotNull("Missing i18n resource: " + resource, input);
            properties.load(input);
        }
        return properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith("shell.h2."))
                .collect(java.util.stream.Collectors.toSet());
    }

    /**
     * 测试FxmlResourcesAreWellFormed
     *
     * @throws Exception 异常
     */
    @Test
    public void testFxmlResourcesAreWellFormed() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        } catch (ParserConfigurationException ignored) {
            // Oracle JAXP in the runtime classpath does not expose this Xerces feature.
        }
        factory.setExpandEntityReferences(false);
        for (String resource : FXML_RESOURCES) {
            try (InputStream input = ShellH2ArchitectureTest.class.getResourceAsStream(resource)) {
                assertNotNull("Missing FXML resource: " + resource, input);
                String content = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                // 方言独立的数据页已由公共页替换，旧文件整文件注释保留，不参与解析
                if (content.trim().startsWith("<!--")) {
                    continue;
                }
                Document document = factory.newDocumentBuilder()
                        .parse(new java.io.ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)));
                assertNotNull(document.getDocumentElement());
            }
        }
    }

    /**
     * 触发器回退定义必须带模式
     * <p>
     * H2 是单连接方言（{@code DBConnectionScope.SINGLE}），会话模式不会随对象切换；
     * 回退生成的 {@code CREATE TRIGGER} 若不带模式，重建时会落到会话默认模式。
     *
     * @throws Exception 异常
     */
    @Test
    public void testTriggerDefinitionIsSchemaQualified() throws Exception {
        String source = Files.readString(
                Path.of("src/main/java/cn/oyzh/easyshell/h2/ShellH2Client.java"));
        String body = source.substring(source.indexOf("private String buildTriggerDefinition("));
        body = body.substring(0, body.indexOf("return builder.append(';')"));
        assertTrue("触发器名称未带模式", body.contains("H2GeneratorUtil.qualified(schema, triggerName)"));
        assertTrue("触发器所属表未带模式", body.contains("H2GeneratorUtil.qualified(schema, tableName)"));
    }

    /**
     * 测试FxmlResources加载Controllers
     *
     * @throws Exception 异常
     */
    @Test
    public void testFxmlResourcesLoadWithControllers() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(10, TimeUnit.SECONDS));
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch loaded = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                for (String resource : FXML_RESOURCES) {
                    URL url = ShellH2ArchitectureTest.class.getResource(resource);
                    // 方言独立的数据页已由公共页替换，旧文件整文件注释保留，不参与加载
                    if (this.resourceText(resource).trim().startsWith("<!--")) {
                        continue;
                    }
                    FXMLLoader loader = new FXMLLoader(url);
                    loader.setResources(I18nResourceBundle.INSTANCE);
                    loader.load();
                }
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                loaded.countDown();
            }
        });
        assertTrue(loaded.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("FXML load failed", error.get());
        }
    }

    /**
     * 表设计保存应把索引/触发器打包进 alterTableParam/createTableParam，
     * 不再在 alterTable 之外分散 DROP/CREATE，避免 CREATE 失败时对象丢失。
     */
    @Test
    public void tableDesignPacksIndexesAndTriggersIntoAlterParam() throws Exception {
        Path path = Path.of("src/main/java/cn/oyzh/easyshell/tabs/db/table/ShellDBTableDesignTabController.java");
        String source = Files.readString(path);
        // 旧 H2 实现整段注释保留，统一页的有效代码剔除行注释后再断言
        String code = source.replaceAll("(?m)^\\s*//.*$", "");
        assertTrue("createTableDesignParam 应打包索引", code.contains("createTableDesignParam(temp,"));
        assertTrue("alterTableDesignParam 应打包触发器", code.contains("alterTableDesignParam(temp,"));
        assertTrue("索引集合应随创建参数传入", code.contains("this.buildIndexes()"));
        assertTrue("触发器集合应随修改参数传入", code.contains("this.buildTriggers()"));
        assertTrue("应提供 buildIndexes", code.contains("private DBIndexs<DBIndex> buildIndexes()"));
        assertTrue("应提供 buildTriggers", code.contains("private DBTriggers<DBTrigger> buildTriggers()"));
    }
}
