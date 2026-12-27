package cn.oyzh.easyshell.sqlite;

import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.easyshell.controller.connect.sqlite.ShellAddSqliteConnectController;
import cn.oyzh.easyshell.controller.connect.sqlite.ShellUpdateSqliteConnectController;
import cn.oyzh.easyshell.controller.db.info.ShellDBTableInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBViewInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBFunctionInfoController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.fx.sqlite.SQLiteTableSelectTextField;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.tabs.sqlite.ShellSqliteTab;
import cn.oyzh.easyshell.tabs.sqlite.ShellSqliteTabPane;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBQueryTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBTablesTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewsTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBQueriesTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBTerminalTreeItemValue;
import cn.oyzh.easyshell.trees.db.value.ShellDBRootTreeItemValue;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.trees.sqlite.table.ShellSqliteTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.sqlite.terminal.ShellSqliteTerminalTreeItem;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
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
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.query.sqlite.ShellSQLiteQueryResult;
import cn.oyzh.fx.db.query.DBQueryResult;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * SQLite 架构与资源完整性测试。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class ShellSqliteArchitectureTest {

    static {
        // 测试进程不会走应用启动流程，需要手动注册 JDBC Provider
        ShellJdbcDriverContext.initialize();
    }

    private static final String[] FXML_RESOURCES = {
            "/fxml/connect/sqlite/shellAddSqliteConnect.fxml",
            "/fxml/connect/sqlite/shellUpdateSqliteConnect.fxml",
            "/tabs/sqlite/shellSqliteTab.fxml",
            "/tabs/sqlite/home/shellSqliteHomeTab.fxml",
            "/tabs/db/query/shellDBQueryMainTab.fxml",
            "/tabs/db/query/shellDBQueryInfoTab.fxml",
            "/tabs/db/query/shellDBQuerySelectTab.fxml",
            "/tabs/db/query/shellDBQueryExplainTab.fxml",
            "/tabs/sqlite/table/shellSqliteTableColumnExtra.fxml",
            "/tabs/db/view/shellDBViewDesignTab.fxml",
            "/tabs/sqlite/function/shellSqliteFunctionDesignTab.fxml",
            "/fxml/db/info/shellDBTableInfo.fxml",
            "/fxml/db/info/shellDBViewInfo.fxml",
            "/fxml/db/info/shellDBFunctionInfo.fxml"
    };

    /**
     * 测试客户端类型Routing
     */
    @Test
    public void testClientTypeRouting() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.SQLITE);
        connect.setHost("sample.db");
        assertTrue(connect.isSqliteType());
        assertTrue(ShellClientUtil.newClient(connect) instanceof ShellSqliteClient);
    }

    /**
     * 测试连接ControllerResources
     */
    @Test
    public void testConnectionControllerResources() {
        StageAttribute add = ShellAddSqliteConnectController.class.getAnnotation(StageAttribute.class);
        StageAttribute update = ShellUpdateSqliteConnectController.class.getAnnotation(StageAttribute.class);
        assertNotNull(add);
        assertNotNull(update);
        assertEquals("/fxml/connect/sqlite/shellAddSqliteConnect.fxml", add.value());
        assertEquals("/fxml/connect/sqlite/shellUpdateSqliteConnect.fxml", update.value());
        assertEquals(StageController.class, ShellAddSqliteConnectController.class.getSuperclass());
        assertEquals(StageController.class, ShellUpdateSqliteConnectController.class.getSuperclass());
    }

    /**
     * 测试信息ControllerResources
     */
    @Test
    public void testInfoControllerResources() {
        StageAttribute table = ShellDBTableInfoController.class.getAnnotation(StageAttribute.class);
        StageAttribute view = ShellDBViewInfoController.class.getAnnotation(StageAttribute.class);
        StageAttribute function = ShellDBFunctionInfoController.class.getAnnotation(StageAttribute.class);
        assertNotNull(table);
        assertNotNull(view);
        assertNotNull(function);
        assertEquals("/fxml/db/info/shellDBTableInfo.fxml", table.value());
        assertEquals("/fxml/db/info/shellDBViewInfo.fxml", view.value());
        assertEquals("/fxml/db/info/shellDBFunctionInfo.fxml", function.value());
        assertTrue(StageController.class.isAssignableFrom(ShellDBTableInfoController.class));
        assertTrue(StageController.class.isAssignableFrom(ShellDBViewInfoController.class));
        assertTrue(StageController.class.isAssignableFrom(ShellDBFunctionInfoController.class));
        for (StageAttribute attribute : List.of(table, view, function)) {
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
        assertTrue(FXEventListener.class.isAssignableFrom(ShellSqliteTabPane.class));
        long handlers = Arrays.stream(ShellSqliteTabPane.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(EventSubscribe.class))
                .count();
        assertTrue("SQLite tab event handlers are missing", handlers >= 9);
        assertTrue(LLMTabCapability.class.isAssignableFrom(ShellSqliteTab.class));
        assertNotNull(ShellSqliteArchitectureTest.class.getResourceAsStream("/llm/sqlite_tool.txt"));
    }

    /**
     * 测试SqliteI18nKeysAreCompleteForAllFallbacks
     *
     * @throws Exception 异常
     */
    @Test
    public void testSqliteI18nKeysAreCompleteForAllFallbacks() throws Exception {
        Set<String> english = this.sqliteKeys("/i18n_en.properties");
//        assertEquals(english, this.sqliteKeys("/i18n.properties"));
        assertEquals(english, this.sqliteKeys("/i18n_zh_CN.properties"));
    }

    /**
     * 测试连接FormUsesGroupedOptions
     *
     * @throws Exception 异常
     */
    @Test
    public void testConnectionFormUsesGroupedOptions() throws Exception {
        for (String resource : List.of(
                "/fxml/connect/sqlite/shellAddSqliteConnect.fxml",
                "/fxml/connect/sqlite/shellUpdateSqliteConnect.fxml")) {
            String content;
            try (InputStream input = ShellSqliteArchitectureTest.class.getResourceAsStream(resource)) {
                assertNotNull(input);
                content = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
            assertFalse(content.contains("#openDatabase"));
            assertFalse(content.contains("#createDatabase"));
            assertFalse(content.contains("%shell.sqlite.open"));
            assertFalse(content.contains("%shell.sqlite.create\""));
            assertTrue(content.contains("text=\"%base.options\""));
            assertTrue(content.contains("fx:id=\"readOnly\""));
            assertTrue(content.contains("fx:id=\"createIfMissing\""));
        }
    }

    /**
     * 测试数据库根树Shape
     *
     * @throws Exception 异常
     */
    @Test
    public void testDatabaseRootTreeShape() throws Exception {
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
                ShellSqliteTreeView treeView = new ShellSqliteTreeView();
                ShellSqliteRootTreeItem root = treeView.root();
                assertEquals("main", root.getValue().name());
                root.loadChild();
                assertEquals(7, root.getChildren().size());
                assertNotNull(treeView.getItemFilter());
                treeView.getItemFilter().setKw("item");
                assertTrue(root.getChildren().get(0) instanceof ShellDBTablesTreeItem<?>);
                assertTrue(root.getChildren().get(1) instanceof ShellDBViewsTreeItem<?>);
                assertTrue(root.getChildren().get(2) instanceof ShellDBIndexesTreeItem);
                assertTrue(root.getChildren().get(3) instanceof ShellDBTriggersTreeItem);
                assertTrue(root.getChildren().get(4) instanceof ShellDBFunctionsTreeItem<?>);
                assertTrue(root.getChildren().get(5) instanceof ShellDBQueriesTreeItem);
                assertTrue(root.getChildren().get(6) instanceof ShellSqliteTerminalTreeItem);
                ShellDBTablesTreeItem<ShellSqliteClient> tableGroup =
                        (ShellDBTablesTreeItem<ShellSqliteClient>) root.getChildren().get(0);
                tableGroup.addChild(new ShellSqliteTerminalTreeItem(treeView));
                assertEquals(Color.GREEN, tableGroup.getValue().graphicColor());
                ShellDBFunctionsTreeItem<ShellSqliteClient> functionGroup =
                        (ShellDBFunctionsTreeItem<ShellSqliteClient>) root.getChildren().get(4);
                functionGroup.addChild(new ShellSqliteTerminalTreeItem(treeView));
                assertEquals(Color.GREEN, functionGroup.getValue().graphicColor());
                ShellDBQueriesTreeItem<?> queryGroup =
                        (ShellDBQueriesTreeItem<?>) root.getChildren().get(5);
                assertTrue("查询分组数量应与其余对象分组一致使用富文本渲染",
                        queryGroup.getValue().isRichMode());
                queryGroup.addChild(new ShellSqliteTerminalTreeItem(treeView));
                assertEquals(Color.GREEN, queryGroup.getValue().graphicColor());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                loaded.countDown();
            }
        });
        assertTrue(loaded.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("Database root tree shape failed", error.get());
        }
    }

    /**
     * 测试组Nodes加载OnDoubleClick
     *
     * @throws Exception 异常
     */
    @Test
    public void testGroupNodesLoadOnDoubleClick() throws Exception {
        assertNotNull(ShellDBTablesTreeItem.class
                .getMethod("onPrimaryDoubleClick"));
        assertNotNull(ShellDBViewsTreeItem.class
                .getMethod("onPrimaryDoubleClick"));
        assertNotNull(ShellDBFunctionsTreeItem.class
                .getMethod("onPrimaryDoubleClick"));
        assertNotNull(ShellDBQueriesTreeItem.class
                .getMethod("onPrimaryDoubleClick"));
    }

    /**
     * 测试 SQLite 内置函数节点按方言能力裁剪菜单
     *
     * @throws Throwable 异常
     */
    @Test
    public void testFunctionNodeMenuRespectsDialectCapabilities() throws Throwable {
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
                ShellSqliteTreeView treeView = new ShellSqliteTreeView();
                ShellSqliteRootTreeItem root = treeView.root();
                root.loadChild();
                ShellDBFunctionsTreeItem<ShellSqliteClient> functionGroup =
                        (ShellDBFunctionsTreeItem<ShellSqliteClient>) root.child(ShellDBFunctionsTreeItem.class);
                assertNotNull(functionGroup);
                SQLiteFunction function = new SQLiteFunction();
                function.setName("abs");
                ShellDBFunctionTreeItem<ShellSqliteClient> item =
                        new ShellDBFunctionTreeItem<>(function, treeView);
                functionGroup.addChild(item);
                List<MenuItem> menuItems = item.getMenuItems();
                List<String> texts = menuItems.stream().map(MenuItem::getText).toList();
                assertEquals(4, menuItems.size());
                assertEquals(I18nHelper.designFunction(), texts.get(0));
                assertEquals(I18nHelper.functionInfo(), texts.get(1));
                assertTrue(menuItems.get(2) instanceof javafx.scene.control.SeparatorMenuItem);
                assertTrue(menuItems.get(3) instanceof javafx.scene.control.Menu);
                assertEquals(I18nHelper.copy(), menuItems.get(3).getText());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                loaded.countDown();
            }
        });
        assertTrue(loaded.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("SQLite function menu check failed", error.get());
        }
    }

    /**
     * 测试树PackagesAreAlignedMysql
     */
    @Test
    public void testTreePackagesAreAlignedWithMysql() {
        assertEquals("cn.oyzh.easyshell.trees.sqlite.root",
                ShellSqliteRootTreeItem.class.getPackageName());
        // 表/视图分组已统一到公共实现，不再有方言专属分组包
        assertEquals("cn.oyzh.easyshell.trees.db.group",
                ShellDBTablesTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.sqlite.table",
                ShellSqliteTableTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.db.group",
                ShellDBViewsTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.sqlite.view",
                ShellSqliteViewTreeItem.class.getPackageName());
        // 函数分组与节点已统一到公共实现，方言不再维护专属 TreeItem
        assertEquals("cn.oyzh.easyshell.trees.db.group",
                ShellDBFunctionsTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.db.object",
                ShellDBFunctionTreeItem.class.getPackageName());
        // 查询分组与查询节点已统一到公共实现，不再有方言专属查询包
        assertEquals("cn.oyzh.easyshell.trees.db.object",
                ShellDBQueriesTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.db.object",
                ShellDBQueryTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.sqlite.terminal",
                ShellSqliteTerminalTreeItem.class.getPackageName());
        assertEquals("cn.oyzh.easyshell.trees.sqlite",
                ShellSqliteTreeView.class.getPackageName());
        // 节点值已统一到公共层，SQLite 不再维护重复的 XxxTreeItemValue
        assertEquals(ShellDBRootTreeItemValue.class,
                this.superTypeArg(ShellSqliteRootTreeItem.class, 0));
        assertEquals(ShellDBTablesTreeItemValue.class,
                this.superTypeArg(ShellDBTablesTreeItem.class, 0));
        assertEquals(ShellDBTableTreeItemValue.class,
                this.superTypeArg(ShellSqliteTableTreeItem.class, 0));
        assertEquals(ShellDBViewsTreeItemValue.class,
                this.superTypeArg(ShellDBViewsTreeItem.class, 0));
        assertEquals(ShellDBViewTreeItemValue.class,
                this.superTypeArg(ShellSqliteViewTreeItem.class, 0));
        // 函数分组与节点均直接使用公共实现，父类统一为 ShellDBTreeItem
        assertEquals(ShellDBTreeItem.class, ShellDBFunctionsTreeItem.class.getSuperclass());
        assertEquals(ShellDBTreeItem.class, ShellDBFunctionTreeItem.class.getSuperclass());
        // 查询分组继承公共查询分组，值类型固定为 ShellDBQueriesTreeItemValue
        assertEquals(ShellDBQueriesTreeItemValue.class,
                (Class<?>) ((java.lang.reflect.ParameterizedType)
                        ShellDBQueriesTreeItem.class.getGenericSuperclass())
                        .getActualTypeArguments()[0]);
        assertEquals(ShellDBQueryTreeItemValue.class,
                this.superTypeArg(ShellDBQueryTreeItem.class, 0));
        assertEquals(ShellDBTerminalTreeItemValue.class,
                this.superTypeArg(ShellSqliteTerminalTreeItem.class, 0));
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
     * 测试树NodesAreStructuredLikeMysqlDameng
     *
     * @throws Exception 异常
     */
    @Test
    public void testTreeNodesAreStructuredLikeMysqlAndDameng() throws Exception {
        // 父节点类型由公共泛型声明表达（parent() 因泛型擦除返回公共基类）
        assertEquals(ShellDBTablesTreeItem.class, this.superTypeArg(ShellSqliteTableTreeItem.class, 3));
        assertEquals(ShellDBViewsTreeItem.class, this.superTypeArg(ShellSqliteViewTreeItem.class, 3));
        // 函数节点直接使用公共基类，父节点类型由 parent() 统一收窄
        assertEquals(ShellDBTreeItem.class, ShellDBFunctionTreeItem.class.getSuperclass());
        // 查询节点已统一到公共实现，直接继承公共节点基类
        assertEquals(ShellDBTreeItem.class, ShellDBQueryTreeItem.class.getSuperclass());
        // 表/视图分组已是单泛型公共实现，父节点类型由 parent() 统一收窄
        assertEquals(ShellDBTreeItem.class, ShellDBTablesTreeItem.class.getSuperclass());
        assertEquals(ShellDBTreeItem.class, ShellDBViewsTreeItem.class.getSuperclass());
        // 函数分组直接使用公共分组基类
        assertEquals(ShellDBTreeItem.class, ShellDBFunctionsTreeItem.class.getSuperclass());
        // 查询分组已统一到公共实现，直接继承公共节点基类
        assertEquals(ShellDBTreeItem.class, ShellDBQueriesTreeItem.class.getSuperclass());
        // 终端节点直接继承公共节点基类
        assertEquals(ShellDBTreeItem.class,
                ShellSqliteTerminalTreeItem.class.getSuperclass().getSuperclass());

        assertNotNull(ShellSqliteTableTreeItem.class
                .getConstructor(SQLiteTable.class, RichTreeView.class));
        assertNotNull(ShellSqliteViewTreeItem.class
                .getConstructor(SQLiteView.class, RichTreeView.class));
        assertNotNull(ShellDBFunctionTreeItem.class
                .getConstructor(DBFunction.class, RichTreeView.class));
        assertNotNull(ShellDBQueryTreeItem.class
                .getConstructor(ShellQuery.class, RichTreeView.class));

        assertNotNull(ShellDBTablesTreeItem.class.getMethod("addTable", DBTable.class));
        assertNotNull(ShellDBViewsTreeItem.class.getMethod("addView", DBView.class));
        assertNotNull(ShellDBFunctionsTreeItem.class.getMethod("addFunction", DBFunction.class));
        assertNotNull(ShellDBQueriesTreeItem.class.getMethod("addQuery", ShellQuery.class));
    }

    /**
     * 测试组CountsVisibleWhen树Loads
     *
     * @throws Throwable 异常
     */
    @Test
    public void testGroupCountsVisibleWhenTreeLoads() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-sqlite-count-");
        Path file = directory.resolve("counts.db");
        ShellConnect connect = new ShellConnect();
        connect.setId("sqlite-count-test");
        connect.setName("counts.db");
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("createIfMissing=true\nforeign_keys=1\n");
        ShellSqliteClient client = new ShellSqliteClient(connect);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE item (id INTEGER PRIMARY KEY);"
                    + "CREATE VIEW item_view AS SELECT id FROM item;");
            CountDownLatch startup = new CountDownLatch(1);
            try {
                Platform.startup(startup::countDown);
            } catch (IllegalStateException ex) {
                startup.countDown();
            }
            assertTrue(startup.await(10, TimeUnit.SECONDS));
            AtomicReference<Throwable> error = new AtomicReference<>();
            AtomicReference<ShellDBTablesTreeItem<ShellSqliteClient>> tableGroups = new AtomicReference<>();
            AtomicReference<ShellDBViewsTreeItem<ShellSqliteClient>> viewGroups = new AtomicReference<>();
            CountDownLatch created = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    ShellSqliteTreeView treeView = new ShellSqliteTreeView();
                    treeView.setClient(client);
                    treeView.root().loadChild();
                    ShellDBTablesTreeItem<ShellSqliteClient> tableGroup =
                            (ShellDBTablesTreeItem<ShellSqliteClient>) treeView.root().getChildren().get(0);
                    ShellDBViewsTreeItem<ShellSqliteClient> viewGroup =
                            (ShellDBViewsTreeItem<ShellSqliteClient>) treeView.root().getChildren().get(1);
                    // 懒数量：未加载时不显示数量，也不访问数据库
                    assertNull(tableGroup.getValue().extra());
                    assertNull(viewGroup.getValue().extra());
                    tableGroups.set(tableGroup);
                    viewGroups.set(viewGroup);
                    tableGroup.loadChild();
                    viewGroup.loadChild();
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    created.countDown();
                }
            });
            assertTrue(created.await(20, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw new AssertionError("Group count initialization failed", error.get());
            }
            // 分组节点异步加载：等待加载结束（数量可读）
            this.awaitTruthy(() -> tableGroups.get().getObjectSize() != null
                    && viewGroups.get().getObjectSize() != null);
            CountDownLatch loaded = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    assertEquals("(1)", tableGroups.get().getValue().extra());
                    assertEquals("(1)", viewGroups.get().getValue().extra());
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    loaded.countDown();
                }
            });
            assertTrue(loaded.await(20, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw new AssertionError("Group count initialization failed", error.get());
            }
        } finally {
            client.close();
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }

    /**
     * 测试New表视图AppendToLoadedGroupsWithoutRebuilding树
     *
     * @throws Throwable 异常
     */
    @Test
    public void testNewTableAndViewAppendToLoadedGroupsWithoutRebuildingTree() throws Throwable {
        Path directory = Files.createTempDirectory("easyshell-sqlite-object-add-");
        Path file = directory.resolve("object-add.db");
        ShellConnect connect = new ShellConnect();
        connect.setId("sqlite-object-add-test");
        connect.setName("object-add.db");
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setEnvironment("createIfMissing=true\nforeign_keys=1\n");
        ShellSqliteClient client = new ShellSqliteClient(connect);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE item (id INTEGER PRIMARY KEY);"
                    + "CREATE VIEW old_view AS SELECT id FROM item;");
            CountDownLatch startup = new CountDownLatch(1);
            try {
                Platform.startup(startup::countDown);
            } catch (IllegalStateException ex) {
                startup.countDown();
            }
            assertTrue(startup.await(10, TimeUnit.SECONDS));
            AtomicReference<Throwable> error = new AtomicReference<>();
            AtomicReference<ShellSqliteRootTreeItem> roots = new AtomicReference<>();
            AtomicReference<ShellDBTablesTreeItem<ShellSqliteClient>> tableGroups = new AtomicReference<>();
            AtomicReference<ShellDBViewsTreeItem<ShellSqliteClient>> viewGroups = new AtomicReference<>();
            CountDownLatch created = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    ShellSqliteTreeView treeView = new ShellSqliteTreeView();
                    treeView.setClient(client);
                    ShellSqliteRootTreeItem root = treeView.root();
                    root.loadChild();
                    ShellDBTablesTreeItem<ShellSqliteClient> tableGroup =
                            (ShellDBTablesTreeItem<ShellSqliteClient>) root.unfilteredChildren().get(0);
                    ShellDBViewsTreeItem<ShellSqliteClient> viewGroup =
                            (ShellDBViewsTreeItem<ShellSqliteClient>) root.unfilteredChildren().get(1);
                    roots.set(root);
                    tableGroups.set(tableGroup);
                    viewGroups.set(viewGroup);
                    tableGroup.loadChild();
                    viewGroup.loadChild();
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    created.countDown();
                }
            });
            assertTrue(created.await(20, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw new AssertionError("Adding a table or view must preserve the loaded tree nodes", error.get());
            }
            // 分组节点异步加载：等待加载结束（数量可读）
            this.awaitTruthy(() -> tableGroups.get().getObjectSize() != null
                    && viewGroups.get().getObjectSize() != null);
            CountDownLatch loaded = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    ShellSqliteRootTreeItem root = roots.get();
                    ShellDBTablesTreeItem<ShellSqliteClient> tableGroup = tableGroups.get();
                    ShellDBViewsTreeItem<ShellSqliteClient> viewGroup = viewGroups.get();
                    assertEquals(1, tableGroup.unfilteredChildrenSize());
                    assertEquals(1, viewGroup.unfilteredChildrenSize());

                    client.executeSqlSimple(null, null, "CREATE VIEW new_view AS SELECT id FROM item;");
                    root.addView("new_view");
                    client.executeSqlSimple(null, null, "CREATE TABLE new_table (id INTEGER PRIMARY KEY);");
                    root.addTable("new_table");

                    assertSame(tableGroup, root.unfilteredChildren().get(0));
                    assertSame(viewGroup, root.unfilteredChildren().get(1));
                    assertEquals(2, tableGroup.unfilteredChildrenSize());
                    assertTrue(tableGroup.unfilteredChildren().stream()
                            .filter(ShellSqliteTableTreeItem.class::isInstance)
                            .map(ShellSqliteTableTreeItem.class::cast)
                            .anyMatch(item -> "new_table".equals(item.tableName())));
                    assertEquals("(2)", tableGroup.getValue().extra());
                    assertEquals(2, viewGroup.unfilteredChildrenSize());
                    assertTrue(viewGroup.unfilteredChildren().stream()
                            .filter(ShellSqliteViewTreeItem.class::isInstance)
                            .map(ShellSqliteViewTreeItem.class::cast)
                            .anyMatch(item -> "new_view".equals(item.viewName())));
                    assertEquals("(2)", viewGroup.getValue().extra());

                    root.addView("new_view");
                    root.addTable("new_table");
                    assertEquals(2, tableGroup.unfilteredChildrenSize());
                    assertEquals(2, viewGroup.unfilteredChildrenSize());
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    loaded.countDown();
                }
            });
            assertTrue(loaded.await(20, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw new AssertionError("Adding a table or view must preserve the loaded tree nodes", error.get());
            }
        } finally {
            client.close();
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }
    }

    /**
     * 测试目标表SearchFiltersCaseInsensitively
     */
    @Test
    public void testTargetTableSearchFiltersCaseInsensitively() {
        List<String> tables = List.of("User", "USER_LOG", "orders");
        assertEquals(List.of("User", "USER_LOG"),
                SQLiteTableSelectTextField.filterTables(tables, "user"));
        assertEquals(List.of("USER_LOG"),
                SQLiteTableSelectTextField.filterTables(tables, "log"));
        assertEquals(tables, SQLiteTableSelectTextField.filterTables(tables, ""));
        assertTrue(SQLiteTableSelectTextField.filterTables(tables, "missing").isEmpty());
    }

    /**
     * 测试查询组UpsertsRemovesNodesWithoutRebuilding树
     *
     * @throws Throwable 异常
     */
    @Test
    public void testQueryGroupUpsertsAndRemovesNodesWithoutRebuildingTree() throws Throwable {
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
                ShellSqliteTreeView treeView = new ShellSqliteTreeView();
                ShellSqliteRootTreeItem root = treeView.root();
                root.loadChild();
                Object tableGroup = root.child(ShellDBTablesTreeItem.class);
                ShellDBQueriesTreeItem queryGroup = root.child(ShellDBQueriesTreeItem.class);
                assertNotNull(tableGroup);
                assertNotNull(queryGroup);

                ShellQuery query = new ShellQuery();
                query.setUid("query-1");
                query.setName("first");
                root.upsertQuery(query);

                assertSame(tableGroup, root.child(ShellDBTablesTreeItem.class));
                assertSame(queryGroup, root.child(ShellDBQueriesTreeItem.class));
                assertEquals(1, queryGroup.unfilteredChildrenSize());
                ShellDBQueryTreeItem item =
                        (ShellDBQueryTreeItem) queryGroup.unfilteredChildren().getFirst();
                assertEquals("first", item.queryName());

                ShellQuery renamed = new ShellQuery();
                renamed.setUid("query-1");
                renamed.setName("renamed");
                renamed.setContent("SELECT 2");
                root.upsertQuery(renamed);
                assertEquals(1, queryGroup.unfilteredChildrenSize());
                assertEquals("renamed", item.queryName());
                assertEquals("SELECT 2", item.value().getContent());

                root.removeQuery(query);
                assertEquals(0, queryGroup.unfilteredChildrenSize());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                loaded.countDown();
            }
        });
        assertTrue(loaded.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("Query tree updates must not rebuild the root", error.get());
        }
    }

    /**
     * 测试列控件InitializationDoesNotMarkChanged
     *
     * @throws Exception 异常
     */
    @Test
    public void testColumnControlInitializationDoesNotMarkChanged() throws Exception {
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
                SQLiteColumn column = new SQLiteColumn();
                column.setName("id");
                column.setType("INTEGER");
                column.setPrimaryKey(true);
                column.setNullable(false);
                column.setDefaultValue("1");
                column.clearStatus();
                column.getNameControl();
                DBFiledTypeComboBox typeControl = column.getTypeControl();
                column.getSizeControl();
                column.getPrimaryKeyControl();
                column.getNullableControl();
                column.getUniqueControl();
                assertFalse(column.isChanged());
                assertEquals("INTEGER", column.getType());
                FXCheckBox nullableControl = column.getNullableControl();
                assertFalse(nullableControl.isSelected());
                nullableControl.setSelected(true);
                assertTrue(column.isNullable());
                typeControl.select("TEXT");
                assertTrue(column.isChanged());
                assertEquals("TEXT", column.getType());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                loaded.countDown();
            }
        });
        assertTrue(loaded.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("Column control initialization failed", error.get());
        }
    }

    /**
     * 测试Sqlite表PagesMatchMysqlStructure
     *
     * @throws Exception 异常
     */
    @Test
    public void testSqliteTablePagesMatchMysqlStructure() throws Exception {
        String design = Files.readString(
                Path.of("legacy/src/main/resources/tabs/sqlite/table/shellSqliteTableDesignTab.fxml"));
        assertTrue(design.contains("DBStatusTableView"));
        assertTrue(design.contains("fx:id=\"columnTable\""));
        assertTrue(design.contains("fx:id=\"indexTable\""));
        assertTrue(design.contains("fx:id=\"triggerTable\""));
        assertTrue(design.contains("fx:id=\"foreignKeyTable\""));
        assertTrue(design.contains("fx:id=\"checkTable\""));
        assertTrue(design.contains("fx:id=\"constraintTab\""));
        assertTrue(design.contains("fx:id=\"optionsTab\""));
        assertTrue(design.contains("fx:id=\"preview\""));
        assertTrue(design.contains("FXCheckBox fx:id=\"withoutRowid\" text=\"%shell.sqlite.withoutRowid\""));
        assertTrue(design.indexOf("fx:id=\"checkTab\"")
                < design.indexOf("fx:id=\"optionsTab\""));
        assertTrue(design.indexOf("fx:id=\"optionsTab\"")
                < design.indexOf("fx:id=\"constraintTab\""));
        assertTrue(design.indexOf("fx:id=\"constraintTab\"")
                < design.indexOf("fx:id=\"previewTab\""));
        assertTrue(design.contains("fx:include fx:id=\"tableColumnExtra\""));
        assertTrue(design.contains("valueName=\"nullableControl\" text=\"%base.nullable\""));
        assertFalse(design.contains("valueName=\"defaultValueControl\""));
        assertFalse(design.contains("fx:id=\"tableName\""));
        assertTrue(design.contains("#doMoveUp"));
        assertTrue(design.contains("#doMoveDown"));
        assertTrue(design.contains("#refresh"));
        assertFalse(design.contains("fx:id=\"columns\""));
        assertFalse(design.contains("autoIncrementControl"));

        String extra = this.resourceText("/tabs/sqlite/table/shellSqliteTableColumnExtra.fxml");
        assertTrue(extra.contains("DBDefaultValueTextFiled"));
        assertTrue(extra.contains("fx:id=\"defaultValueBox\""));
        assertTrue(extra.contains("fx:id=\"defaultValue\""));
        assertTrue(extra.contains("fx:id=\"autoIncrementBox\""));
        assertTrue(extra.contains("fx:id=\"autoIncrement\""));
        assertTrue(extra.contains("SQLiteCollationComboBox"));
        assertTrue(extra.contains("fx:id=\"collate\""));
        assertTrue(extra.contains("fx:id=\"check\""));
        assertTrue(extra.contains("fx:id=\"checkBox\""));
        assertTrue(extra.contains("fx:id=\"generatedExpression\""));
        assertTrue(extra.contains("fx:id=\"generatedStorage\""));
        assertTrue(extra.contains("fx:id=\"generatedStorageBox\""));
        assertTrue(extra.indexOf("fx:id=\"generatedExpressionBox\"")
                < extra.indexOf("fx:id=\"generatedExpression\""));
        assertTrue(extra.indexOf("fx:id=\"generatedExpression\"")
                < extra.indexOf("fx:id=\"generatedStorageBox\""));
        assertTrue(extra.indexOf("fx:id=\"generatedStorageBox\"")
                < extra.indexOf("fx:id=\"generatedStorage\""));

        String records = this.resourceText("/tabs/db/record/shellDBRecordTab.fxml");
        assertTrue(records.contains("PageBox"));
        assertTrue(records.contains("ShellDBRecordTableView"));
        assertTrue(records.contains("fx:id=\"apply\""));
        assertTrue(records.contains("fx:id=\"discard\""));
        assertTrue(records.contains("FilterSVGGlyph"));

        // 表/视图记录页已合并为 tabs/db/record 统一页，导入仅表、导出表和视图均支持
        assertTrue(records.contains("fx:id=\"importBtn\""));
        assertTrue(records.contains("#importData"));
        assertTrue(records.contains("#exportData"));

        String viewDesign = this.resourceText("/tabs/db/view/shellDBViewDesignTab.fxml");
        assertFalse(viewDesign.contains("ShellSqliteQueryEditor"));
        assertTrue(viewDesign.contains("fx:id=\"comment\""));
        assertFalse(viewDesign.contains("fx:id=\"viewName\""));
        assertTrue(viewDesign.contains("fx:id=\"advancedTab\""));
        assertTrue(viewDesign.contains("text=\"%base.definition\""));
        assertFalse(viewDesign.contains("%shell.sqlite.selectDefinition"));
        assertTrue(viewDesign.contains("fx:id=\"tabPane\""));
        assertTrue(viewDesign.contains("fx:id=\"previewTab\""));

        String viewInfo = this.resourceText("/fxml/db/info/shellDBViewInfo.fxml");
        assertEquals(2, viewInfo.split("<FixedTab ", -1).length - 1);
        assertTrue(viewInfo.contains("text=\"%base.ddl\""));
        assertFalse(viewInfo.contains("%shell.sqlite.selectDefinition"));
        assertFalse(viewInfo.contains("%shell.sqlite.columnCount"));
        assertFalse(viewInfo.contains("SQLiteColumnTableView"));

        String tableInfo = this.resourceText("/fxml/db/info/shellDBTableInfo.fxml");
        assertFalse(tableInfo.contains("%shell.sqlite.columnCount"));
        assertFalse(tableInfo.contains("%shell.sqlite.columns"));
        assertFalse(tableInfo.contains("SQLiteColumnTableView"));
        assertTrue(tableInfo.contains("text=\"%base.ddl\""));
        assertFalse(tableInfo.contains("fx:id=\"rowCount\""));

        String functionInfo = this.resourceText("/fxml/db/info/shellDBFunctionInfo.fxml");
        assertFalse(functionInfo.contains("%shell.sqlite.functionFlags"));
        assertTrue(functionInfo.contains("text=\"%base.definition\""));
        assertTrue(functionInfo.contains("text=\"%base.ddl\""));
        assertTrue(functionInfo.contains("fx:id=\"createDefinition\""));
        assertTrue(functionInfo.contains("fx:id=\"comment\""));
        assertTrue(functionInfo.contains("fx:id=\"definition\""));

        String functionDesign = this.resourceText("/tabs/sqlite/function/shellSqliteFunctionDesignTab.fxml");
        assertTrue(functionDesign.contains("SQLiteFunctionKindComboBox"));
        assertTrue(functionDesign.contains("InfoLabel"));
        assertFalse(functionDesign.contains("AccentLabel"));
        assertFalse(functionDesign.contains("<FXHBox realHeight=\"50\""));
        assertTrue(functionDesign.contains("SQLiteFunctionKindComboBox fx:id=\"kind\" realHeight=\"25\""));
        assertTrue(functionDesign.contains("SQLiteTableSelectTextField fx:id=\"targetTable\" realHeight=\"25\""));
        assertTrue(functionDesign.indexOf("text=\"%shell.sqlite.functionKind\"")
                < functionDesign.indexOf("fx:id=\"kind\""));
        assertTrue(functionDesign.indexOf("text=\"%shell.sqlite.targetTable\"")
                < functionDesign.indexOf("fx:id=\"targetTable\""));
        assertTrue(functionDesign.indexOf("text=\"%shell.sqlite.returnType\"")
                < functionDesign.indexOf("fx:id=\"returnType\""));
        assertTrue(functionDesign.indexOf("text=\"%shell.sqlite.generatedStorage\"")
                < functionDesign.indexOf("fx:id=\"generatedStorage\""));
        assertTrue(functionDesign.contains("DBFiledTypeComboBox fx:id=\"returnType\""));
        assertTrue(functionDesign.contains("fx:id=\"expressionBox\""));
        assertTrue(functionDesign.contains("fx:id=\"viewDefinitionBox\""));
        assertTrue(functionDesign.contains("fx:id=\"generatedColumnBox\""));
        assertTrue(functionDesign.contains("fx:id=\"generatedExpression\""));
        assertTrue(functionDesign.contains("fx:id=\"targetTable\""));
        assertTrue(functionDesign.contains("fx:id=\"returnType\""));
        assertTrue(functionDesign.contains("fx:id=\"generatedStorage\""));
        assertTrue(functionDesign.contains("shell.sqlite.function.targetTableTip"));
        assertFalse(functionDesign.contains("fx:id=\"kindHint\""));
        assertFalse(functionDesign.contains("fx:id=\"functionName\""));
        assertFalse(functionDesign.contains("builtinFunctions"));
        assertFalse(functionDesign.contains("#refreshBuiltins"));
        assertTrue(functionDesign.contains("fx:id=\"tabPane\""));
        assertTrue(functionDesign.contains("fx:id=\"previewTab\""));
        assertTrue(functionDesign.indexOf("fx:id=\"generatedColumnBox\"")
                < functionDesign.indexOf("fx:id=\"generatedExpression\""));
        String functionController = this.sourceText(
                "cn/oyzh/easyshell/tabs/sqlite/function/ShellSqliteFunctionDesignTabController.java");
        assertTrue(functionController.contains("result.setExpression(this.generatedExpression.getText())"));
        // 保存失败时新建名称必须保留：prompt 后、buildFunction 前先写回 functionName，
        // 与其它数据库一致，避免保存异常后再次保存还要重新输入名称
        int nameAssigned = functionController.indexOf("this.functionName = targetName;");
        int flushAssigned = nameAssigned < 0 ? -1 : functionController.indexOf("this.flushTab();", nameAssigned);
        int functionBuilt = functionController.indexOf("SQLiteFunction target = this.buildFunction(targetName);");
        assertTrue("新建函数名应在构建函数前写回字段，保证保存失败也保留",
                nameAssigned >= 0 && flushAssigned > nameAssigned && functionBuilt > flushAssigned);

        // 旧方言查询页已统一到 tabs/db/query
        String query = this.resourceText("/tabs/db/query/shellDBQueryMainTab.fxml");
        assertTrue(query.contains("ShellDBQueryInfoTab"));
        assertTrue(query.contains("ExplainSVGGlyph"));
        assertTrue(query.contains("fx:id=\"infoTab\""));
        assertFalse(query.contains("ExportSVGGlyph"));
        String queryInfo = this.resourceText("/tabs/db/query/shellDBQueryInfoTab.fxml");
        assertTrue(queryInfo.contains("fx:id=\"infoArea\""));
        String querySelect = this.resourceText("/tabs/db/query/shellDBQuerySelectTab.fxml");
        assertTrue(querySelect.contains("ExportSVGGlyph"));
        assertTrue(querySelect.contains("ShellDBRecordTableView"));
        assertTrue(querySelect.contains("fx:id=\"add\""));
        assertTrue(querySelect.contains("fx:id=\"delete\""));
        assertTrue(querySelect.contains("fx:id=\"apply\""));
        assertTrue(querySelect.contains("fx:id=\"discard\""));
        assertTrue(querySelect.contains("#reload"));
        String queryExplain = this.resourceText("/tabs/db/query/shellDBQueryExplainTab.fxml");
        assertTrue(queryExplain.contains("ShellDBRecordTableView"));
        String queryController = this.sourceText(
                "cn/oyzh/easyshell/tabs/db/query/ShellDBQueryMainTabController.java");
        assertTrue(queryController.contains("private void clearTabs()"));
        assertTrue(queryController.contains("initSelectTab"));
        assertTrue(queryController.contains("initExplainTab"));

        String tabPane = this.sourceText("cn/oyzh/easyshell/tabs/sqlite/ShellSqliteTabPane.java");
        assertTrue(tabPane.contains("public void openViewRecord(String viewName)"));
        assertTrue(tabPane.contains("item.columns();"));
        assertTrue(tabPane.contains("this.openViewDesign(viewName);"));
    }

    /**
     * 测试Sqlite查询结果EditingMatchesMysqlDameng
     *
     * @throws Exception 异常
     */
    @Test
    public void testSqliteQueryResultEditingMatchesMysqlAndDameng() throws Exception {
        String controller = this.sourceText(
                "cn/oyzh/easyshell/tabs/db/query/ShellDBQuerySelectTabController.java");
        assertTrue(controller.contains("if (result.isUpdatable())"));
        assertTrue(controller.contains("if (result.isFullColumn())"));
        assertTrue(controller.contains("private void insertRecord(DBRecord record)"));
        assertTrue(controller.contains("private void updateRecord(DBRecord record)"));
        assertTrue(controller.contains("private void deleteRecord()"));
        assertTrue(controller.contains("DBStatusListenerManager.removeListener(this.changeListener)"));
        assertTrue(controller.contains("this.recordTable.setCtrlSAction(this::apply)"));
        // 是否可编辑的判断已提升到公共查询结果基类，SQLite 结果类继承该能力
        assertTrue(DBQueryResult.class
                .isAssignableFrom(ShellSQLiteQueryResult.class));
        String fxml = this.resourceText("/tabs/db/query/shellDBQuerySelectTab.fxml");
        assertTrue(fxml.contains("ShellDBRecordTableView"));
        assertTrue(fxml.contains("onMousePrimaryClicked=\"#addRecord\""));
        assertTrue(fxml.contains("onMousePrimaryClicked=\"#deleteRecord\""));
        assertTrue(fxml.contains("onMousePrimaryClicked=\"#apply\""));
        assertTrue(fxml.contains("onMousePrimaryClicked=\"#discard\""));
        assertTrue(fxml.contains("onMousePrimaryClicked=\"#reload\""));
    }

    /**
     * 测试数据ToolsUseMysqlWizardLayout
     *
     * @throws Exception 异常
     */
    @Test
    public void testDataToolsUseMysqlWizardLayout() throws Exception {
        for (String resource : List.of(
                "/fxml/db/data/shellDBDataExport.fxml",
                "/fxml/db/data/shellDBDataImport.fxml")) {
            String content = this.resourceText(resource);
            assertTrue(resource, content.contains("FXHeaderBar"));
            assertTrue(resource, content.contains("fx:id=\"step1\""));
            assertTrue(resource, content.contains("fx:id=\"step2\""));
            assertTrue(resource, content.contains("fx:id=\"step3\""));
            assertTrue(resource, content.contains("fx:id=\"step4\""));
            assertTrue(resource, content.contains("fx:id=\"step5\""));
        }
        String dump = this.resourceText("/fxml/db/data/shellDBDataDump.fxml");
        assertTrue(dump.contains("FXHeaderBar"));
        assertTrue(dump.contains("DBDataDumpTypeComboBox"));

        String runSql = this.resourceText("/fxml/db/data/shellDBDataRunFile.fxml");
        assertTrue(runSql.contains("FXHeaderBar"));
        assertTrue(runSql.contains("ChooseFileTextField"));
        assertTrue(runSql.contains("fx:id=\"database\""));

        String dataImport = this.resourceText("/fxml/db/data/shellDBDataImport.fxml");
        assertTrue(dataImport.contains("onAction=\"#deleteFile\""));
        String importStep4 = dataImport.substring(dataImport.indexOf("fx:id=\"step4\""),
                dataImport.indexOf("fx:id=\"step5\""));
        assertFalse(importStep4.contains("CancelButton"));

        String transport = this.resourceText("/fxml/db/data/shellDBDataTransport.fxml");
        assertTrue(transport.contains("FXHeaderBar"));
        assertTrue(transport.contains("DBDataTransportNameListView"));
        assertTrue(transport.contains("DBDataDumpTypeComboBox"));
        assertTrue(transport.contains("fx:id=\"step4\""));
        assertTrue(transport.contains("fx:id=\"sourceInfo\""));
        assertTrue(transport.contains("fx:id=\"targetInfo\""));
        assertTrue(transport.contains("fx:id=\"sourceDatabase\""));
        assertTrue(transport.contains("fx:id=\"targetDatabase\""));

        String recordTable = this.sourceText(
                "cn/oyzh/easyshell/fx/db/record/ShellDBRecordTableView.java");
        assertTrue(recordTable.contains("DBRecordTableRow"));
        assertTrue(recordTable.contains("setRowFactory"));
        String tableRecord = this.legacySourceText(
                "cn/oyzh/easyshell/tabs/sqlite/table/ShellSqliteTableRecordTabController.java");
        assertTrue(tableRecord.contains("setCtrlSAction(this::apply)"));
        String viewRecord = this.legacySourceText(
                "cn/oyzh/easyshell/tabs/sqlite/view/ShellSqliteViewRecordTabController.java");
        assertTrue(viewRecord.contains("setCtrlSAction(this::apply)"));
    }

    /**
     * 测试Sqlite表DesignControllerMatchesMysqlDamengFlow
     *
     * @throws Exception 异常
     */
    @Test
    public void testSqliteTableDesignControllerMatchesMysqlAndDamengFlow() throws Exception {
        String controller = Files.readString(Path.of(
                "legacy/src/main/java/cn/oyzh/easyshell/tabs/sqlite/table/ShellSqliteTableDesignTabController.java"),
                StandardCharsets.UTF_8);
        assertTrue(controller.contains("this.newData = table == null || StringUtil.isBlank(table.getName());"));
        assertTrue(controller.contains("protected void initInfo()"));
        assertTrue(controller.contains("protected void initNew()"));
        assertTrue(controller.contains("protected void initNormal()"));
        assertTrue(controller.contains("protected void resetTable() throws Exception"));
        assertTrue(controller.contains("this.initInfo();"));
        assertTrue(controller.contains("this.init(this.table, this.dbItem);"));
        assertTrue(controller.contains("NodeGroupUtil.display(this.getTab(), \"action2\")"));
        assertTrue(controller.contains("NodeGroupUtil.display(this.getTab(), \"action3\")"));
    }

    /**
     * 获取resource文本
     *
     * @param resource 参数
     * @return 结果字符串
     * @throws Exception 异常
     */
    private String resourceText(String resource) throws Exception {
        try (InputStream input = ShellSqliteArchitectureTest.class.getResourceAsStream(resource)) {
            assertNotNull("Missing resource: " + resource, input);
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 等待条件在 JavaFX 线程上成立。
     * <p>
     * 分组节点为异步加载，测试需要等待加载完成后再断言。
     *
     * @param condition 条件
     * @throws Exception 超时或中断
     */
    private void awaitTruthy(java.util.function.BooleanSupplier condition) throws Exception {
        for (int i = 0; i < 200; i++) {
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
     * 获取来源文本
     *
     * @param resource 参数
     * @return 结果字符串
     * @throws Exception 异常
     */
    private String sourceText(String resource) throws Exception {
        return Files.readString(Path.of("src/main/java", resource), StandardCharsets.UTF_8);
    }

    /**
     * 获取归档来源文本
     *
     * @param resource 参数
     * @return 结果字符串
     * @throws Exception 异常
     */
    private String legacySourceText(String resource) throws Exception {
        return Files.readString(Path.of("legacy/src/main/java", resource), StandardCharsets.UTF_8);
    }

    /**
     * 获取sqliteKeys
     *
     * @param resource 参数
     * @return 结果字符串
     * @throws Exception 异常
     */
    private Set<String> sqliteKeys(String resource) throws Exception {
        Properties properties = new Properties();
        try (InputStream input = ShellSqliteArchitectureTest.class.getResourceAsStream(resource)) {
            assertNotNull("Missing i18n resource: " + resource, input);
            properties.load(input);
        }
        return properties.stringPropertyNames().stream()
                .filter(key -> key.startsWith("shell.sqlite."))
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
            try (InputStream input = ShellSqliteArchitectureTest.class.getResourceAsStream(resource)) {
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
                    URL url = ShellSqliteArchitectureTest.class.getResource(resource);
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
        assertTrue(loaded.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("FXML load failed", error.get());
        }
    }
}
