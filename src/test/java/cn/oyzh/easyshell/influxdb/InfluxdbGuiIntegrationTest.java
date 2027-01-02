package cn.oyzh.easyshell.influxdb;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.influxdb.object.InfluxdbDatabase;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryEditor;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTabController;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTabController;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.tabs.influxdb.ShellInfluxdbTabPane;
import cn.oyzh.easyshell.tabs.influxdb.home.ShellInfluxdbHomeTab;
import cn.oyzh.easyshell.tabs.influxdb.home.ShellInfluxdbHomeTabController;
import cn.oyzh.easyshell.terminal.influxdb.ShellInfluxdbTerminalPane;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.influxdb.ShellInfluxdbTreeView;
import cn.oyzh.easyshell.trees.influxdb.database.ShellInfluxdbDatabaseTreeItem;
import cn.oyzh.easyshell.trees.influxdb.table.ShellInfluxdbTableTreeItem;
import cn.oyzh.easyshell.util.influxdb.ShellInfluxdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.plus.gui.svg.glyph.database.DatabaseSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.InfluxDBSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * InfluxDB 真实 JavaFX 界面集成测试（真实 Stage + 真实 Docker InfluxDB）。
 * <p>
 * 覆盖连接标签页容器、数据库树、主页签、打开的查询标签页（编辑器/目标/执行渲染）、
 * measurement 记录标签页与终端标签页，验证 FXML 绑定与真实服务交互。
 *
 * @author oyzh
 * @since 2027-01-02
 */
@SuppressWarnings("unchecked")
public class InfluxdbGuiIntegrationTest {

    private static final String HOST = property("influxdb.host", "INFLUXDB_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("influxdb.port", "INFLUXDB_PORT", "18086"));
    private static final String USER = property("influxdb.user", "INFLUXDB_USER", "admin");
    private static final String PASSWORD = property("influxdb.password", "INFLUXDB_PASSWORD", "");
    private static final String DATABASE = property("influxdb.gui.database", "INFLUXDB_GUI_DATABASE", "infl_gui_db");
    private static final String TABLE = "infl_gui_table";

    private static ShellInfluxdbClient client;
    private static ShellConnect connect;

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Assume.assumeTrue("InfluxDB endpoint is not reachable", isReachable(HOST, PORT));
        ShellInfluxdbColumnUtil.init();
        connect = new ShellConnect();
        connect.setId("influxdb-gui-it");
        connect.setName("influxdb-gui-it");
        connect.setOsType(ShellPrototype.INFLUXDB);
        connect.setType(ShellPrototype.INFLUXDB);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase(DATABASE);
        connect.setConnectTimeOut(5);
        client = new ShellInfluxdbClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        if (!client.existDatabase(DATABASE)) {
            client.createDatabase(new InfluxdbDatabase(DATABASE));
        }
        resetFixture();
    }

    @AfterClass
    public static void tearDown() {
        if (client != null) {
            try {
                if (client.existDatabase(DATABASE)) {
                    client.dropDatabase(DATABASE);
                }
            } catch (Exception ignored) {
            }
            client.close();
        }
    }

    private static void resetFixture() throws Exception {
        if (client.existTable(client.table(DATABASE, null, TABLE))) {
            client.dropTable(client.table(DATABASE, null, TABLE));
        }
        client.insertBatch(DATABASE, null, List.of(
                TABLE + ",host=gui1,region=cn usage=11.5,cores=2i 1700000101000000000",
                TABLE + ",host=gui2,region=cn usage=22.5,cores=4i 1700000102000000000"), false);
    }

