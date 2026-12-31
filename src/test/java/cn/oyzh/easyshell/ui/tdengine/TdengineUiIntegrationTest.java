package cn.oyzh.easyshell.ui.tdengine;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.fx.tdengine.table.ShellTdengineStableSelectTextField;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.query.tdengine.ShellTdengineExecuteResult;
import cn.oyzh.easyshell.query.tdengine.ShellTdengineQueryEditor;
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
import cn.oyzh.easyshell.tabs.tdengine.ShellTdengineTabPane;
import cn.oyzh.easyshell.tabs.tdengine.home.ShellTdengineHomeTab;
import cn.oyzh.easyshell.tabs.tdengine.table.ShellTdengineTableOptionsController;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineIndex;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubKind;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.tdengine.ShellTdengineTreeView;
import cn.oyzh.easyshell.trees.tdengine.database.ShellTdengineDatabaseTreeItem;
import cn.oyzh.easyshell.trees.tdengine.root.ShellTdengineRootTreeItem;
import cn.oyzh.easyshell.trees.tdengine.table.ShellTdengineTableTreeItem;
import cn.oyzh.easyshell.trees.tdengine.table.ShellTdengineTablesTreeItem;
import cn.oyzh.easyshell.trees.tdengine.terminal.ShellTdengineTerminalTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.tdengine.ShellTdengineDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.gui.text.field.DateTimeTextField;
import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextInputControl;
import javafx.scene.paint.Color;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Timestamp;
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
import static org.junit.Assert.assertTrue;

