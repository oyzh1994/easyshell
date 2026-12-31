package cn.oyzh.easyshell.questdb;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryUtil;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.questdb.object.QuestdbRecord;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryResult;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.easyshell.terminal.questdb.ShellQuestdbTerminalPane;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.questdb.ShellQuestdbTreeView;
import cn.oyzh.easyshell.trees.questdb.root.ShellQuestdbRootTreeItem;
import cn.oyzh.easyshell.trees.questdb.table.ShellQuestdbTableTreeItem;
import cn.oyzh.easyshell.trees.questdb.terminal.ShellQuestdbTerminalTreeItem;
import cn.oyzh.easyshell.trees.questdb.view.ShellQuestdbViewTreeItem;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.common.dto.Paging;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.plus.gui.svg.glyph.database.QuestDBSVGGlyph;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * QuestDB 查询补全索引、数据库树与查询/终端目标的真库集成测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbQueryAndUiIntegrationTest {

    private static final String HOST = property("questdb.host", "QUESTDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("questdb.port", "QUESTDB_PORT", "18812"));
    private static final String USER = property("questdb.user", "QUESTDB_USER", "easyshell");
    private static final String PASSWORD = property("questdb.password", "QUESTDB_PASSWORD", "QuestDB@2026");
    private static final String DATABASE = property("questdb.database", "QUESTDB_DATABASE", "qdb");

    private static final String PREFIX = "qd_ui_";

    private static ShellQuestdbClient client;

    private static ShellConnect connect;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("QuestDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellJdbcDriverContext.initialize();
        ShellQuestdbColumnUtil.init();
        connect = new ShellConnect();
        connect.setId("questdb-ui-it");
        connect.setName("questdb-ui-it");
        connect.setOsType(ShellPrototype.QUESTDB);
        connect.setType(ShellPrototype.QUESTDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellQuestdbClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        cleanup();
        // 测试所需对象
        execute("CREATE TABLE \"qd_ui_table\" (\"id\" LONG, \"name\" SYMBOL)");
        execute("CREATE TABLE \"qd_ui_table2\" (\"id\" LONG)");
        execute("CREATE VIEW \"qd_ui_view\" AS SELECT \"id\", \"name\" FROM \"qd_ui_table\"");
    }

    @AfterClass
    public static void tearDown() {
        try {
            ShellQuestdbQueryUtil.release(client);
        } catch (Exception ignored) {
        }
        cleanup();
        if (client != null) {
            client.close();
        }
    }

    private static String property(String name, String env, String defaultValue) {
        String value = System.getProperty(name);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static void cleanup() {
        if (client == null || !client.isConnected()) {
            return;
        }
        try {
            client.executeSqlSimple(null, null, "DROP VIEW IF EXISTS \"qd_ui_view\"");
        } catch (Exception ignored) {
        }
        for (String table : List.of("qd_ui_table", "qd_ui_table2")) {
            try {
                client.executeSqlSimple(null, null, "DROP TABLE IF EXISTS \"" + table + "\"");
            } catch (Exception ignored) {
            }
        }
    }

    private static void execute(String sql) {
        client.executeSqlSimple(null, null, sql);
    }

    private static String queryName(String sql) {
        cn.oyzh.fx.db.query.DBQueryResults<? extends DBQueryResult> results = client.executeSql(null, null, sql);
        assertTrue(results.getErrMsg(), results.isSuccess());
        return String.valueOf(results.getResults().getFirst().getRecords().getFirst().getValue("name"));
    }

    private static void awaitCondition(BooleanSupplier condition, String message) throws Exception {
        for (int attempt = 0; attempt < 50; attempt++) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(100);
        }
        assertTrue(message, condition.getAsBoolean());
    }

    /**
     * 查询补全索引按连接隔离，支持激活、刷新与释放
     */
    @Test
    public void queryIndexLifecycle() throws Exception {
        ShellQuestdbQueryUtil.release(client);
        String connectId = client.iid();
        assertNotNull(connectId);
        // QuestDB 无独立库层级，数据库集恒为空
        assertTrue(ShellQuestdbQueryUtil.getDatabases(connectId).isEmpty());

        // activateIndex 异步加载表与视图
        ShellQuestdbQueryUtil.activateIndex(client);
        awaitCondition(() -> ShellQuestdbQueryUtil.getTables(connectId).contains("qd_ui_table"),
                "activateIndex 后应加载表索引: " + ShellQuestdbQueryUtil.getTables(connectId));
        awaitCondition(() -> ShellQuestdbQueryUtil.getViews(connectId).contains("qd_ui_view"),
                "activateIndex 后应加载视图索引: " + ShellQuestdbQueryUtil.getViews(connectId));
        assertFalse(ShellQuestdbQueryUtil.getTables(connectId).contains("qd_ui_not_exists"));

        // 新建表后刷新表索引可见
        String extraTable = "qd_ui_extra";
        execute("DROP TABLE IF EXISTS \"" + extraTable + "\"");
        execute("CREATE TABLE \"" + extraTable + "\" (\"id\" LONG)");
        try {
            ShellQuestdbQueryUtil.refreshTables(client);
            awaitCondition(() -> ShellQuestdbQueryUtil.getTables(connectId).contains(extraTable),
                    "refreshTables 后应看到新表: " + ShellQuestdbQueryUtil.getTables(connectId));
        } finally {
            execute("DROP TABLE IF EXISTS \"" + extraTable + "\"");
        }

        // 新建视图后刷新视图索引可见
        String extraView = "qd_ui_extra_view";
        execute("DROP VIEW IF EXISTS \"" + extraView + "\"");
        execute("CREATE VIEW \"" + extraView + "\" AS SELECT \"id\" FROM \"qd_ui_table\"");
        try {
            ShellQuestdbQueryUtil.refreshViews(client);
            awaitCondition(() -> ShellQuestdbQueryUtil.getViews(connectId).contains(extraView),
                    "refreshViews 后应看到新视图: " + ShellQuestdbQueryUtil.getViews(connectId));
        } finally {
            execute("DROP VIEW IF EXISTS \"" + extraView + "\"");
        }

        // refreshIndex 全量刷新
        ShellQuestdbQueryUtil.refreshIndex(client);
        awaitCondition(() -> ShellQuestdbQueryUtil.getTables(connectId).contains("qd_ui_table2"),
                "refreshIndex 后应看到全部表: " + ShellQuestdbQueryUtil.getTables(connectId));

        // 释放后索引清空，可重新激活
        ShellQuestdbQueryUtil.release(client);
        assertTrue("释放后表索引应为空: " + ShellQuestdbQueryUtil.getTables(connectId),
                ShellQuestdbQueryUtil.getTables(connectId).isEmpty());
        assertTrue(ShellQuestdbQueryUtil.getViews(connectId).isEmpty());
        ShellQuestdbQueryUtil.activateIndex(client);
        awaitCondition(() -> ShellQuestdbQueryUtil.getTables(connectId).contains("qd_ui_table"),
                "重新激活后应恢复表索引");
    }

    /**
     * 数据库树分组、节点菜单、查询目标与终端目标
     */
    @Test
    public void treeGroupsQueryTargetAndTerminal() throws Throwable {
        this.runFx(() -> {
            ShellQuestdbTreeView treeView = new ShellQuestdbTreeView();
            treeView.setClient(client);
            ShellQuestdbRootTreeItem root = treeView.root();
            assertTrue(root.getValue().graphic() instanceof QuestDBSVGGlyph);
            assertEquals(client.scopeName(), root.dbName());
            assertEquals(client.scopeName(), root.scopeName());
            assertEquals(null, root.schema());
            assertTrue(root.newView() instanceof QuestdbView);
            assertFalse(root.supportFunctionRename());
            assertFalse(root.supportFunctionDrop());
            assertFalse(root.supportFunctionClone());

            root.loadChild();
            assertEquals(4, root.getChildren().size());
            assertTrue(root.getChildren().get(0) instanceof ShellDBTablesTreeItem);
            assertTrue(root.getChildren().get(1) instanceof ShellDBViewsTreeItem);
            assertTrue(root.getChildren().get(2) instanceof ShellDBQueriesTreeItem);
            assertTrue(root.getChildren().get(3) instanceof ShellQuestdbTerminalTreeItem);
            for (var child : root.getChildren()) {
                assertFalse(child instanceof ShellDBIndexesTreeItem);
                assertFalse(child instanceof ShellDBTriggersTreeItem);
                assertFalse(child instanceof ShellDBFunctionsTreeItem);
                assertFalse(child instanceof ShellDBProceduresTreeItem);
            }

            // 表节点：公共完整菜单 + 专用操作
            ShellDBTablesTreeItem<?> tableGroup = (ShellDBTablesTreeItem<?>) root.getChildren().get(0);
            tableGroup.loadChildSync();
            assertTrue(tableGroup.unfilteredChildrenSize() >= 2);
            ShellQuestdbTableTreeItem tableItem = tableGroup.unfilteredChildren().stream()
                    .filter(item -> item instanceof ShellQuestdbTableTreeItem)
                    .map(item -> (ShellQuestdbTableTreeItem) item)
                    .filter(item -> "qd_ui_table".equalsIgnoreCase(item.tableName()))
                    .findFirst().orElse(null);
            assertNotNull("树中应存在 qd_ui_table 节点", tableItem);
            List<javafx.scene.control.MenuItem> tableMenu = tableItem.getMenuItems();
            assertTrue("表节点应提供完整菜单: " + tableMenu.size(), tableMenu.size() >= 10);
            String tableSource = Files.readString(Path.of(
                    "src/main/java/cn/oyzh/easyshell/trees/questdb/table/ShellQuestdbTableTreeItem.java"),
                    StandardCharsets.UTF_8);
            assertFalse(tableSource.contains("public List<MenuItem> getMenuItems"));
            assertTrue(tableSource.contains("loadTableInfo"));

            // 视图节点：完整菜单 + 重命名/删除
            ShellDBViewsTreeItem<?> viewGroup = (ShellDBViewsTreeItem<?>) root.getChildren().get(1);
            viewGroup.loadChildSync();
            ShellQuestdbViewTreeItem viewItem = viewGroup.unfilteredChildren().stream()
                    .filter(item -> item instanceof ShellQuestdbViewTreeItem)
                    .map(item -> (ShellQuestdbViewTreeItem) item)
                    .filter(item -> "qd_ui_view".equalsIgnoreCase(item.viewName()))
                    .findFirst().orElse(null);
            assertNotNull("树中应存在 qd_ui_view 节点", viewItem);
            List<javafx.scene.control.MenuItem> viewMenu = viewItem.getMenuItems();
            assertTrue("视图节点应提供完整菜单: " + viewMenu.size(), viewMenu.size() >= 7);
            String viewSource = Files.readString(Path.of(
                    "src/main/java/cn/oyzh/easyshell/trees/questdb/view/ShellQuestdbViewTreeItem.java"),
                    StandardCharsets.UTF_8);
            assertFalse(viewSource.contains("public List<MenuItem> getMenuItems"));
            assertTrue(viewSource.contains("renameObject"));
            assertTrue(viewSource.contains("dropObject"));

            // 简单单表查询视图：记录页可编辑，写入映射回基础表
            assertTrue("简单单表查询视图应可更新", viewItem.isUpdatable());
            DBRecordData insertData = new DBRecordData();
            for (QuestdbColumn column : viewItem.columns()) {
                if ("id".equalsIgnoreCase(column.getName())) {
                    insertData.put(column, 100L);
                } else if ("name".equalsIgnoreCase(column.getName())) {
                    insertData.put(column, "before");
                }
            }
            assertEquals(1L, viewItem.insertRecord(insertData));
            Paging<? extends DBRecord> viewPage = viewItem.recordPage(0, 10, List.of(), viewItem.columns());
            assertEquals(1L, viewPage.count());
            assertEquals(100L, ((Number) viewPage.dataList().getFirst().getValue("id")).longValue());
            assertEquals("before", viewPage.dataList().getFirst().getValue("name"));

            // 更新：按原值条件写回基础表
            DBRecordData originalData = new DBRecordData();
            DBRecordData changedData = new DBRecordData();
            for (QuestdbColumn column : viewItem.columns()) {
                if ("id".equalsIgnoreCase(column.getName())) {
                    originalData.put(column, 100L);
                } else if ("name".equalsIgnoreCase(column.getName())) {
                    originalData.put(column, "before");
                    changedData.put(column, "after");
                }
            }
            assertTrue(viewItem.updateRecord(changedData, originalData) >= 1);
            Paging<? extends DBRecord> updatedPage = viewItem.recordPage(0, 10, List.of(), viewItem.columns());
            assertEquals(1L, updatedPage.count());
            assertEquals("after", updatedPage.dataList().getFirst().getValue("name"));
            assertEquals(100L, ((Number) updatedPage.dataList().getFirst().getValue("id")).longValue());

            // 查询目标：QuestDB 方言、单作用域、结果导出操作必须绑定
            ShellQueryTarget queryTarget = ShellQueryTargets.of(root);
            assertNotNull("QuestDB 树根应创建查询目标", queryTarget);
            assertEquals(DBDialect.QUESTDB, queryTarget.getDialect());
            // QuestDB 单库作用域，查询目标作用域取当前数据库名
            assertEquals(client.scopeName(), queryTarget.scope());
            DBColumnBase scopeColumn = new DBColumnBase(DBDialect.QUESTDB);
            scopeColumn.setDbName("SCOPE_DB");
            DBQueryResult queryResult = new DBQueryResult() {
                @Override
                public void parseResult(ResultSet resultSet, Connection connection, boolean readonly) {
                }
            };
            queryResult.setColumns(DBColumns.of(List.of(scopeColumn)));
            assertEquals("SCOPE_DB", queryTarget.scope(queryResult));
            java.lang.reflect.Field exportOp = queryTarget.getClass().getDeclaredField("exportOp");
            exportOp.setAccessible(true);
            assertNotNull("QuestDB 查询目标必须绑定导出操作", exportOp.get(queryTarget));

            // 查询结果编辑：完整字段的单表查询可更新，保存按钮依赖 isUpdatable
            DBQueryResult tableResult = queryTarget.executeSingleSql("SELECT * FROM \"qd_ui_table\"");
            assertTrue("单表全字段查询应可更新", tableResult.isUpdatable());
            assertEquals("qd_ui_table", ((ShellQuestdbQueryResult) tableResult).getUpdatableTable());
            QuestdbRecord tableRecord = (QuestdbRecord) tableResult.getRecords().getFirst();
            assertEquals(100L, ((Number) tableRecord.getValue("id")).longValue());
            tableRecord.putValue("name", "query-after");
            tableRecord.getProperty("name").setChanged(true);
            queryTarget.updateRecord(tableRecord, tableResult);
            assertEquals("query-after", queryName("SELECT name FROM \"qd_ui_table\" WHERE id = 100"));
            // 新增记录
            QuestdbRecord newRecord = (QuestdbRecord) queryTarget.createRecord(tableResult.columnList());
            newRecord.putValue("id", 101L);
            newRecord.putValue("name", "query-insert");
            queryTarget.insertRecord(newRecord, tableResult);
            assertEquals("query-insert", queryName("SELECT name FROM \"qd_ui_table\" WHERE id = 101"));
            // 简单单表查询视图的查询结果映射回基础表更新
            DBQueryResult viewQueryResult = queryTarget.executeSingleSql("SELECT * FROM \"qd_ui_view\"");
            assertTrue("简单单表查询视图查询应可更新", viewQueryResult.isUpdatable());
            assertEquals("qd_ui_table", ((ShellQuestdbQueryResult) viewQueryResult).getUpdatableTable());
            QuestdbRecord viewQueryRecord = (QuestdbRecord) viewQueryResult.getRecords().stream()
                    .filter(r -> r.getValue("id") instanceof Number n && n.longValue() == 100L)
                    .findFirst().orElseThrow();
            viewQueryRecord.putValue("name", "view-query-after");
            viewQueryRecord.getProperty("name").setChanged(true);
            queryTarget.updateRecord(viewQueryRecord, viewQueryResult);
            assertEquals("view-query-after", queryName("SELECT name FROM \"qd_ui_table\" WHERE id = 100"));
            // 聚合查询不可更新
            assertFalse(queryTarget.executeSingleSql("SELECT count() AS total FROM \"qd_ui_table\"").isUpdatable());

            // 终端目标：QuestDB 专用终端
            ShellTerminalTarget terminalTarget = ShellTerminalTargets.of(root);
            assertNotNull("QuestDB 树根应创建终端目标", terminalTarget);
            assertEquals(DBDialect.QUESTDB, terminalTarget.getDialect());
            DBTerminalPane pane = terminalTarget.newTerminalPane();
            assertTrue(pane instanceof ShellQuestdbTerminalPane);
            assertSame(client, ((ShellQuestdbTerminalPane) pane).getClient());

            // 查询补全分析器类型存在
            cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryTokenAnalyzer analyzer =
                    new cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryTokenAnalyzer();
            assertNotNull(analyzer);
        });
    }

    private void runFx(ThrowingRunnable action) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        javafx.application.Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            if (error.get() instanceof AssertionError assertionError) {
                throw assertionError;
            }
            throw new AssertionError("JavaFX action failed", error.get());
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