    @Test
    public void realStageTreeHomeQueryRecordAndTerminalTabs() throws Throwable {
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<ShellInfluxdbTabPane> paneRef = new AtomicReference<>();
        AtomicReference<ShellInfluxdbTreeView> treeRef = new AtomicReference<>();
        AtomicReference<ShellInfluxdbDatabaseTreeItem> dbItemRef = new AtomicReference<>();
        try {
            runOnFx(() -> {
                ShellInfluxdbTabPane tabPane = new ShellInfluxdbTabPane();
                tabPane.setClient(client);
                ShellInfluxdbTreeView treeView = new ShellInfluxdbTreeView();
                treeView.setClient(client);
                treeView.setTabPane(tabPane);
                tabPane.setTreeView(treeView);
                tabPane.initNode();
                VBox root = new VBox(treeView, tabPane);
                Stage stage = new Stage();
                stage.setTitle("InfluxDB GUI Integration");
                stage.setX(60);
                stage.setY(60);
                stage.setAlwaysOnTop(true);
                stage.setScene(new Scene(root, 1100, 760));
                stage.show();
                treeView.root().loadChild();
                stageRef.set(stage);
                paneRef.set(tabPane);
                treeRef.set(treeView);
                return null;
            });

            await("数据库节点加载", () -> {
                ShellInfluxdbTreeView treeView = treeRef.get();
                if (treeView.root() == null) {
                    return false;
                }
                for (Object child : treeView.root().getChildren()) {
                    if (child instanceof ShellInfluxdbDatabaseTreeItem item && DATABASE.equals(item.dbName())) {
                        dbItemRef.set(item);
                        return true;
                    }
                }
                return false;
            }, 10000);

            runOnFx(() -> {
                ShellInfluxdbTabPane tabPane = paneRef.get();
                ShellInfluxdbTreeView treeView = treeRef.get();
                ShellInfluxdbDatabaseTreeItem dbItem = dbItemRef.get();
                assertTrue(treeView.root().getValue().graphic() instanceof InfluxDBSVGGlyph);
                assertTrue(dbItem.getValue().graphic() instanceof DatabaseSVGGlyph);
                assertNotNull("连接标签页应初始化主页签", tabPane.getHomeTab());
                // 展开数据库节点，触发异步分组加载
                dbItem.loadChild();
                return null;
            });

            await("主页签信息加载", () -> {
                ShellInfluxdbHomeTab home = paneRef.get().getHomeTab();
                if (home == null || home.controller() == null) {
                    return false;
                }
                try {
                    Object type = getField(home.controller(), "type");
                    Object version = getField(home.controller(), "version");
                    return type != null && version != null;
                } catch (Exception ex) {
                    return false;
                }
            }, 10000);

            await("数据库分组加载", () -> dbItemRef.get() != null && dbItemRef.get().getChildren().size() == 3, 10000);

            runOnFx(() -> {
                ShellInfluxdbHomeTabController homeController = paneRef.get().getHomeTab().controller();
                assertEquals("InfluxDB", textOf(getField(homeController, "type")));
                String version = textOf(getField(homeController, "version"));
                assertTrue("主页签版本应来自真实服务: " + version, version.contains("1.8"));
                assertEquals("jdbc:influxdb:http://" + HOST + ":" + PORT, textOf(getField(homeController, "url")));
                assertEquals(DATABASE, textOf(getField(homeController, "database")));
                assertEquals("false", textOf(getField(homeController, "readOnly")));

                ShellInfluxdbDatabaseTreeItem dbItem = dbItemRef.get();
                ShellDBTablesTreeItem<?> tableGroup = (ShellDBTablesTreeItem<?>) dbItem.getChildren().getFirst();
                tableGroup.loadChildSync();
                ShellInfluxdbTableTreeItem tableItem = tableGroup.unfilteredChildren().stream()
                        .filter(item -> item instanceof ShellInfluxdbTableTreeItem)
                        .map(item -> (ShellInfluxdbTableTreeItem) item)
                        .filter(item -> TABLE.equals(item.tableName()))
                        .findFirst().orElse(null);
                assertNotNull("真实 Stage 中应加载到 measurement 节点", tableItem);
                assertNotNull("measurement 节点应显示表图标", tableItem.getValue().graphic());
                return null;
            });

            // 打开查询标签页，验证编辑器、目标绑定与真实执行渲染
            runOnFx(() -> {
                ShellInfluxdbDatabaseTreeItem dbItem = dbItemRef.get();
                ShellQuery query = new ShellQuery();
                query.setContent("SELECT * FROM \"" + TABLE + "\" ORDER BY time ASC");
                paneRef.get().openQuery(query, dbItem);
                return null;
            });

            await("查询标签页创建", () -> {
                for (Tab tab : paneRef.get().getTabs()) {
                    if (tab instanceof ShellDBQueryMainTab queryTab && queryTab.controller() != null
                            && queryTab.target() != null) {
                        return true;
                    }
                }
                return false;
            }, 10000);

            AtomicReference<ShellDBQueryMainTab> queryTabRef = new AtomicReference<>();
            runOnFx(() -> {
                ShellDBQueryMainTab queryTab = null;
                for (Tab tab : paneRef.get().getTabs()) {
                    if (tab instanceof ShellDBQueryMainTab candidate && candidate.target() != null) {
                        queryTab = candidate;
                        break;
                    }
                }
                assertNotNull("应创建查询标签页", queryTab);
                queryTabRef.set(queryTab);
                ShellQueryTarget target = queryTab.target();
                assertEquals(DBDialect.INFLUXDB, target.getDialect());
                assertEquals(DATABASE, target.scope());
                ShellDBQueryMainTabController controller = queryTab.controller();
                Object editor = getField(controller, "queryArea");
                assertTrue("查询编辑器应为 InfluxDB 方言编辑器", editor instanceof ShellInfluxdbQueryEditor);
                ShellInfluxdbQueryEditor queryEditor = (ShellInfluxdbQueryEditor) editor;
                assertEquals(DBDialect.INFLUXDB, queryEditor.getDialect());
                assertFalse(queryEditor.getTextTrim().isEmpty());
                // 通过真实查询页 run 动作执行 InfluxQL，结果应渲染为结果页签
                Method run = ShellDBQueryMainTabController.class.getDeclaredMethod("run");
                run.setAccessible(true);
                run.invoke(controller);
                return null;
            });

            await("查询结果页签渲染", () -> {
                ShellDBQueryMainTab queryTab = queryTabRef.get();
                if (queryTab == null) {
                    return false;
                }
                Object resultTabPane = getFieldQuietly(queryTab.controller(), "resultTabPane");
                if (!(resultTabPane instanceof TabPane pane)) {
                    return false;
                }
                return pane.getTabs().stream().anyMatch(tab -> "resultTab".equals(tab.getId()));
            }, 15000);

            runOnFx(() -> {
                ShellDBQueryMainTab queryTab = queryTabRef.get();
                TabPane resultTabPane = (TabPane) getField(queryTab.controller(), "resultTabPane");
                Tab resultTab = resultTabPane.getTabs().stream()
                        .filter(tab -> "resultTab".equals(tab.getId())).findFirst().orElseThrow();
                assertNotNull("查询结果页应带有结果对象", resultTab.getProperties().get("result"));
                assertEquals(2, queryTab.target().executeSingleSql(
                        "SELECT * FROM \"" + TABLE + "\" ORDER BY time ASC").getRecords().size());
                return null;
            });

            // 打开 measurement 记录标签页，验证真实 FXML 记录页加载
            runOnFx(() -> {
                paneRef.get().openTableRecord(dbItemRef.get(), TABLE);
                return null;
            });

            await("记录标签页加载", () -> {
                for (Tab tab : paneRef.get().getTabs()) {
                    if (tab instanceof ShellDBRecordTab recordTab && recordTab.target() != null
                            && recordTab.controller() != null
                            && getFieldQuietly(recordTab.controller(), "pageData") != null) {
                        return true;
                    }
                }
                return false;
            }, 15000);

            runOnFx(() -> {
                ShellDBRecordTab recordTab = null;
                for (Tab tab : paneRef.get().getTabs()) {
                    if (tab instanceof ShellDBRecordTab candidate) {
                        recordTab = candidate;
                        break;
                    }
                }
                assertNotNull("应创建记录标签页", recordTab);
                assertEquals(TABLE, recordTab.target().objectName());
                assertEquals(DBDialect.INFLUXDB, recordTab.target().getDialect());
                ShellDBRecordTabController controller = recordTab.controller();
                List<? extends DBColumn> columns = (List<? extends DBColumn>) getField(controller, "columns");
                assertEquals("记录页应绑定 measurement 的 time/tag/field 列", 5, columns.size());
                Object pageData = getField(controller, "pageData");
                assertNotNull("记录页应加载真实分页数据", pageData);
                return null;
            });

            // 统一表设计页：已有 measurement 与新增表均能打开，保留字段/预览页签，保存时才由客户端提示不支持
            runOnFx(() -> {
                paneRef.get().openTableDesign(TABLE, dbItemRef.get());
                return null;
            });

            await("measurement 表设计页签加载", () -> {
                ShellDBTableDesignTab designTab = findDesignTab(paneRef.get(), TABLE);
                if (designTab == null || designTab.controller() == null) {
                    return false;
                }
                Object initialized = getFieldQuietly(designTab.controller(), "initialized");
                DBStatusTableView<?> columnTable = (DBStatusTableView<?>) getFieldQuietly(designTab.controller(), "columnTable");
                return Boolean.TRUE.equals(initialized) && columnTable != null && !columnTable.getItems().isEmpty();
            }, 15000);

            runOnFx(() -> {
                ShellDBTableDesignTab designTab = findDesignTab(paneRef.get(), TABLE);
                assertNotNull("应成功打开已有 measurement 的统一表设计页", designTab);
                ShellDBTableDesignTabController controller = designTab.controller();
                DBStatusTableView<?> columnTable = (DBStatusTableView<?>) getField(controller, "columnTable");
                assertEquals("表设计页应加载 measurement 的字段集合", 5, columnTable.getItems().size());
                RichTabPane designTabs = (RichTabPane) getField(controller, "tabPane");
                assertEquals("仅保留字段与预览页签，隐藏索引/外键/触发器/检查/选项/注释页签",
                        2, designTabs.getTabs().size());
                ShellDBEditor preview = (ShellDBEditor) getField(controller, "preview");
                assertTrue("预览应提示不支持表设计 DDL: " + textOf(preview),
                        textOf(preview).contains("InfluxDB does not support table design"));
                // 保存链路已存在提示：校验通过后由客户端 ALTER TABLE 抛出不支持提示
                Method validate = ShellDBTableDesignTabController.class.getDeclaredMethod("validate");
                validate.setAccessible(true);
                assertEquals(Boolean.TRUE, validate.invoke(controller));
                Method alertParam = ShellDBTableDesignTabController.class.getDeclaredMethod("alertParam");
                alertParam.setAccessible(true);
                DBTableAlertParam<?> param = (DBTableAlertParam<?>) alertParam.invoke(controller);
                Exception save = assertThrows(Exception.class, () -> designTab.target().alterTableDesign(TABLE, param));
                assertTrue("已有表设计保存应提示不支持改表: " + save.getMessage(),
                        save.getMessage() != null && save.getMessage().contains("ALTER TABLE"));
                return null;
            });

            runOnFx(() -> {
                paneRef.get().openTableDesign(null, dbItemRef.get());
                return null;
            });

            await("新增表设计页签加载", () -> {
                ShellDBTableDesignTab designTab = findDesignTab(paneRef.get(), null);
                if (designTab == null || designTab.controller() == null) {
                    return false;
                }
                return Boolean.TRUE.equals(getFieldQuietly(designTab.controller(), "initialized"));
            }, 15000);

            runOnFx(() -> {
                ShellDBTableDesignTab designTab = findDesignTab(paneRef.get(), null);
                assertNotNull("应成功打开新增表的统一表设计页", designTab);
                ShellDBTableDesignTabController controller = designTab.controller();
                DBStatusTableView<?> columnTable = (DBStatusTableView<?>) getField(controller, "columnTable");
                assertTrue("新增表设计页初始字段为空", columnTable.getItems().isEmpty());
                RichTabPane designTabs = (RichTabPane) getField(controller, "tabPane");
                assertEquals("新增表设计页仅保留字段与预览页签", 2, designTabs.getTabs().size());
                // 新增表设计保存时由客户端 CREATE TABLE 抛出不支持提示
                Method validate = ShellDBTableDesignTabController.class.getDeclaredMethod("validate");
                validate.setAccessible(true);
                assertEquals(Boolean.TRUE, validate.invoke(controller));
                Method createParam = ShellDBTableDesignTabController.class.getDeclaredMethod("createParam");
                createParam.setAccessible(true);
                DBTableCreateParam<?> param = (DBTableCreateParam<?>) createParam.invoke(controller);
                Exception save = assertThrows(Exception.class, () -> designTab.target().createTableDesign(param));
                assertTrue("新增表设计保存应提示不支持建表: " + save.getMessage(),
                        save.getMessage() != null && save.getMessage().contains("CREATE TABLE"));
                return null;
            });

            // 打开终端标签页，验证终端面板类型与客户端绑定
            runOnFx(() -> {
                paneRef.get().openTerminal(dbItemRef.get());
                return null;
            });

            await("终端标签页创建", () -> {
                for (Tab tab : paneRef.get().getTabs()) {
                    if (tab instanceof ShellDBTerminalTab terminalTab && terminalTab.target() != null) {
                        return true;
                    }
                }
                return false;
            }, 10000);

            runOnFx(() -> {
                ShellDBTerminalTab terminalTab = null;
                for (Tab tab : paneRef.get().getTabs()) {
                    if (tab instanceof ShellDBTerminalTab candidate) {
                        terminalTab = candidate;
                        break;
                    }
                }
                assertNotNull("应创建终端标签页", terminalTab);
                assertEquals(DBDialect.INFLUXDB, terminalTab.target().getDialect());
                assertEquals(DATABASE, terminalTab.target().scope());
                ShellDBTerminalTabController controller = terminalTab.controller();
                Object terminal = getField(controller, "terminal");
                assertTrue(terminal instanceof ShellInfluxdbTerminalPane);
                ShellInfluxdbTerminalPane terminalPane = (ShellInfluxdbTerminalPane) terminal;
                assertSame(client, terminalPane.getClient());
                assertSame(client, terminalTab.client());
                assertFalse(terminalPane.isClosed());
                return null;
            });
        } finally {
            Stage stage = stageRef.get();
            if (stage != null) {
                runOnFx(() -> {
                    stage.close();
                    return null;
                });
            }
        }
    }

    private static ShellDBTableDesignTab findDesignTab(ShellInfluxdbTabPane tabPane, String tableName) {
        for (Tab tab : tabPane.getTabs()) {
            if (tab instanceof ShellDBTableDesignTab designTab) {
                String current = designTab.controller() == null ? null : designTab.tableName();
                if (tableName == null ? current == null : tableName.equals(current)) {
                    return designTab;
                }
            }
        }
        return null;
    }

    private static Object getField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static Object getFieldQuietly(Object target, String name) {
        try {
            return getField(target, name);
        } catch (Exception ex) {
            return null;
        }
    }

    private static String textOf(Object label) throws Exception {
        Method method = label.getClass().getMethod("getText");
        Object value = method.invoke(label);
        return value == null ? "" : value.toString();
    }

    private static void await(String what, BooleanSupplier condition, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(runOnFx(condition::getAsBoolean))) {
                return;
            }
            Thread.sleep(80);
        }
        throw new AssertionError("等待超时: " + what);
    }

    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1500);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private static String property(String key, String env, String defaultValue) {
        String value = System.getProperty(key);
        if (value == null || value.isBlank()) {
            value = System.getenv(env);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