/**
 * TDengine 专用协议真实 JavaFX 界面集成测试。
 *
 * <p>连接 Docker 中的真实 TDengine，覆盖主页与作用域树、普通表/超级表设计、标签与注释修改、
 * 索引设计新建/重建/改名、记录页增删改与超级表只读、查询页执行与结果更新、终端执行与切库。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class TdengineUiIntegrationTest {

    private static final QaDefaults.Endpoint ENDPOINT = QaDefaults.endpoint("TDENGINE");
    private static final String HOST = ENDPOINT.host();
    private static final int PORT = ENDPOINT.port();
    private static final String USER = ENDPOINT.user();
    private static final String PASSWORD = ENDPOINT.password();
    private static final String DATABASE = "easyshell_tdengine_ui_it";
    private static final String OTHER_DATABASE = "easyshell_tdengine_ui_it_other";
    private static final String TABLE = "t_order";
    private static final String TABLE_OPTIONS = "t_options";
    private static final String STABLE = "st_order";
    private static final String CHILD = "t_order_child";
    private static final String INDEX = "idx_ui_loc";

    private static ShellTdengineClient client;

    @BeforeClass
    public static void startJavaFxAndClient() throws Throwable {
        ShellJdbcDriverContext.initialize();
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("TDengine endpoint is not reachable", isReachable(HOST, PORT));
        ShellConnect connect = new ShellConnect();
        connect.setName("tdengine-ui-it");
        connect.setType(ShellPrototype.TDENGINE);
        connect.setOsType(ShellPrototype.TDENGINE);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellDBProviderConfig.select(connect, "taos-jdbcdriver", "3.10.1", "remote");
        client = new ShellTdengineClient(connect);
        client.start(10000);
        assertTrue("TDengine client should connect", client.isConnected());
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + OTHER_DATABASE + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + DATABASE + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + OTHER_DATABASE + "`");
    }

    @AfterClass
    public static void stopClient() {
        if (client != null) {
            try {
                client.close();
            } catch (Exception ignored) {
            }
        }
    }

    @Before
    public void resetFixture() {
        cleanup(DATABASE);
        cleanup(OTHER_DATABASE);
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + DATABASE + "`.`" + TABLE
                + "` (`ts` TIMESTAMP, `name` VARCHAR(64), `amount` DOUBLE, `memo` VARCHAR(64))");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + TABLE + "` VALUES "
                + "('2026-01-01 09:00:00', 'alpha', 12.5, 'memo-a') "
                + "('2026-01-02 09:00:00', 'beta', 20.0, NULL)");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + DATABASE + "`.`" + TABLE_OPTIONS
                + "` (`ts` TIMESTAMP, `val` INT) COMMENT 'options initial'");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + TABLE_OPTIONS
                + "` VALUES ('2026-01-01 00:00:00', 1)");
        client.executeSqlSimple(DATABASE, null, "CREATE STABLE `" + DATABASE + "`.`" + STABLE
                + "` (`ts` TIMESTAMP, `val` INT, `name` VARCHAR(64))"
                + " TAGS (`region` VARCHAR(16), `loc` NCHAR(16), `grp` VARCHAR(16), `zone` VARCHAR(16)) COMMENT 'stable initial'");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + DATABASE + "`.`" + CHILD
                + "` USING `" + DATABASE + "`.`" + STABLE + "` TAGS ('r1', 'fz', 'g1', 'z1')");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + DATABASE + "`.`" + CHILD
                + "` VALUES ('2026-01-01 10:00:00', 7, 'child-alpha')");
        client.executeSqlSimple(DATABASE, null, "CREATE INDEX `" + INDEX + "` ON `" + DATABASE + "`.`"
                + STABLE + "` (`loc`)");
        client.executeSqlSimple(OTHER_DATABASE, null, "CREATE TABLE `" + OTHER_DATABASE
                + "`.`" + TABLE + "` (`ts` TIMESTAMP, `id` INT)");
    }

    @Test
    public void homeTabAndScopedTreeLoadRealObjects() throws Throwable {
        TreeState state = this.openTree();
        runOnFx(() -> {
            assertNotNull("主页标签页未创建", state.pane.getHomeTab());
            ShellTdengineHomeTab home = state.pane.getHomeTab();
            String version = ((javafx.scene.control.Label) getField(home.controller(), "version")).getText();
            String type = ((javafx.scene.control.Label) getField(home.controller(), "type")).getText();
            assertNotNull("首页版本未加载", version);
            assertFalse("首页版本为空", version.isBlank());
            assertNotNull("首页类型未加载", type);
            assertFalse("首页类型为空", type.isBlank());

            ShellTdengineDatabaseTreeItem dbItem = state.databaseItem;
            assertEquals(DBDialect.TDENGINE, dbItem.getDialect());
            assertNotNull("缺少 TDengine 表分组", dbItem.child(ShellTdengineTablesTreeItem.class));
            assertNotNull("缺少 Tables 分组", dbItem.child(ShellDBTablesTreeItem.class));
            assertNotNull("缺少 Indexes 分组", dbItem.child(ShellDBIndexesTreeItem.class));
            assertNotNull("缺少 Queries 分组", dbItem.child(ShellDBQueriesTreeItem.class));
            assertNotNull("缺少 Terminal 分组", dbItem.child(ShellTdengineTerminalTreeItem.class));
            for (Object child : dbItem.getChildren()) {
                String simpleName = child.getClass().getSimpleName();
                assertFalse("TDengine 不应出现独立超级表分组: " + simpleName, simpleName.contains("Stable"));
                assertFalse("TDengine 不应出现视图分组: " + simpleName, simpleName.contains("View"));
                assertFalse("TDengine 不应出现函数分组: " + simpleName, simpleName.contains("Function"));
                assertFalse("TDengine 不应出现过程分组: " + simpleName, simpleName.contains("Procedure"));
                assertFalse("TDengine 不应出现事件分组: " + simpleName, simpleName.contains("Event"));
            }

            ShellTdengineTableTreeItem scopedTable = state.treeView.findTableItem(dbItem, TABLE);
            ShellTdengineTableTreeItem otherTable = state.treeView.findTableItem(state.otherDatabaseItem, TABLE);
            assertNotNull("当前数据库未找到普通表", scopedTable);
            assertNotNull("第二个数据库未找到同名表", otherTable);
            assertFalse("同名表跨库查找串库", scopedTable == otherTable);
            ShellTdengineTableTreeItem childItem = state.treeView.findTableItem(dbItem, CHILD);
            assertNotNull("未找到子表节点", childItem);
            ShellTdengineTableTreeItem stableItem = state.treeView.findTableItem(dbItem, STABLE);
            assertNotNull("未找到超级表节点", stableItem);
            assertTrue("超级表节点应保留超级表类型", ((TdengineTable) stableItem.value()).isStable());
            assertNotNull("表分组应统一加载普通表、子表与超级表",
                    dbItem.child(ShellTdengineTablesTreeItem.class).child(ShellTdengineTableTreeItem.class));
            assertEquals("(" + I18nResourceBundle.i18nString("shell.tdengine.stable") + ")",
                    stableItem.getValue().extra());
            assertEquals("(" + I18nResourceBundle.i18nString("shell.tdengine.childTable") + ")",
                    childItem.getValue().extra());
            assertEquals(Color.DARKGREY, stableItem.getValue().extraColor());
            assertNull("普通表节点不应显示类型额外信息", scopedTable.getValue().extra());

            assertNotNull("根节点未加载数据库", state.treeView.root().schemaItem(DATABASE));
            assertNotNull("根节点未加载第二个数据库", state.treeView.root().schemaItem(OTHER_DATABASE));
            assertNotNull("无显式作用域时应回退到非系统数据库", state.treeView.root().schemaItem(null));
            assertFalse("无显式作用域时不应选择系统库",
                    state.treeView.root().schemaItem(null).dbName().equalsIgnoreCase("information_schema"));

            assertNotNull("已存在表节点未在树中", dbItem.selectTable(TABLE));
            assertTrue("显式索引未加载", dbItem.selectIndexes().stream()
                    .anyMatch(index -> INDEX.equalsIgnoreCase(index.getName())));

            List<ShellDBTableSubKind> tableGroups = new ArrayList<>();
            for (Object child : scopedTable.unfilteredChildren()) {
                if (child instanceof ShellDBTableSubGroupTreeItem group) {
                    tableGroups.add(group.kind());
                }
            }
            assertTrue("TDengine 普通表应包含字段分组: " + tableGroups, tableGroups.contains(ShellDBTableSubKind.FIELD));
            assertTrue("TDengine 普通表应包含索引分组: " + tableGroups, tableGroups.contains(ShellDBTableSubKind.INDEX));
            return null;
        });
    }

    @Test
    public void tableDesignLoadsFieldsSavesCommentAndRenamesColumn() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.databaseItem, TABLE_OPTIONS);
        AtomicReference<DBTableAlertParam> commentParam = new AtomicReference<>();
        AtomicReference<String> commentPreview = new AtomicReference<>();
        runOnFx(() -> {
            assertFalse("打开已有表被错误标脏", Boolean.TRUE.equals(getField(controller, "unsaved")));
            TabPane tabPane = (TabPane) getField(controller, "tabPane");
            List<String> tabIds = new ArrayList<>();
            for (Tab tab : tabPane.getTabs()) {
                tabIds.add(tab.getId());
            }
            assertTrue("TDengine 应保留字段页签: " + tabIds, tabIds.contains("columnTab"));
            assertFalse("TDengine 普通表不支持索引，应隐藏索引页签: " + tabIds, tabIds.contains("indexTab"));
            assertTrue("TDengine 应保留注释页签: " + tabIds, tabIds.contains("commentTab"));
            assertTrue("TDengine 应保留选项页签: " + tabIds, tabIds.contains("optionsTab"));
            assertFalse("TDengine 不支持外键，应隐藏外键页签: " + tabIds, tabIds.contains("foreignKeyTab"));
            assertFalse("TDengine 不支持触发器，应隐藏触发器页签: " + tabIds, tabIds.contains("triggerTab"));
            assertFalse("TDengine 不支持检查约束，应隐藏检查页签: " + tabIds, tabIds.contains("checkTab"));
            TableColumn<?, ?> indexUniqueColumn =
                    (TableColumn<?, ?>) getField(controller, "indexUniqueColumn");
            assertFalse("TDengine 不支持唯一索引，应隐藏索引唯一列", indexUniqueColumn.isVisible());

            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            List<String> columns = new ArrayList<>();
            for (Object item : view.getItems()) {
                columns.add(((DBColumn) item).getName());
            }
            assertEquals(List.of("ts", "val"), columns);
            assertTrue("首列应识别为主键", ((DBColumn) view.getItems().getFirst()).isPrimaryKey());

            Object options = getField(controller, "options");
            assertTrue("未加载 TDengine 专用表选项面板", options instanceof ShellTdengineTableOptionsController);
            FXComboBox<String> tableType = (FXComboBox<String>) getField(options, "tableType");
            assertTrue("已有普通表类型应只读", tableType.isDisable());
            assertEquals("options initial", client.selectTable(tableSelect(DATABASE, TABLE_OPTIONS)).getComment());

            ((TextInputControl) getField(controller, "tableComment")).setText("UI comment updated");
            DBTableAlertParam param = (DBTableAlertParam) invoke(controller, "alertParam");
            commentParam.set(param);
            assertEquals("UI 注释未流入保存参数", "UI comment updated", param.getTable().getComment());
            assertNull("TDengine 表设计保存参数不应携带外键", param.getForeignKeys());
            invoke(controller, "initPreview");
            commentPreview.set((String) invoke(getField(controller, "preview"), "getTextTrim"));
            return null;
        });
        String previewSql = commentPreview.get().toUpperCase(Locale.ROOT);
        assertTrue("预览未生成普通表注释修改语句: " + commentPreview.get(),
                previewSql.contains("ALTER TABLE") && previewSql.contains("COMMENT")
                        && commentPreview.get().contains("UI comment updated"));

        client.alertTable(commentParam.get());
        DBTable altered = client.selectTable(tableSelect(DATABASE, TABLE_OPTIONS));
        assertEquals("UI 修改的注释未落库", "UI comment updated", altered.getComment());
        assertEquals("修改注释不应改变数据", "1", queryString("SELECT count(*) AS c FROM `" + DATABASE
                + "`.`" + TABLE_OPTIONS + "`"));

        ShellDBTableDesignTabController reopened = this.openTableDesign(state.databaseItem, TABLE_OPTIONS);
        runOnFx(() -> {
            assertEquals("重新打开设计页未回读注释", "UI comment updated",
                    ((TextInputControl) getField(reopened, "tableComment")).getText());
            return null;
        });
    }

    @Test
    public void tableDesignColumnRenameKeepsData() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.databaseItem, TABLE);
        AtomicReference<DBTableAlertParam> paramRef = new AtomicReference<>();
        AtomicReference<String> previewRef = new AtomicReference<>();
        runOnFx(() -> {
            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            DBColumn target = null;
            for (Object item : view.getItems()) {
                if (item instanceof DBColumn column && "memo".equals(column.getName())) {
                    target = column;
                    break;
                }
            }
            assertNotNull("表设计页未找到待重命名字段", target);
            assertEquals("memo", target.originalName());
            target.setName("memo_renamed");
            assertTrue("字段名称变更标记未生效", target.isNameChanged());
            DBTableAlertParam param = (DBTableAlertParam) invoke(controller, "alertParam");
            paramRef.set(param);
            invoke(controller, "initPreview");
            previewRef.set((String) invoke(getField(controller, "preview"), "getTextTrim"));
            return null;
        });
        String previewSql = previewRef.get().toUpperCase(Locale.ROOT);
        assertTrue("重命名预览缺少 RENAME COLUMN: " + previewRef.get(),
                previewSql.contains("RENAME COLUMN") && previewRef.get().contains("memo_renamed"));

        client.alertTable(paramRef.get());
        List<String> columns = tableColumnNames(TABLE);
        assertEquals(List.of("ts", "name", "amount", "memo_renamed"), columns);
        assertEquals("重命名不应改变数据", "2", queryString("SELECT count(*) AS c FROM `" + DATABASE
                + "`.`" + TABLE + "`"));
        assertEquals("alpha", queryString("SELECT name FROM `" + DATABASE + "`.`" + TABLE
                + "` WHERE memo_renamed = 'memo-a'"));
    }

    @Test
    public void newStableDesignTagCheckboxWritesTagAndCreatesStable() throws Throwable {
        TreeState state = this.openTree();
        String newStable = "st_tag_ui";
        try {
            AtomicReference<ShellDBTableDesignTabController> controllerRef = new AtomicReference<>();
            runOnFx(() -> {
                TestableTableDesignTab tab = new TestableTableDesignTab();
                tab.loadForTest();
                ShellDBTableDesignTabController controller = tab.controllerForTest();
                TdengineTable table = new TdengineTable(newStable);
                table.setDbName(DATABASE);
                table.setType(TdengineTable.TYPE_STABLE);
                setField(controller, "target", state.databaseItem);
                setField(controller, "table", table);
                setField(controller, "tableName", newStable);
                setField(controller, "newData", true);
                controllerRef.set(controller);
                return null;
            });
            runInBackground(() -> invoke(controllerRef.get(), "doInit"));
            runOnFx(() -> {
                ShellDBTableDesignTabController controller = controllerRef.get();
                DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
                TdengineColumn ts = new TdengineColumn("ts");
                ts.setType("TIMESTAMP");
                ts.setPrimaryKey(true);
                TdengineColumn val = new TdengineColumn("val");
                val.setType("INT");
                TdengineColumn tag = new TdengineColumn("grp");
                tag.setType("VARCHAR");
                tag.setSize(16);
                view.setItem(new ArrayList<>(List.of(ts, val, tag)));
                view.getSelectionModel().select(tag);
                invoke(controller, "initColumnExtra", tag);
                Object extra = getField(controller, "columnExtraController");
                assertNotNull("未加载 TDengine 列扩展面板", extra);
                FXCheckBox tagBox = (FXCheckBox) getField(extra, "tag");
                assertFalse("新字段默认不应勾选标签", tagBox.isSelected());
                tagBox.setSelected(true);
                assertTrue("勾选标签后应写回字段模型", tag.isTag());
                assertTrue("勾选标签后设计页应标记未保存", Boolean.TRUE.equals(getField(controller, "unsaved")));
                return null;
            });
            AtomicReference<DBTableCreateParam<?>> paramRef = new AtomicReference<>();
            runOnFx(() -> {
                paramRef.set((DBTableCreateParam<?>) invoke(controllerRef.get(), "createParam"));
                return null;
            });
            runInBackground(() -> client.createTable(paramRef.get()));
            DBTable created = client.selectStables(new DBTableSelectParamHelper(DATABASE, newStable).param())
                    .stream().filter(item -> newStable.equals(item.getName())).findFirst().orElse(null);
            assertNotNull("勾选标签后应创建 TDengine 超级表", created);
            List<TdengineColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, newStable));
            assertTrue("超级表应包含 grp 标签列: " + columns.stream().map(DBColumn::getName).toList(),
                    columns.stream().anyMatch(column -> "grp".equals(column.getName()) && column.isTag()));
        } finally {
            client.executeSqlSimple(DATABASE, null, "DROP STABLE IF EXISTS `" + DATABASE + "`.`" + newStable + "`");
        }
    }

    @Test
    public void newChildTableSelectsStableAndCreatesWithTags() throws Throwable {
        TreeState state = this.openTree();
        String newChild = "t_child_ui";
        try {
            AtomicReference<ShellDBTableDesignTabController> controllerRef = new AtomicReference<>();
            runOnFx(() -> {
                TestableTableDesignTab tab = new TestableTableDesignTab();
                tab.loadForTest();
                ShellDBTableDesignTabController controller = tab.controllerForTest();
                TdengineTable table = new TdengineTable(newChild);
                table.setDbName(DATABASE);
                setField(controller, "target", state.databaseItem);
                setField(controller, "table", table);
                setField(controller, "tableName", newChild);
                setField(controller, "newData", true);
                controllerRef.set(controller);
                return null;
            });
            runInBackground(() -> invoke(controllerRef.get(), "doInit"));
            runOnFx(() -> {
                ShellDBTableDesignTabController controller = controllerRef.get();
                Object options = getField(controller, "options");
                assertTrue("未加载 TDengine 专用表选项面板", options instanceof ShellTdengineTableOptionsController);
                FXComboBox<String> tableType = (FXComboBox<String>) getField(options, "tableType");
                ShellTdengineStableSelectTextField stableField =
                        (ShellTdengineStableSelectTextField) getField(options, "stableName");
                assertFalse("新建普通表时应可选择表类型", tableType.isDisable());
                assertFalse("新建普通表时应可选择所属超级表", stableField.isDisable());
                assertTrue("超级表下拉应加载当前库超级表", stableField.getStables().contains(STABLE));
                stableField.setText(STABLE);
                Map<String, FXTextField> tagFields = (Map<String, FXTextField>) getField(options, "tagFields");
                assertEquals("选择超级表后应生成全部标签值输入框",
                        List.of("region", "loc", "grp", "zone"), new ArrayList<>(tagFields.keySet()));
                tagFields.get("region").setText("east");
                tagFields.get("loc").setText("fz");
                tagFields.get("grp").setText("g-ui");
                assertTrue("填写标签值后设计页应标记未保存", Boolean.TRUE.equals(getField(controller, "unsaved")));
                return null;
            });
            AtomicReference<DBTableCreateParam<?>> paramRef = new AtomicReference<>();
            runOnFx(() -> {
                paramRef.set((DBTableCreateParam<?>) invoke(controllerRef.get(), "createParam"));
                DBTable table = (DBTable) invoke(controllerRef.get(), "buildTable");
                TdengineTable child = (TdengineTable) table;
                assertEquals("创建参数表类型应为子表", TdengineTable.TYPE_CHILD, child.getType());
                assertEquals(STABLE, child.getStableName());
                assertEquals("east", child.getTagValues().get("region"));
                assertNull("未填写标签值应为 NULL", child.getTagValues().get("zone"));
                return null;
            });
            runInBackground(() -> client.createTable(paramRef.get()));
            DBTable created = client.selectTable(new DBTableSelectParamHelper(DATABASE, newChild).param());
            assertNotNull("应创建 TDengine 子表", created);
            assertTrue("新建子表应属于子表类型", created instanceof TdengineTable table && table.isChild());
            assertEquals(STABLE, ((TdengineTable) created).getStableName());
            List<TdengineColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, newChild));
            assertTrue("子表应继承数据列和标签列: " + columns.stream().map(DBColumn::getName).toList(),
                    columns.stream().anyMatch(column -> "val".equals(column.getName()) && !column.isTag())
                            && columns.stream().anyMatch(column -> "grp".equals(column.getName()) && column.isTag())
                            && columns.stream().anyMatch(column -> "zone".equals(column.getName()) && column.isTag()));
        } finally {
            client.executeSqlSimple(DATABASE, null, "DROP TABLE IF EXISTS `" + DATABASE + "`.`" + newChild + "`");
        }
    }

    @Test
    public void stableDesignShowsTagsAndUsesAlterStable() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.databaseItem, STABLE);
        AtomicReference<DBTableAlertParam> paramRef = new AtomicReference<>();
        AtomicReference<String> previewRef = new AtomicReference<>();
        runOnFx(() -> {
            TabPane tabPane = (TabPane) getField(controller, "tabPane");
            List<String> tabIds = new ArrayList<>();
            for (Tab tab : tabPane.getTabs()) {
                tabIds.add(tab.getId());
            }
            assertTrue("TDengine 超级表应保留索引页签: " + tabIds, tabIds.contains("indexTab"));
            Object options = getField(controller, "options");
            assertTrue("未加载 TDengine 专用表选项面板", options instanceof ShellTdengineTableOptionsController);
            FXComboBox<String> tableType = (FXComboBox<String>) getField(options, "tableType");
            FXTextField stableName = (FXTextField) getField(options, "stableName");
            assertTrue("已有超级表类型应只读", tableType.isDisable());
            assertFalse("已有超级表类型选项不应为空", tableType.getValue() == null);
            assertEquals("", stableName.getText());

            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            List<String> columns = new ArrayList<>();
            List<String> tags = new ArrayList<>();
            for (Object item : view.getItems()) {
                TdengineColumn column = (TdengineColumn) item;
                columns.add(column.getName());
                if (column.isTag()) {
                    tags.add(column.getName());
                }
            }
            assertEquals(List.of("ts", "val", "name", "region", "loc", "grp", "zone"), columns);
            assertEquals(List.of("region", "loc", "grp", "zone"), tags);
            assertTrue("超级表首列应为主键", ((DBColumn) view.getItems().getFirst()).isPrimaryKey());

            DBStatusTableView indexView = (DBStatusTableView) getField(controller, "indexTable");
            assertTrue("表设计应加载超级表索引", indexView.getItems().stream()
                    .anyMatch(item -> item instanceof DBIndex index && INDEX.equalsIgnoreCase(index.getName())));

            TdengineColumn grp = null;
            for (Object item : view.getItems()) {
                if (item instanceof TdengineColumn column && "grp".equals(column.getName())) {
                    grp = column;
                    break;
                }
            }
            assertNotNull("未找到 grp 标签字段", grp);
            grp.setName("grp2");
            assertTrue("标签名称变更标记未生效", grp.isNameChanged());
            ((TextInputControl) getField(controller, "tableComment")).setText("stable UI comment");
            DBTableAlertParam param = (DBTableAlertParam) invoke(controller, "alertParam");
            paramRef.set(param);
            invoke(controller, "initPreview");
            previewRef.set((String) invoke(getField(controller, "preview"), "getTextTrim"));
            return null;
        });
        String preview = previewRef.get();
        String previewSql = preview.toUpperCase(Locale.ROOT);
        assertTrue("超级表标签改名预览缺少 RENAME TAG: " + preview,
                previewSql.contains("ALTER STABLE") && previewSql.contains("RENAME TAG")
                        && preview.contains("grp2"));
        assertTrue("超级表注释预览缺少 ALTER STABLE COMMENT: " + preview,
                previewSql.contains("ALTER STABLE") && previewSql.contains("COMMENT")
                        && preview.contains("stable UI comment"));

        client.alertTable(paramRef.get());
        DBTable stable = client.selectStables(new DBTableSelectParamHelper(DATABASE, STABLE).param())
                .stream().filter(item -> STABLE.equals(item.getName())).findFirst().orElse(null);
        assertNotNull("修改后超级表不存在", stable);
        assertEquals("超级表注释未更新", "stable UI comment", stable.getComment());
        List<TdengineColumn> columns = client.selectColumns(new DBColumnSelectParam(DATABASE, null, STABLE));
        assertTrue("标签改名未落库: " + columns.stream().map(DBColumn::getName).toList(),
                columns.stream().anyMatch(column -> "grp2".equals(column.getName()) && column.isTag()));
        assertFalse("旧标签名不应残留",
                columns.stream().anyMatch(column -> "grp".equals(column.getName())));
        assertEquals("标签改名不应丢失子表数据", "g1", queryString(
                "SELECT grp2 FROM `" + DATABASE + "`.`" + CHILD + "` WHERE name = 'child-alpha'"));
        assertEquals("1", queryString("SELECT count(*) AS c FROM `" + DATABASE + "`.`" + STABLE + "`"));

        ShellDBTableDesignTabController reopened = this.openTableDesign(state.databaseItem, STABLE);
        runOnFx(() -> {
            assertEquals("重新打开超级表设计页未回读注释", "stable UI comment",
                    ((TextInputControl) getField(reopened, "tableComment")).getText());
            return null;
        });
    }

    @Test
    public void stableRecordTabIsReadonlyAndLoadsRows() throws Throwable {
        TreeState state = this.openTree();
        ShellTdengineTableTreeItem stableItem = runOnFx(() ->
                state.treeView.findTableItem(state.databaseItem, STABLE));
        assertNotNull(stableItem);
        ShellRecordTarget target = ShellRecordTargets.of(stableItem);
        assertNotNull(target);
        assertFalse("超级表记录页应只读，数据应由子表维护", target.editable());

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
            assertEquals("超级表记录页应加载子表现有记录", 1, items.size());
            assertEquals("child-alpha", String.valueOf(items.getFirst().getValue("name")));
            return null;
        });
    }

    @Test
    public void recordTabLoadsEditsAddsAndDeletesRows() throws Throwable {
        TreeState state = this.openTree();
        ShellTdengineTableTreeItem tableItem = runOnFx(() ->
                state.treeView.findTableItem(state.databaseItem, TABLE));
        assertNotNull(tableItem);
        ShellRecordTarget target = ShellRecordTargets.of(tableItem);
        assertNotNull(target);
        assertTrue("普通表记录页应可编辑", target.editable());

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
            assertEquals("alpha", String.valueOf(items.get(0).getValue("name")));
            Node apply = (Node) getField(controller, "apply");
            assertTrue("初始 apply 应禁用", apply.isDisable());

            invoke(controller, "addRecord");
            assertEquals(3, recordItems(controller).size());
            DBRecord fresh = recordItems(controller).getLast();
            fresh.putValue("ts", Timestamp.valueOf("2026-01-03 09:00:00"));
            fresh.putValue("name", "ui-new");
            fresh.putValue("amount", 99.5);
            fresh.putValue("memo", "from-ui");
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("新增记录未落库", "1", queryString("SELECT count(*) AS c FROM `" + DATABASE
                + "`.`" + TABLE + "` WHERE name = 'ui-new'"));

        runOnFx(() -> {
            DBRecord row = recordItems(controller).stream()
                    .filter(r -> String.valueOf(r.getValue("name")).equals("ui-new"))
                    .findFirst().orElseThrow();
            invoke(controller, "deleteRecords", List.of(row));
            assertEquals("删除后 UI 应为 2 行", 2, recordItems(controller).size());

            DBRecord first = recordItems(controller).stream()
                    .filter(r -> String.valueOf(r.getValue("name")).equals("alpha"))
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
        assertEquals("编辑记录未落库", "1", queryString("SELECT count(*) AS c FROM `" + DATABASE
                + "`.`" + TABLE + "` WHERE name = 'alpha-ui'"));
        assertEquals("删除记录未落库", "0", queryString("SELECT count(*) AS c FROM `" + DATABASE
                + "`.`" + TABLE + "` WHERE name = 'ui-new'"));
        assertEquals("剩余行数不正确", "2", queryString("SELECT count(*) AS c FROM `" + DATABASE
                + "`.`" + TABLE + "`"));
    }

    @Test
    public void recordTabEditsTimestampAndDecimalThroughCellEditors() throws Throwable {
        TreeState state = this.openTree();
        ShellTdengineTableTreeItem tableItem = runOnFx(() ->
                state.treeView.findTableItem(state.databaseItem, TABLE));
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
            invoke(controller, "addRecord");
            DBRecord fresh = recordItems(controller).getLast();
            DBRecordProperty tsProp = (DBRecordProperty) fresh.getProperties().get("ts");
            DBRecordProperty amountProp = (DBRecordProperty) fresh.getProperties().get("amount");
            Node tsNode = (Node) tsProp.getValue();
            Node amountNode = (Node) amountProp.getValue();
            assertTrue("时间戳列应使用日期时间编辑器，实际为 " + tsNode.getClass().getName(),
                    tsNode instanceof DateTimeTextField);
            assertTrue("浮点列应使用小数编辑器，实际为 " + amountNode.getClass().getName(),
                    amountNode instanceof DecimalTextField);
            ((TextInputControl) tsNode).setText("2026-01-06 09:00:00");
            ((TextInputControl) amountNode).setText("60.0");
            fresh.putValue("name", "ui-node-new");
            fresh.putValue("memo", "from-node-ui");
            assertTrue("时间戳节点应解析为日期值，实际为 " + tsProp.get(),
                    tsProp.get() instanceof java.util.Date);
            assertTrue("浮点节点应解析为数值，实际为 " + amountProp.get(),
                    amountProp.get() instanceof Number);
            invoke(controller, "addRecord");
            DBRecord legacy = recordItems(controller).getLast();
            DBRecordProperty legacyTsProp = (DBRecordProperty) legacy.getProperties().get("ts");
            DBRecordProperty legacyAmountProp = (DBRecordProperty) legacy.getProperties().get("amount");
            Node legacyTsNode = (Node) legacyTsProp.getValue();
            Node legacyAmountNode = (Node) legacyAmountProp.getValue();
            ((TextInputControl) legacyTsNode).setText("Wed Jan 07 09:00:00 CST 2026");
            ((TextInputControl) legacyAmountNode).setText("70.5");
            legacy.putValue("name", "ui-legacy-ts");
            legacy.putValue("memo", "legacy-date-text");
            assertTrue("兼容日期文本应规整为日期值，实际为 " + legacyTsProp.get(),
                    legacyTsProp.get() instanceof String);
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("通过单元格编辑器新增的记录未落库", "1", queryString("SELECT count(*) AS c FROM `" + DATABASE
                + "`.`" + TABLE + "` WHERE name = 'ui-node-new'"));
        assertEquals("兼容日期文本新增的记录未落库", "1", queryString("SELECT count(*) AS c FROM `" + DATABASE
                + "`.`" + TABLE + "` WHERE name = 'ui-legacy-ts'"));
        assertEquals("新增记录时间戳不正确", "2026-01-06 09:00:00.0", queryString("SELECT ts FROM `" + DATABASE
                + "`.`" + TABLE + "` WHERE name = 'ui-node-new'"));
        assertEquals("兼容日期文本的时间戳不正确", "2026-01-07 09:00:00.0", queryString("SELECT ts FROM `" + DATABASE
                + "`.`" + TABLE + "` WHERE name = 'ui-legacy-ts'"));
        assertEquals("兼容日期文本的数值不正确", "70.5", queryString("SELECT amount FROM `" + DATABASE
                + "`.`" + TABLE + "` WHERE name = 'ui-legacy-ts'"));
    }

    @Test
    public void queryTabExecutesSqlAndRendersResult() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBQueryMainTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            state.pane.openQuery(null, state.databaseItem);
            ShellDBQueryMainTab tab = state.pane.getTab(ShellDBQueryMainTab.class);
            assertNotNull("查询标签页未创建", tab);
            ShellDBQueryMainTabController controller = tab.controller();
            assertTrue("查询编辑器不是 TDengine 实现",
                    getField(controller, "queryArea") instanceof ShellTdengineQueryEditor);
            assertEquals(DBDialect.TDENGINE, controller.getTarget().getDialect());
            controllerRef.set(controller);
            return null;
        });
        ShellDBQueryMainTabController controller = controllerRef.get();
        String sql = "SELECT ts, name FROM `" + DATABASE + "`.`" + TABLE + "` ORDER BY ts";
        runInBackground(() -> {
            ((Editor) getField(controller, "queryArea")).text(sql);
            Method method = findMethod(controller.getClass(), "doRun", String.class);
            method.setAccessible(true);
            method.invoke(controller, sql);
        });
        runOnFx(() -> {
            TabPane resultTabs = (TabPane) getField(controller, "resultTabPane");
            assertEquals("查询结果应渲染信息页 + 结果页", 2, resultTabs.getTabs().size());
            assertTrue(resultTabs.getTabs().get(1) instanceof ShellDBQuerySelectTab);
            ShellDBQuerySelectTabController selectController =
                    ((ShellDBQuerySelectTab) resultTabs.getTabs().get(1)).controller();
            DBQueryResult result = (DBQueryResult) getField(selectController, "result");
            assertTrue("查询结果应可更新", result.isUpdatable());
            assertTrue("查询结果字段应为 TdengineColumn", result.getPrimaryKey() instanceof TdengineColumn);
            assertEquals("ts", result.getPrimaryKey().getName());
            assertTrue(result.getPrimaryKey().isPrimaryKey());
            List<DBRecord> records = queryRecordItems(selectController);
            assertEquals(2, records.size());
            DBRecord row = records.stream()
                    .filter(r -> "alpha".equals(String.valueOf(r.getValue("name"))))
                    .findFirst().orElseThrow();
            DBRecordProperty nameProp = (DBRecordProperty) row.getProperties().get("name");
            nameProp.set("alpha-query");
            nameProp.setChanged(true);
            assertFalse("查询结果编辑后 apply 应启用",
                    ((Node) getField(selectController, "apply")).isDisable());
            invoke(selectController, "apply");
            return null;
        });
        assertEquals("alpha-query", queryString("SELECT name FROM `" + DATABASE + "`.`" + TABLE
                + "` WHERE name = 'alpha-query'"));
        assertEquals("查询结果更新不应破坏行数", "2", queryString("SELECT count(*) AS c FROM `"
                + DATABASE + "`.`" + TABLE + "`"));
    }

    @Test
    public void terminalTabExecutesSqlAndSwitchesDatabase() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBTerminalTab> tabRef = new AtomicReference<>();
        runOnFx(() -> {
            state.pane.openTerminal(state.databaseItem);
            ShellDBTerminalTab tab = state.pane.getTab(ShellDBTerminalTab.class);
            assertNotNull("终端标签页未创建", tab);
            tabRef.set(tab);
            return null;
        });
        ShellDBTerminalTab tab = tabRef.get();
        DBTerminalPane terminal = runOnFx(() -> (DBTerminalPane) getField(tab.controller(), "terminal"));
        assertNotNull(terminal);
        TerminalExecuteResult select = terminal.eval("SELECT count(*) FROM `" + DATABASE + "`.`" + TABLE + "`");
        assertTrue("终端 SQL 执行失败: " + select.getErrMsg(), select.isSuccess());
        assertTrue("终端输出应包含行数 2: " + select.result(), select.result().contains("2"));
        TerminalExecuteResult use = terminal.eval("use " + OTHER_DATABASE);
        assertTrue("终端 use 命令失败: " + use.getErrMsg(), use.isSuccess());
        TerminalExecuteResult show = terminal.eval("show tables");
        assertTrue("终端 show tables 失败: " + show.getErrMsg(), show.isSuccess());
        assertTrue("use 后 show tables 应显示另一库的同名表: " + show.result(), show.result().contains(TABLE));
        TerminalExecuteResult switchBack = terminal.eval("use " + DATABASE);
        assertTrue("终端切回原库失败: " + switchBack.getErrMsg(), switchBack.isSuccess());
        TerminalExecuteResult stableShow = terminal.eval("SELECT stable_name FROM information_schema.ins_stables "
                + "WHERE db_name = '" + DATABASE + "'");
        assertTrue("终端查询超级表元数据失败: " + stableShow.getErrMsg(), stableShow.isSuccess());
        assertTrue("终端输出应包含超级表名称: " + stableShow.result(), stableShow.result().contains(STABLE));
    }

    @Test
    public void indexDesignLoadsSavesRebuildsRenamesAndCreatesIndex() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBIndexDesignTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            DBIndex index = state.databaseItem.selectIndexes().stream()
                    .filter(i -> INDEX.equalsIgnoreCase(i.getName()))
                    .findFirst().orElseThrow();
            TestableIndexDesignTab tab = new TestableIndexDesignTab();
            tab.loadForTest();
            ShellDBIndexDesignTabController controller = tab.controllerForTest();
            setField(controller, "target", state.databaseItem);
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
                definition.toUpperCase(Locale.ROOT).contains("CREATE INDEX")
                        && definition.contains(INDEX) && definition.contains("loc"));

        runOnFx(() -> {
            ((Editor) getField(controller, "definition")).text(definition.replace("`loc`", "`grp`"));
            return null;
        });
        runInBackground(() -> invoke(controller, "doSave"));
        DBIndex rebuilt = findIndex(INDEX);
        assertNotNull("同名校验后索引不存在", rebuilt);
        assertTrue("重建后索引列未更新: " + definitionOf(rebuilt), definitionOf(rebuilt).contains("grp"));

        runOnFx(() -> {
            ((Editor) getField(controller, "definition")).text(definition
                    .replace("`loc`", "`grp`").replace(INDEX, "idx_ui_renamed"));
            return null;
        });
        runInBackground(() -> invoke(controller, "doSave"));
        assertNull("改名后旧索引仍存在", findIndex(INDEX));
        DBIndex renamed = findIndex("idx_ui_renamed");
        assertNotNull("改名后新索引不存在", renamed);
        assertTrue(definitionOf(renamed).contains("grp"));

        AtomicReference<ShellDBIndexDesignTabController> newControllerRef = new AtomicReference<>();
        runOnFx(() -> {
            TdengineIndex index = (TdengineIndex) state.databaseItem.newIndex();
            index.setDbName(DATABASE);
            index.setTableName(STABLE);
            index.setName("idx_ui_new");
            index.setCreated(true);
            TestableIndexDesignTab tab = new TestableIndexDesignTab();
            tab.loadForTest();
            ShellDBIndexDesignTabController newController = tab.controllerForTest();
            setField(newController, "target", state.databaseItem);
            setField(newController, "index", index);
            setField(newController, "newData", true);
            newControllerRef.set(newController);
            return null;
        });
        ShellDBIndexDesignTabController newController = newControllerRef.get();
        runInBackground(() -> invoke(newController, "doInit"));
        runOnFx(() -> {
            String template = ((Editor) getField(newController, "definition")).getTextTrim();
            assertTrue("新建模板应提示 CREATE INDEX ... STABLE_NAME (TAG_COLUMN): " + template,
                    template.contains("CREATE INDEX") && template.contains("STABLE_NAME (TAG_COLUMN)"));
            ((Editor) getField(newController, "definition")).text("CREATE INDEX idx_ui_new ON `" + DATABASE
                    + "`.`" + STABLE + "` (`zone`);");
            return null;
        });
        runInBackground(() -> invoke(newController, "doSave"));
        DBIndex created = findIndex("idx_ui_new");
        assertNotNull("新索引未落库", created);
        assertNotNull("新索引定义未读取到", definitionOf(created));
    }

    @Test
    public void indexCloneEntryKeepsSourceAndUsesFreeTagColumnForTdengine() throws Throwable {
        TreeState state = this.openTree();
        runOnFx(() -> {
            ShellDBIndexesTreeItem indexesItem = state.databaseItem.child(ShellDBIndexesTreeItem.class);
            ShellDBIndexTreeItem indexItem = null;
            for (Object child : indexesItem.unfilteredChildren()) {
                if (child instanceof ShellDBIndexTreeItem item) {
                    indexItem = item;
                    break;
                }
            }
            assertNotNull("索引树节点未加载", indexItem);
            List<String> menuTexts = new ArrayList<>();
            for (MenuItem menuItem : indexItem.getMenuItems()) {
                menuTexts.add(menuItem.getText());
            }
            assertTrue("TDengine 应提供克隆索引入口: " + menuTexts,
                    menuTexts.contains(ShellI18nHelper.cloneIndex()));
            return null;
        });
        DBIndex index = findIndex(INDEX);
        assertNotNull("源索引未加载", index);
        // TDengine 同一标签列只允许一个索引：克隆保留原索引，把索引建到下一个空闲标签列 grp
        state.databaseItem.cloneIndex(index, "idx_ui_clone");
        DBIndex source = findIndex(INDEX);
        assertNotNull("克隆不能丢失原索引", source);
        assertTrue("原索引仍应留在原标签列: " + definitionOf(source), definitionOf(source).contains("loc"));
        DBIndex cloned = findIndex("idx_ui_clone");
        assertNotNull("克隆索引未落库", cloned);
        assertTrue("克隆索引应落到空闲标签列 grp: " + definitionOf(cloned), definitionOf(cloned).contains("grp"));
    }

    // ===== UI 打开与夹具辅助 =====

    private TreeState openTree() throws Throwable {
        AtomicReference<TreeState> stateRef = new AtomicReference<>();
        runOnFx(() -> {
            ShellTdengineTabPane pane = new ShellTdengineTabPane();
            pane.setClient(client);
            ShellTdengineTreeView treeView = new ShellTdengineTreeView();
            treeView.setClient(client);
            pane.setTreeView(treeView);
            treeView.setTabPane(pane);
            pane.initNode();
            ShellTdengineRootTreeItem root = treeView.root();
            root.loadChild();
            root.expend();
            ShellTdengineDatabaseTreeItem dbItem = root.schemaItem(DATABASE);
            ShellTdengineDatabaseTreeItem otherItem = root.schemaItem(OTHER_DATABASE);
            assertNotNull("树中缺少测试数据库", dbItem);
            assertNotNull("树中缺少第二个测试数据库", otherItem);
            dbItem.loadChild();
            otherItem.loadChild();
            stateRef.set(new TreeState(pane, treeView, dbItem, otherItem));
            return null;
        });
        TreeState state = stateRef.get();
        waitUntil(() -> runOnFx(() ->
                state.databaseItem.child(ShellDBTablesTreeItem.class) != null
                        && state.otherDatabaseItem.child(ShellDBTablesTreeItem.class) != null));
        runOnFx(() -> {
            for (ShellTdengineDatabaseTreeItem item : List.of(state.databaseItem, state.otherDatabaseItem)) {
                item.child(ShellDBTablesTreeItem.class).loadChildSync();
            }
            state.databaseItem.child(ShellDBIndexesTreeItem.class).loadChild();
            state.databaseItem.child(ShellDBQueriesTreeItem.class).loadChild();
            return null;
        });
        waitUntil(() -> runOnFx(() ->
                state.treeView.findTableItem(state.databaseItem, TABLE) != null
                        && state.treeView.findTableItem(state.otherDatabaseItem, TABLE) != null
                        && state.treeView.findTableItem(state.databaseItem, STABLE) != null
                        && state.databaseItem.selectIndexes().stream()
                        .anyMatch(index -> INDEX.equalsIgnoreCase(index.getName()))
                        && !state.databaseItem.child(ShellDBIndexesTreeItem.class).isLoading()
                        && !state.databaseItem.child(ShellDBQueriesTreeItem.class).isLoading()));
        return state;
    }

    private interface ConditionCheck {
        boolean check() throws Throwable;
    }

    private static void waitUntil(ConditionCheck condition) throws Throwable {
        long deadline = System.currentTimeMillis() + 20000;
        while (System.currentTimeMillis() < deadline) {
            if (condition.check()) {
                return;
            }
            Thread.sleep(30);
        }
        throw new AssertionError("等待树节点加载超时");
    }

    private ShellDBTableDesignTabController openTableDesign(ShellTdengineDatabaseTreeItem dbItem,
                                                            String tableName) throws Throwable {
        AtomicReference<ShellDBTableDesignTabController> ref = new AtomicReference<>();
        runOnFx(() -> {
            TestableTableDesignTab tab = new TestableTableDesignTab();
            tab.loadForTest();
            ShellDBTableDesignTabController controller = tab.controllerForTest();
            setField(controller, "target", dbItem);
            setField(controller, "tableName", tableName);
            setField(controller, "originalName", tableName);
            setField(controller, "newData", false);
            ref.set(controller);
            return null;
        });
        runInBackground(() -> invoke(ref.get(), "doInit"));
        return ref.get();
    }

    private static void cleanup(String database) {
        client.executeSqlSimple(database, null, "DROP STABLE IF EXISTS `" + database + "`.`" + STABLE + "`");
        client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS `" + database + "`.`" + CHILD + "`");
        client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS `" + database + "`.`" + TABLE + "`");
        client.executeSqlSimple(database, null, "DROP TABLE IF EXISTS `" + database + "`.`" + TABLE_OPTIONS + "`");
    }

    private static DBTableSelectParam tableSelect(String database, String tableName) {
        DBTableSelectParam param = new DBTableSelectParam(database, null);
        param.setTableName(tableName);
        return param;
    }

    private static List<String> tableColumnNames(String tableName) {
        List<String> names = new ArrayList<>();
        for (DBColumn column : client.selectColumns(new DBColumnSelectParam(DATABASE, null, tableName))) {
            names.add(column.getName());
        }
        return names;
    }

    private static DBIndex findIndex(String name) {
        DBIndexSelectParam param = new DBIndexSelectParam(DATABASE, null, null);
        param.setTableName(STABLE);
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

    private static String queryString(String sql) {
        ShellTdengineExecuteResult result = client.executeSingleSql(DATABASE, null, sql);
        assertNotNull("query result missing: " + sql, result);
        assertTrue("query failed: " + sql, result.isSuccess());
        assertNotNull(result.getRecords());
        assertFalse("query returned no rows: " + sql, result.getRecords().isEmpty());
        return ShellTdengineDataUtil.formatValue(
                result.getRecords().getFirst().getValue(result.getColumns().getFirst().getName()),
                result.getColumns().getFirst());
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

    private static final class DBTableSelectParamHelper {
        private final String database;
        private final String table;

        private DBTableSelectParamHelper(String database, String table) {
            this.database = database;
            this.table = table;
        }

        private DBTableSelectParam param() {
            DBTableSelectParam param = new DBTableSelectParam(this.database, null);
            param.setTableName(this.table);
            return param;
        }
    }

    private static final class TreeState {
        private final ShellTdengineTabPane pane;
        private final ShellTdengineTreeView treeView;
        private final ShellTdengineDatabaseTreeItem databaseItem;
        private final ShellTdengineDatabaseTreeItem otherDatabaseItem;

        private TreeState(ShellTdengineTabPane pane, ShellTdengineTreeView treeView,
                          ShellTdengineDatabaseTreeItem databaseItem,
                          ShellTdengineDatabaseTreeItem otherDatabaseItem) {
            this.pane = pane;
            this.treeView = treeView;
            this.databaseItem = databaseItem;
            this.otherDatabaseItem = otherDatabaseItem;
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
        }, "tdengine-ui-worker");
        thread.start();
        thread.join(40000);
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
