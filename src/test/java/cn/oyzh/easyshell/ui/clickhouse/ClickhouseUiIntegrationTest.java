package cn.oyzh.easyshell.ui.clickhouse;

import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseIndex;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseRecord;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseView;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.clickhouse.ShellClickhouseQueryEditor;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.tabs.clickhouse.ShellClickhouseTabPane;
import cn.oyzh.easyshell.tabs.clickhouse.home.ShellClickhouseHomeTab;
import cn.oyzh.easyshell.tabs.clickhouse.table.ShellClickhouseTableOptionsController;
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
import cn.oyzh.easyshell.trees.clickhouse.ShellClickhouseTreeView;
import cn.oyzh.easyshell.trees.clickhouse.database.ShellClickhouseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.clickhouse.root.ShellClickhouseRootTreeItem;
import cn.oyzh.easyshell.trees.clickhouse.table.ShellClickhouseTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubKind;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBIndexSelectParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Tab;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextInputControl;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.math.BigDecimal;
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
 * ClickHouse 真实 JavaFX 界面集成测试。
 * <p>
 * 连接 Docker 中的真实 ClickHouse，使用真实树节点、设计页、记录页、查询页与终端，
 * 覆盖 FXML 绑定、GUI 保存链路与数据库回读。
 *
 * @author oyzh
 * @since 2026-12-28
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ClickhouseUiIntegrationTest {

    private static final QaDefaults.Endpoint ENDPOINT = QaDefaults.endpoint("CLICKHOUSE");
    private static final String HOST = ENDPOINT.host();
    private static final int PORT = ENDPOINT.port();
    private static final String USER = ENDPOINT.user();
    private static final String PASSWORD = ENDPOINT.password();
    private static final String DATABASE = "easyshell_clickhouse_ui_it";
    private static final String OTHER_DATABASE = "easyshell_clickhouse_ui_it_other";
    private static final String TABLE = "t_order";
    private static final String VIEW = "v_order";
    private static final String OPTIONS_TABLE = "t_options";
    private static final String COMPLEX_TABLE = "t_complex";
    private static final String INDEX = "idx_ui_name";

    private static ShellClickhouseClient client;

    @BeforeClass
    public static void startJavaFxAndClient() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();

        ShellConnect connect = new ShellConnect();
        connect.setName("clickhouse-ui-it");
        connect.setType(ShellPrototype.CLICKHOUSE);
        connect.setOsType(ShellPrototype.CLICKHOUSE);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        client = new ShellClickhouseClient(connect);
        client.start(10000);
    }

    @AfterClass
    public static void stopClient() {
        if (client != null) {
            try {
                client.dropDatabase(DATABASE);
                client.dropDatabase(OTHER_DATABASE);
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    @Before
    public void resetFixture() {
        client.dropDatabase(DATABASE);
        client.dropDatabase(OTHER_DATABASE);
        client.executeSqlSimple("default", null, "CREATE DATABASE `" + DATABASE + "`");
        client.executeSqlSimple("default", null, "CREATE DATABASE `" + OTHER_DATABASE + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + TABLE + "` ("
                + "`id` UInt64, `name` String, `amount` Decimal(18,4), `memo` Nullable(String), `flag` Bool, "
                + "INDEX `" + INDEX + "` `name` TYPE bloom_filter(0.01) GRANULARITY 4"
                + ") ENGINE = MergeTree ORDER BY id SETTINGS index_granularity = 8192, merge_with_ttl_timeout = 1800 "
                + "COMMENT 'UI order table'");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + TABLE + "` VALUES "
                + "(1, 'alpha', 12.3400, 'memo-a', true), (2, 'beta', 56.7800, NULL, false)");
        client.executeSqlSimple(DATABASE, null, "CREATE VIEW `" + VIEW + "` AS "
                + "SELECT id, name, amount FROM `" + TABLE + "`");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + OPTIONS_TABLE + "` ("
                + "`id` UInt64, `created` DateTime) ENGINE = MergeTree ORDER BY id "
                + "TTL created + INTERVAL 365 DAY SETTINGS index_granularity = 8192, merge_with_ttl_timeout = 3600 COMMENT 'UI options table'");
        client.executeSqlSimple(DATABASE, null, "CREATE TABLE `" + COMPLEX_TABLE + "` ("
                + "`id` UInt64, `tags` Array(String), `nums` Array(Int32), `nested` Array(Array(Int32)), "
                + "`attrs` Map(String, Int32), `pair` Tuple(Int32, String)) ENGINE = MergeTree ORDER BY id");
        client.executeSqlSimple(DATABASE, null, "INSERT INTO `" + COMPLEX_TABLE + "` VALUES "
                + "(1, ['a', 'b'], [1, 2, 3], [[1, 2], [3]], map('k', 7), (1, 'x'))");
        client.executeSqlSimple(OTHER_DATABASE, null,
                "CREATE TABLE `" + TABLE + "` (`id` UInt64) ENGINE = MergeTree ORDER BY id");
    }

    @Test
    public void homeTabAndScopedTreeLoadRealObjects() throws Throwable {
        TreeState state = this.openTree();

        runOnFx(() -> {
            assertNotNull("主页标签页未创建", state.pane.getHomeTab());
            ShellClickhouseHomeTab home = state.pane.getHomeTab();
            String version = ((javafx.scene.control.Label) getField(home.controller(), "version")).getText();
            assertNotNull("首页版本未加载", version);
            assertFalse("首页版本为空", version.isBlank());
            return null;
        });

        runOnFx(() -> {
            ShellClickhouseDatabaseTreeItem dbItem = state.databaseItem;
            assertEquals(DBDialect.CLICKHOUSE, dbItem.getDialect());
            assertNotNull("缺少 Tables 分组", dbItem.child(ShellDBTablesTreeItem.class));
            assertNotNull("缺少 Views 分组", dbItem.child(ShellDBViewsTreeItem.class));
            assertNotNull("缺少 Indexes 分组", dbItem.child(ShellDBIndexesTreeItem.class));
            assertNotNull("缺少 Queries 分组", dbItem.child(ShellDBQueriesTreeItem.class));

            ShellClickhouseTableTreeItem scopedTable = state.treeView.findTableItem(dbItem, TABLE);
            ShellClickhouseTableTreeItem otherTable = state.treeView.findTableItem(state.otherDatabaseItem, TABLE);
            assertNotNull("当前数据库未找到表", scopedTable);
            assertNotNull("第二个数据库未找到同名表", otherTable);
            assertFalse("同名表跨库查找串库", scopedTable == otherTable);

            ShellClickhouseRootTreeItem root = state.treeView.root();
            assertNotNull("根节点未加载数据库", root.schemaItem(DATABASE));
            assertNotNull("根节点未加载第二个数据库", root.schemaItem(OTHER_DATABASE));
            assertNotNull("无显式作用域时应回退到非系统数据库", root.schemaItem(null));
            assertFalse("无显式作用域时不应选择系统库",
                    root.schemaItem(null).dbName().equalsIgnoreCase("system"));

            assertNotNull("已存在表节点未在树中", dbItem.selectTable(TABLE));
            assertNotNull("视图节点未加载", state.treeView.findViewItem(dbItem, VIEW));
            assertFalse("索引未加载", dbItem.selectIndexes().isEmpty());

            List<ShellDBTableSubKind> tableGroups = new ArrayList<>();
            for (Object child : scopedTable.unfilteredChildren()) {
                if (child instanceof ShellDBTableSubGroupTreeItem group) {
                    tableGroups.add(group.kind());
                }
            }
            assertEquals("ClickHouse 表树只应显示字段与索引分组",
                    List.of(ShellDBTableSubKind.FIELD, ShellDBTableSubKind.INDEX), tableGroups);
            return null;
        });
    }

    @Test
    public void tableDesignLoadsColumnsIndexesAndSavesComment() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.databaseItem, TABLE);

        AtomicReference<DBTableAlertParam> paramRef = new AtomicReference<>();
        AtomicReference<String> previewRef = new AtomicReference<>();
        runOnFx(() -> {
            assertFalse("打开已有表被错误标脏", Boolean.TRUE.equals(getField(controller, "unsaved")));
            TabPane tabPane = (TabPane) getField(controller, "tabPane");
            List<String> tabIds = new ArrayList<>();
            for (Tab tab : tabPane.getTabs()) {
                tabIds.add(tab.getId());
            }
            assertTrue("ClickHouse 支持数据跳过索引，应保留索引页签: " + tabIds, tabIds.contains("indexTab"));
            assertFalse("ClickHouse 不支持外键，应隐藏外键页签: " + tabIds, tabIds.contains("foreignKeyTab"));
            assertFalse("ClickHouse 不支持触发器，应隐藏触发器页签: " + tabIds, tabIds.contains("triggerTab"));
            assertFalse("ClickHouse 不支持检查约束，应隐藏检查页签: " + tabIds, tabIds.contains("checkTab"));
            TableColumn<?, ?> indexUniqueColumn = (TableColumn<?, ?>) getField(controller, "indexUniqueColumn");
            assertFalse("ClickHouse 不支持唯一索引，应隐藏索引唯一列", indexUniqueColumn.isVisible());
            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            List<String> columns = new ArrayList<>();
            for (Object item : view.getItems()) {
                columns.add(((DBColumn) item).getName());
            }
            assertTrue("表设计未加载全部字段: " + columns,
                    columns.containsAll(List.of("id", "name", "amount", "memo", "flag")));
            DBStatusTableView indexView = (DBStatusTableView) getField(controller, "indexTable");
            assertEquals("表设计应加载一个跳过索引", 1, indexView.getItems().size());

            Object options = getField(controller, "options");
            assertTrue("未加载 ClickHouse 专用表选项面板", options instanceof ShellClickhouseTableOptionsController);
            FXTextField engine = (FXTextField) getField(options, "engine");
            FXTextField orderBy = (FXTextField) getField(options, "orderBy");
            FXTextField settings = (FXTextField) getField(options, "settings");
            assertEquals("MergeTree", engine.getText());
            assertEquals("id", orderBy.getText());
            assertTrue("已有表 SETTINGS 未回填: " + settings.getText(),
                    settings.getText().contains("merge_with_ttl_timeout")
                            && settings.getText().contains("1800"));
            assertFalse("已有表 ENGINE 应只读", engine.isEditable());
            assertFalse("已有表 ORDER BY 应只读", orderBy.isEditable());
            assertTrue("已有表 SETTINGS 可编辑", settings.isEditable());

            ((TextInputControl) getField(controller, "tableComment")).setText("UI order comment updated");
            DBTableAlertParam param = (DBTableAlertParam) invoke(controller, "alertParam");
            paramRef.set(param);
            assertEquals("UI 注释未流入保存参数", "UI order comment updated", param.getTable().getComment());
            assertNull("ClickHouse 表设计保存参数不应携带外键", param.getForeignKeys());

            invoke(controller, "initPreview");
            previewRef.set((String) invoke(getField(controller, "preview"), "getTextTrim"));
            return null;
        });
        String previewSql = previewRef.get().toUpperCase(Locale.ROOT);
        assertTrue("预览未生成注释修改语句: " + previewRef.get(),
                previewSql.contains("MODIFY COMMENT") && previewRef.get().contains("UI order comment updated"));

        client.alertTable(paramRef.get());

        DBTable altered = client.selectTable(tableSelect(DATABASE, TABLE));
        assertEquals("UI 修改的注释未落库", "UI order comment updated", altered.getComment());
        assertEquals("修改注释不应改变数据", 2L, rowCount(TABLE));

        ShellDBTableDesignTabController reopened = this.openTableDesign(state.databaseItem, TABLE);
        runOnFx(() -> {
            String comment = ((TextInputControl) getField(reopened, "tableComment")).getText();
            assertEquals("重新打开设计页未回读注释", "UI order comment updated", comment);
            return null;
        });
    }

    @Test
    public void tableDesignIndexRenameReplacesOldIndex() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.databaseItem, TABLE);

        AtomicReference<DBTableAlertParam> paramRef = new AtomicReference<>();
        AtomicReference<String> previewRef = new AtomicReference<>();
        runOnFx(() -> {
            DBStatusTableView indexView = (DBStatusTableView) getField(controller, "indexTable");
            DBIndex target = null;
            for (Object item : indexView.getItems()) {
                if (item instanceof DBIndex index && INDEX.equals(index.getName())) {
                    target = index;
                    break;
                }
            }
            assertNotNull("表设计页未找到待重命名索引", target);
            assertEquals(INDEX, target.originalName());
            target.setName("idx_ui_td_renamed");
            assertTrue("索引名称变更标记未生效", target.isNameChanged());
            DBTableAlertParam param = (DBTableAlertParam) invoke(controller, "alertParam");
            paramRef.set(param);
            invoke(controller, "initPreview");
            previewRef.set((String) invoke(getField(controller, "preview"), "getTextTrim"));
            return null;
        });
        String previewSql = previewRef.get().toUpperCase(Locale.ROOT);
        assertTrue("索引改名预览缺少 DROP INDEX: " + previewRef.get(),
                previewSql.contains("DROP INDEX") && previewRef.get().contains(INDEX));
        assertTrue("索引改名预览缺少 ADD INDEX: " + previewRef.get(),
                previewSql.contains("ADD INDEX") && previewRef.get().contains("idx_ui_td_renamed"));

        client.alertTable(paramRef.get());
        assertNull("改名后旧索引仍存在", findIndex(INDEX));
        DBIndex renamed = findIndex("idx_ui_td_renamed");
        assertNotNull("改名后新索引不存在", renamed);
        String definition = definitionOf(renamed);
        assertTrue("改名后应保留跳过索引类型与粒度: " + definition,
                definition.contains("bloom_filter") && definition.contains("GRANULARITY 4"));

        ShellDBTableDesignTabController reopened = this.openTableDesign(state.databaseItem, TABLE);
        runOnFx(() -> {
            DBStatusTableView indexView = (DBStatusTableView) getField(reopened, "indexTable");
            assertEquals("表设计页应只加载重命名后的索引", 1, indexView.getItems().size());
            assertEquals("idx_ui_td_renamed", ((DBIndex) indexView.getItems().get(0)).getName());
            return null;
        });
    }

    @Test
    public void tableDesignColumnRenameReplacesOldColumnAndKeepsData() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.databaseItem, TABLE);

        AtomicReference<DBTableAlertParam> firstParam = new AtomicReference<>();
        AtomicReference<String> firstPreview = new AtomicReference<>();
        runOnFx(() -> {
            DBStatusTableView view = (DBStatusTableView) getField(controller, "columnTable");
            DBColumn target = null;
            for (Object item : view.getItems()) {
                if (item instanceof DBColumn column && "name".equals(column.getName())) {
                    target = column;
                    break;
                }
            }
            assertNotNull("表设计页未找到待重命名字段", target);
            assertEquals("name", target.originalName());
            target.setName("name_aa11");
            assertTrue("字段名称变更标记未生效", target.isNameChanged());
            DBTableAlertParam param = (DBTableAlertParam) invoke(controller, "alertParam");
            firstParam.set(param);
            invoke(controller, "initPreview");
            firstPreview.set((String) invoke(getField(controller, "preview"), "getTextTrim"));
            return null;
        });
        String firstPreviewSql = firstPreview.get().toUpperCase(Locale.ROOT);
        assertTrue("重命名预览缺少 RENAME COLUMN: " + firstPreview.get(),
                firstPreviewSql.contains("RENAME COLUMN") && firstPreview.get().contains("`name_aa11`"));
        assertFalse("重命名不应生成 ADD COLUMN: " + firstPreview.get(),
                firstPreviewSql.contains("ADD COLUMN"));

        client.alertTable(firstParam.get());
        assertEquals("首次重命名后应保持原字段数量", List.of("id", "name_aa11", "amount", "memo", "flag"),
                tableColumnNames(TABLE));
        assertEquals("重命名不应改变数据", 2L, rowCount(TABLE));

        ShellDBTableDesignTabController reopened = this.openTableDesign(state.databaseItem, TABLE);
        AtomicReference<DBTableAlertParam> secondParam = new AtomicReference<>();
        AtomicReference<String> secondPreview = new AtomicReference<>();
        runOnFx(() -> {
            DBStatusTableView view = (DBStatusTableView) getField(reopened, "columnTable");
            DBColumn target = null;
            for (Object item : view.getItems()) {
                if (item instanceof DBColumn column && "name_aa11".equals(column.getName())) {
                    target = column;
                    break;
                }
            }
            assertNotNull("重新打开设计页未回读重命名字段", target);
            assertEquals("name_aa11", target.originalName());
            target.setName("name_aa22");
            DBTableAlertParam param = (DBTableAlertParam) invoke(reopened, "alertParam");
            secondParam.set(param);
            invoke(reopened, "initPreview");
            secondPreview.set((String) invoke(getField(reopened, "preview"), "getTextTrim"));
            return null;
        });
        String secondPreviewSql = secondPreview.get().toUpperCase(Locale.ROOT);
        assertTrue("二次重命名预览缺少 RENAME COLUMN: " + secondPreview.get(),
                secondPreviewSql.contains("RENAME COLUMN") && secondPreview.get().contains("`name_aa22`"));
        assertFalse("二次重命名不应生成 ADD COLUMN: " + secondPreview.get(),
                secondPreviewSql.contains("ADD COLUMN"));

        client.alertTable(secondParam.get());
        List<String> columns = tableColumnNames(TABLE);
        assertEquals("二次重命名后应保持原字段数量", List.of("id", "name_aa22", "amount", "memo", "flag"), columns);
        assertFalse("旧字段 name 不应残留: " + columns, columns.contains("name"));
        assertFalse("旧字段 name_aa11 不应残留: " + columns, columns.contains("name_aa11"));
        assertEquals("重命名后旧字段数据应保留", 1L, countWhere("name_aa22 = 'alpha'"));
        assertEquals("重命名后旧字段数据应保留", 1L, countWhere("name_aa22 = 'beta'"));
    }

    @Test
    public void tableOptionsEditAndClearTtlSettingsAndComment() throws Throwable {
        TreeState state = this.openTree();
        ShellDBTableDesignTabController controller = this.openTableDesign(state.databaseItem, OPTIONS_TABLE);

        AtomicReference<DBTableAlertParam> paramRef = new AtomicReference<>();
        AtomicReference<String> previewRef = new AtomicReference<>();
        runOnFx(() -> {
            ShellClickhouseTableOptionsController options =
                    (ShellClickhouseTableOptionsController) getField(controller, "options");
            FXTextField engine = (FXTextField) getField(options, "engine");
            FXTextField orderBy = (FXTextField) getField(options, "orderBy");
            FXTextField ttl = (FXTextField) getField(options, "ttl");
            FXTextField settings = (FXTextField) getField(options, "settings");
            assertEquals("MergeTree", engine.getText());
            assertEquals("id", orderBy.getText());
            assertTrue("TTL 未回填: " + ttl.getText(), ttl.getText().contains("365"));
            assertTrue("SETTINGS 未回填: " + settings.getText(), settings.getText().contains("3600"));
            assertFalse(engine.isEditable());
            assertFalse(orderBy.isEditable());
            assertTrue(ttl.isEditable());
            assertTrue(settings.isEditable());

            ttl.setText("created + INTERVAL 180 DAY");
            settings.setText("merge_with_ttl_timeout = 7200");
            ((TextInputControl) getField(controller, "tableComment")).setText("UI options updated");
            DBTableAlertParam param = (DBTableAlertParam) invoke(controller, "alertParam");
            paramRef.set(param);
            invoke(controller, "initPreview");
            previewRef.set((String) invoke(getField(controller, "preview"), "getTextTrim"));
            return null;
        });
        String preview = previewRef.get().toUpperCase(Locale.ROOT);
        assertTrue("预览缺少 MODIFY TTL: " + previewRef.get(), preview.contains("MODIFY TTL"));
        assertTrue("预览缺少 MODIFY SETTING: " + previewRef.get(), preview.contains("MODIFY SETTING"));
        assertTrue("预览缺少 MODIFY COMMENT: " + previewRef.get(), preview.contains("MODIFY COMMENT"));

        client.alertTable(paramRef.get());
        DBTable updated = client.selectTable(tableSelect(DATABASE, OPTIONS_TABLE));
        assertEquals("注释未更新", "UI options updated", updated.getComment());
        assertTrue("TTL 未更新: " + updated.getOriginalDataString("ttl"),
                String.valueOf(updated.getOriginalDataString("ttl")).contains("180"));
        assertTrue("SETTINGS 未更新: " + updated.getOriginalDataString("settings"),
                String.valueOf(updated.getOriginalDataString("settings")).contains("7200"));

        ShellDBTableDesignTabController reopened = this.openTableDesign(state.databaseItem, OPTIONS_TABLE);
        AtomicReference<DBTableAlertParam> clearParamRef = new AtomicReference<>();
        AtomicReference<String> clearPreviewRef = new AtomicReference<>();
        runOnFx(() -> {
            ShellClickhouseTableOptionsController options =
                    (ShellClickhouseTableOptionsController) getField(reopened, "options");
            FXTextField ttl = (FXTextField) getField(options, "ttl");
            FXTextField settings = (FXTextField) getField(options, "settings");
            assertTrue(ttl.getText().contains("180"));
            assertTrue(settings.getText().contains("7200"));
            ttl.setText("");
            settings.setText("");
            ((TextInputControl) getField(reopened, "tableComment")).setText("");
            DBTableAlertParam param = (DBTableAlertParam) invoke(reopened, "alertParam");
            clearParamRef.set(param);
            invoke(reopened, "initPreview");
            clearPreviewRef.set((String) invoke(getField(reopened, "preview"), "getTextTrim"));
            return null;
        });
        String clearPreview = clearPreviewRef.get().toUpperCase(Locale.ROOT);
        assertTrue("清空 TTL 预览缺少 REMOVE TTL: " + clearPreviewRef.get(), clearPreview.contains("REMOVE TTL"));
        assertTrue("清空 SETTINGS 预览缺少 RESET SETTING: " + clearPreviewRef.get(),
                clearPreview.contains("RESET SETTING"));

        client.alertTable(clearParamRef.get());
        DBTable cleared = client.selectTable(tableSelect(DATABASE, OPTIONS_TABLE));
        assertTrue("注释未清空", cleared.getComment() == null || cleared.getComment().isBlank());
        assertTrue("TTL 未清空", cleared.getOriginalDataString("ttl") == null
                || cleared.getOriginalDataString("ttl").isBlank());
        assertTrue("SETTINGS 未清空", cleared.getOriginalDataString("settings") == null
                || cleared.getOriginalDataString("settings").isBlank());
    }

    @Test
    public void viewDesignLoadsDefinitionPreviewSavesAndHidesUnsupportedTabs() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBViewDesignTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            TestableViewDesignTab tab = new TestableViewDesignTab();
            tab.loadForTest();
            ShellDBViewDesignTabController controller = tab.controllerForTest();
            ClickhouseView view = new ClickhouseView();
            view.setDbName(DATABASE);
            view.setName(VIEW);
            setField(controller, "target", state.databaseItem);
            setField(controller, "view", view);
            setField(controller, "newData", false);
            controllerRef.set(controller);
            return null;
        });
        ShellDBViewDesignTabController controller = controllerRef.get();
        runInBackground(() -> invoke(controller, "doInit"));

        runOnFx(() -> {
            javafx.scene.control.TabPane tabPane =
                    (javafx.scene.control.TabPane) getField(controller, "tabPane");
            assertFalse("ClickHouse 视图不应显示注释页签",
                    tabPane.getTabs().contains((javafx.scene.control.Tab) getField(controller, "commentTab")));
            assertFalse("ClickHouse 视图不应显示空白高级页签",
                    tabPane.getTabs().contains((javafx.scene.control.Tab) getField(controller, "advancedTab")));
            Editor definitionEditor = (Editor) getField(controller, "definition");
            String definition = definitionEditor.getTextTrim();
            assertNotNull(definition);
            assertTrue("视图定义未回填 SELECT: " + definition,
                    definition.toUpperCase(Locale.ROOT).contains("SELECT"));
            definitionEditor.text("SELECT id, name FROM `" + DATABASE + "`.`" + TABLE + "` WHERE amount > 0");
            invoke(controller, "initPreview");
            String preview = ((Editor) getField(controller, "preview")).getTextTrim();
            assertTrue("视图预览缺少 CREATE OR REPLACE VIEW: " + preview,
                    preview.toUpperCase(Locale.ROOT).contains("CREATE OR REPLACE VIEW"));
            DBView temp = (DBView) invoke(controller, "tempData");
            state.databaseItem.designAlertView(temp);
            return null;
        });

        DBView saved = client.selectView(new DBViewSelectParam(DATABASE, null, VIEW));
        assertNotNull("视图保存后不存在", saved);
        assertTrue("视图定义未写入条件: " + saved.getDefinition(),
                saved.getDefinition() != null && saved.getDefinition().contains("amount > 0"));
        assertEquals("修改视图不应改变底层数据", 2L, rowCount(TABLE));
    }

    @Test
    public void recordTabLoadsEditsAddsAndDeletesRows() throws Throwable {
        TreeState state = this.openTree();
        ShellClickhouseTableTreeItem tableItem = runOnFx(() ->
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
            List<DBRecord> items = recordItems(controller);
            assertEquals("记录页应加载 2 行", 2, items.size());
            assertEquals("alpha", items.get(0).getValue("name"));
            Node apply = (Node) getField(controller, "apply");
            assertTrue("初始 apply 应禁用", apply.isDisable());
            Node missingPk = (Node) getField(controller, "missPrimaryKey");
            assertFalse("有 ORDER BY 主键的表不应提示缺少主键", missingPk.isVisible());

            invoke(controller, "addRecord");
            assertEquals(3, recordItems(controller).size());
            DBRecord fresh = recordItems(controller).getLast();
            fresh.putValue("id", 3L);
            fresh.putValue("name", "ui-new");
            fresh.putValue("amount", new BigDecimal("99.9900"));
            fresh.putValue("memo", "from-ui");
            fresh.putValue("flag", true);
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);
        assertEquals("新增记录未落库", 1L, countWhere("id = 3 AND name = 'ui-new'"));

        runOnFx(() -> {
            DBRecord row = recordItems(controller).stream()
                    .filter(r -> String.valueOf(r.getValue("name")).equals("ui-new"))
                    .findFirst().orElseThrow();
            invoke(controller, "deleteRecords", List.of(row));
            assertEquals("删除后 UI 应为 2 行", 2, recordItems(controller).size());

            DBRecord first = recordItems(controller).stream()
                    .filter(r -> String.valueOf(r.getValue("id")).equals("1"))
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
        assertEquals("删除记录未落库", 0L, countWhere("id = 3"));
        assertEquals("剩余行数不正确", 2L, rowCount(TABLE));
    }

    @Test
    public void recordTabDisplaysAndUpdatesComplexValues() throws Throwable {
        TreeState state = this.openTree();
        ShellClickhouseTableTreeItem tableItem = runOnFx(() ->
                state.treeView.findTableItem(state.databaseItem, COMPLEX_TABLE));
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
            assertEquals(List.of(List.of(1, 2), List.of(3)), row.getValue("nested"));
            assertEquals(Map.of("k", 7), row.getValue("attrs"));
            assertEquals(List.of(1, "x"), row.getValue("pair"));

            String tagsText = ((FXTextField) ((DBRecordProperty) row.getProperties().get("tags")).getValue()).getText();
            assertTrue(tagsText, tagsText.contains("\"a\"") && tagsText.contains("\"b\""));
            assertFalse(tagsText, tagsText.contains("@") || tagsText.contains("com.clickhouse"));
            String numsText = ((FXTextField) ((DBRecordProperty) row.getProperties().get("nums")).getValue()).getText();
            assertTrue(numsText, numsText.replaceAll("\\s+", "").contains("[1,2,3]"));
            assertFalse(numsText, numsText.contains("@") || numsText.contains("com.clickhouse"));
            String nestedText = ((FXTextField) ((DBRecordProperty) row.getProperties().get("nested")).getValue()).getText();
            assertTrue(nestedText, nestedText.replaceAll("\\s+", "").contains("[[1,2],[3]]"));
            assertFalse(nestedText, nestedText.contains("@") || nestedText.contains("com.clickhouse"));
            String attrsText = ((FXTextField) ((DBRecordProperty) row.getProperties().get("attrs")).getValue()).getText();
            assertTrue(attrsText, attrsText.contains("\"k\"") && attrsText.contains("7"));
            assertFalse(attrsText, attrsText.contains("@") || attrsText.contains("com.clickhouse"));
            String pairText = ((FXTextField) ((DBRecordProperty) row.getProperties().get("pair")).getValue()).getText();
            assertTrue(pairText, pairText.contains("1") && pairText.contains("x"));
            assertFalse(pairText, pairText.contains("@") || pairText.contains("com.clickhouse"));

            DBRecordProperty numsProp = (DBRecordProperty) row.getProperties().get("nums");
            ((FXTextField) numsProp.getValue()).setText("[7, 8, 9]");
            numsProp.setChanged(true);
            invoke(controller, "apply");
            return null;
        });
        this.waitApplyFinished(controller);

        assertEquals("7,8,9", client.queryString(DATABASE, null,
                "SELECT arrayStringConcat(nums, ',') FROM `" + COMPLEX_TABLE + "` WHERE id = 1"));
        DBRecordSelectParam<DBColumn, ?> param = new DBRecordSelectParam<>(DATABASE, null, COMPLEX_TABLE);
        ClickhouseRecord reloaded = client.selectRecords(param).getFirst();
        assertEquals(List.of(7, 8, 9), reloaded.getValue("nums"));
        assertEquals(List.of("a", "b"), reloaded.getValue("tags"));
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
            assertTrue("查询编辑器不是 ClickHouse 实现",
                    getField(controller, "queryArea") instanceof ShellClickhouseQueryEditor);
            assertEquals(DBDialect.CLICKHOUSE, controller.getTarget().getDialect());
            ((Editor) getField(controller, "queryArea"))
                    .text("SELECT id, name FROM `" + DATABASE + "`.`" + TABLE + "` ORDER BY id");
            controllerRef.set(controller);
            return null;
        });
        ShellDBQueryMainTabController controller = controllerRef.get();
        String sql = "SELECT id, name FROM `" + DATABASE + "`.`" + TABLE + "` ORDER BY id";
        runInBackground(() -> {
            Method method = findMethod(controller.getClass(), "doRun", String.class);
            method.setAccessible(true);
            method.invoke(controller, sql);
        });

        runOnFx(() -> {
            javafx.scene.control.TabPane resultTabs =
                    (javafx.scene.control.TabPane) getField(controller, "resultTabPane");
            assertEquals("查询结果应渲染信息页 + 结果页", 2, resultTabs.getTabs().size());
            Object info = getField(controller, "infoTab");
            assertNotNull(info);
            return null;
        });
    }

    @Test
    public void queryResultTabUpdatesRecordWithPrimaryKey() throws Throwable {
        TreeState state = this.openTree();
        AtomicReference<ShellDBQueryMainTabController> controllerRef = new AtomicReference<>();
        runOnFx(() -> {
            state.pane.openQuery(null, state.databaseItem);
            ShellDBQueryMainTab tab = state.pane.getTab(ShellDBQueryMainTab.class);
            ShellDBQueryMainTabController controller = tab.controller();
            ((Editor) getField(controller, "queryArea"))
                    .text("SELECT id, name, amount FROM `" + DATABASE + "`.`" + TABLE + "` ORDER BY id");
            controllerRef.set(controller);
            return null;
        });
        ShellDBQueryMainTabController controller = controllerRef.get();
        String sql = "SELECT id, name, amount FROM `" + DATABASE + "`.`" + TABLE + "` ORDER BY id";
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
            assertTrue("查询结果字段应为 ClickhouseColumn", result.getPrimaryKey() instanceof ClickhouseColumn);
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
        assertEquals("alpha-query", client.queryString(DATABASE, null,
                "SELECT name FROM `" + DATABASE + "`.`" + TABLE + "` WHERE id = 1"));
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
        TerminalExecuteResult select = terminal.eval("SELECT count() FROM `" + DATABASE + "`.`" + TABLE + "`");
        assertTrue("终端 SQL 执行失败: " + select.getErrMsg(), select.isSuccess());
        assertTrue("终端输出应包含行数 2: " + select.result(), select.result().contains("2"));
        TerminalExecuteResult use = terminal.eval("use " + OTHER_DATABASE);
        assertTrue("终端 use 命令失败: " + use.getErrMsg(), use.isSuccess());
        TerminalExecuteResult show = terminal.eval("show tables");
        assertTrue("终端 show tables 失败: " + show.getErrMsg(), show.isSuccess());
        assertTrue("use 后 show tables 应显示另一库的同名表: " + show.result(), show.result().contains(TABLE));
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
        assertTrue("索引定义未回填 ALTER TABLE ADD INDEX: " + definition,
                definition.toUpperCase(Locale.ROOT).contains("ALTER TABLE")
                        && definition.contains(INDEX) && definition.contains("GRANULARITY 4"));

        runOnFx(() -> {
            ((Editor) getField(controller, "definition"))
                    .text(definition.replace("GRANULARITY 4", "GRANULARITY 8"));
            return null;
        });
        runInBackground(() -> invoke(controller, "doSave"));
        DBIndex rebuilt = findIndex(INDEX);
        assertNotNull("重建后索引不存在", rebuilt);
        assertTrue("重建后粒度未更新: " + definitionOf(rebuilt), definitionOf(rebuilt).contains("GRANULARITY 8"));
        runOnFx(() -> {
            String refreshed = ((Editor) getField(controller, "definition")).getTextTrim();
            assertTrue("设计页未回读新粒度: " + refreshed, refreshed.contains("GRANULARITY 8"));
            return null;
        });

        runOnFx(() -> {
            ((Editor) getField(controller, "definition")).text(definition
                    .replace("GRANULARITY 4", "GRANULARITY 8").replace(INDEX, "idx_ui_renamed"));
            return null;
        });
        runInBackground(() -> invoke(controller, "doSave"));
        assertNull("改名后旧索引仍存在", findIndex(INDEX));
        DBIndex renamed = findIndex("idx_ui_renamed");
        assertNotNull("改名后新索引不存在", renamed);
        assertTrue(definitionOf(renamed).contains("GRANULARITY 8"));

        AtomicReference<ShellDBIndexDesignTabController> newControllerRef = new AtomicReference<>();
        runOnFx(() -> {
            ClickhouseIndex index = (ClickhouseIndex) state.databaseItem.newIndex();
            index.setDbName(DATABASE);
            index.setTableName(TABLE);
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
            assertTrue("新建模板应提示 ALTER TABLE ADD INDEX: " + template,
                    template.contains("ALTER TABLE") && template.contains("ADD INDEX"));
            ((Editor) getField(newController, "definition")).text(
                    "ALTER TABLE `" + DATABASE + "`.`" + TABLE + "` ADD INDEX idx_ui_new memo TYPE minmax GRANULARITY 1;");
            return null;
        });
        runInBackground(() -> invoke(newController, "doSave"));
        DBIndex created = findIndex("idx_ui_new");
        assertNotNull("新索引未落库", created);
        assertNotNull("新索引定义未读取到", definitionOf(created));
    }

    // ===== UI 打开与夹具辅助 =====

    private TreeState openTree() throws Throwable {
        AtomicReference<TreeState> stateRef = new AtomicReference<>();
        runOnFx(() -> {
            ShellClickhouseTabPane pane = new ShellClickhouseTabPane();
            pane.setClient(client);
            ShellClickhouseTreeView treeView = new ShellClickhouseTreeView();
            treeView.setClient(client);
            pane.setTreeView(treeView);
            ShellClickhouseRootTreeItem root = treeView.root();
            root.loadChild();
            root.expend();
            ShellClickhouseDatabaseTreeItem dbItem = root.schemaItem(DATABASE);
            ShellClickhouseDatabaseTreeItem otherItem = root.schemaItem(OTHER_DATABASE);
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
            for (ShellClickhouseDatabaseTreeItem item : List.of(state.databaseItem, state.otherDatabaseItem)) {
                item.child(ShellDBTablesTreeItem.class).loadChildSync();
                item.child(ShellDBViewsTreeItem.class).loadChildSync();
            }
            state.databaseItem.child(ShellDBIndexesTreeItem.class).loadChild();
            state.databaseItem.child(ShellDBQueriesTreeItem.class).loadChild();
            return null;
        });
        waitUntil(() -> runOnFx(() ->
                state.treeView.findTableItem(state.databaseItem, TABLE) != null
                        && state.treeView.findTableItem(state.otherDatabaseItem, TABLE) != null
                        && state.treeView.findViewItem(state.databaseItem, VIEW) != null
                        && !state.databaseItem.selectIndexes().isEmpty()
                        && !state.databaseItem.child(ShellDBIndexesTreeItem.class).isLoading()
                        && !state.databaseItem.child(ShellDBQueriesTreeItem.class).isLoading()));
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

    private ShellDBTableDesignTabController openTableDesign(ShellClickhouseDatabaseTreeItem dbItem,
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

    private static long rowCount(String tableName) {
        return countWhere(tableName, "1 = 1");
    }

    private static long countWhere(String condition) {
        return countWhere(TABLE, condition);
    }

    private static long countWhere(String tableName, String condition) {
        Object value = client.executeSql(DATABASE, null, "SELECT count() AS c FROM `" + tableName
                        + "` WHERE " + condition)
                .getResults().getFirst().getRecords().getFirst().getValue("c");
        return Long.parseLong(String.valueOf(value));
    }

    private static DBIndex findIndex(String name) {
        DBIndexSelectParam param = new DBIndexSelectParam(DATABASE, null, null);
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

    private static final class TreeState {
        private final ShellClickhouseTabPane pane;
        private final ShellClickhouseTreeView treeView;
        private final ShellClickhouseDatabaseTreeItem databaseItem;
        private final ShellClickhouseDatabaseTreeItem otherDatabaseItem;

        private TreeState(ShellClickhouseTabPane pane, ShellClickhouseTreeView treeView,
                          ShellClickhouseDatabaseTreeItem databaseItem,
                          ShellClickhouseDatabaseTreeItem otherDatabaseItem) {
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
        }, "clickhouse-ui-worker");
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