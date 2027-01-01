package cn.oyzh.easyshell.ui.dragonfly;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.dragonfly.ShellDragonflyServerItem;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyKeyType;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.nosql.NoSqlSupport;
import cn.oyzh.easyshell.tabs.dragonfly.ShellDragonflyTabPane;
import cn.oyzh.easyshell.tabs.dragonfly.key.ShellDragonflyKeyTab;
import cn.oyzh.easyshell.tabs.dragonfly.query.ShellDragonflyQueryTab;
import cn.oyzh.easyshell.tabs.dragonfly.subscribe.ShellDragonflySubscribeTab;
import cn.oyzh.easyshell.tabs.dragonfly.server.ShellDragonflyClientInfoTabController;
import cn.oyzh.easyshell.tabs.dragonfly.server.ShellDragonflyServerTab;
import cn.oyzh.easyshell.tabs.dragonfly.server.ShellDragonflyServerTabController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.easyshell.tabs.dragonfly.terminal.ShellDragonflyTerminalTab;
import cn.oyzh.easyshell.trees.dragonfly.ShellDragonflyTreeView;
import cn.oyzh.easyshell.trees.dragonfly.database.ShellDragonflyDatabaseTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyKeysTreeItem;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.lang.reflect.Field;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import redis.clients.jedis.params.XAddParams;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Dragonfly 真实 JavaFX 界面集成矩阵：真实 Stage + ShellDragonflyTreeView + ShellDragonflyTabPane，
 * 覆盖树节点加载、多数据库节点、键扫描、各类键节点类型/元数据容错、键标签页、终端标签页、服务页签与主页签。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyGuiIntegrationTest {

    private static final String ID = "dragonfly-gui";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "live-tree-databases", "live-tree-keys-and-types", "live-tabs-home-key-button"
    };

    private static String host;

    private static String user;

    private static String password;

    private static boolean available;

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        host = System.getProperty("dragonfly.host", "127.0.0.1:16381");
        user = System.getProperty("dragonfly.user", "default");
        password = System.getProperty("dragonfly.password", "123456");
        available = NoSqlSupport.reachable(host);
        if (!available) {
            for (String scenario : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, scenario, "Dragonfly 端点不可达: " + host);
            }
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("Dragonfly GUI 集成矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellDragonflyClient open() {
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-dragonfly-gui");
        connect.setType(ShellPrototype.DRAGONFLY);
        connect.setHost(host);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(5);
        connect.setReadonly(false);
        ShellDragonflyClient client = new ShellDragonflyClient(connect);
        client.startDatabase(0);
        return client;
    }

    private static void await(String what, Supplier<Boolean> condition, long timeoutMs) throws Exception {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (Boolean.TRUE.equals(runOnFx(condition::get))) {
                return;
            }
            Thread.sleep(80);
        }
        throw new AssertionError("等待超时: " + what);
    }

    @Test
    public void liveTreeDatabases() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<ShellDragonflyTreeView> viewRef = new AtomicReference<>();
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "live-tree-databases",
                    "真实 Stage 加载 Dragonfly 树：16 个数据库节点、订阅节点、服务节点", () -> {
                        runOnFx(() -> {
                            ShellDragonflyTabPane tabPane = new ShellDragonflyTabPane();
                            tabPane.setClient(client);
                            ShellDragonflyTreeView view = new ShellDragonflyTreeView();
                            view.setTabPane(tabPane);
                            view.setClient(client);
                            VBox box = new VBox(view, tabPane);
                            Stage stage = new Stage();
                            stage.setX(80);
                            stage.setY(80);
                            stage.setAlwaysOnTop(true);
                            stage.setScene(new Scene(box, 900, 620));
                            stage.show();
                            view.loadItems();
                            view.root().expend();
                            stageRef.set(stage);
                            viewRef.set(view);
                            return null;
                        });
                        await("数据库节点加载", () -> {
                            ShellDragonflyTreeView view = viewRef.get();
                            return view.root() != null && !view.dbItems().isEmpty();
                        }, 8000);
                        assertEquals("应加载 16 个数据库节点", 16, viewRef.get().dbItems().size());
                        ShellDragonflyDatabaseTreeItem db0 = viewRef.get().dbItems().getFirst();
                        assertEquals(0, (int) db0.dbIndex());
                        assertNotNull("主页签应随 TabPane 初始化", runOnFx(() -> {
                            ShellDragonflyTabPane pane = (ShellDragonflyTabPane) viewRef.get().getTabPane();
                            pane.initHomeTab();
                            return pane.getHomeTab();
                        }));
                    });
        } finally {
            if (stageRef.get() != null) {
                runOnFx(() -> {
                    stageRef.get().close();
                    return null;
                });
            }
            client.close();
        }
    }

    @Test
    public void liveTreeKeysAndTypes() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String prefix = "qa:gui:" + UUID.randomUUID() + ":";
        String sk = prefix + "string";
        String hk = prefix + "hash";
        String lk = prefix + "list";
        String setk = prefix + "set";
        String zk = prefix + "zset";
        String stk = prefix + "stream";
        String jk = prefix + "json";
        String bk = prefix + "bits";
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<ShellDragonflyTreeView> viewRef = new AtomicReference<>();
        try {
            client.set(0, sk, "hello-gui");
            client.hset(0, hk, Map.of("f", "v"));
            client.lpush(0, lk, "b", "a");
            client.sadd(0, setk, "m1", "m2");
            client.zadd(0, zk, Map.of("low", -1D, "high", 2D));
            client.xadd(0, stk, Map.of("f", "v"), new XAddParams());
            client.jsonSet(0, jk, "{\"a\":1}");
            client.setbit(0, bk, 3, true);
            NoSqlSupport.checkThrows(ID, MATRIX, "live-tree-keys-and-types",
                    "展开 db0 后扫描真实键并映射到 string/hash/list/set/zset/stream/json/bitmap 节点，" +
                            "OBJECT/MEMORY 缺失时内存信息降级 N/A", () -> {
                        runOnFx(() -> {
                            ShellDragonflyTabPane tabPane = new ShellDragonflyTabPane();
                            tabPane.setClient(client);
                            ShellDragonflyTreeView view = new ShellDragonflyTreeView();
                            view.setTabPane(tabPane);
                            view.setClient(client);
                            VBox box = new VBox(view, tabPane);
                            Stage stage = new Stage();
                            stage.setX(60);
                            stage.setY(60);
                            stage.setAlwaysOnTop(true);
                            stage.setScene(new Scene(box, 1000, 680));
                            stage.show();
                            view.loadItems();
                            view.root().expend();
                            stageRef.set(stage);
                            viewRef.set(view);
                            return null;
                        });
                        await("数据库节点加载", () -> viewRef.get().root() != null
                                && !viewRef.get().dbItems().isEmpty(), 8000);
                        ShellDragonflyDatabaseTreeItem db0 = viewRef.get().dbItems().getFirst();
                        runOnFx(() -> {
                            db0.setExpanded(true);
                            return null;
                        });
                        await("键列表节点出现", () -> db0.getKeysChild() != null, 5000);
                        runOnFx(() -> {
                            ShellDragonflyKeysTreeItem keysItem = db0.getKeysChild();
                            keysItem.setExpanded(true);
                            return null;
                        });
                        await("键节点扫描", () -> {
                            ShellDragonflyKeysTreeItem keysItem = db0.getKeysChild();
                            return keysItem != null && keysItem.keyChildren().stream()
                                    .anyMatch(item -> (prefix + "string").equals(item.key()));
                        }, 10000);
                        runOnFx(() -> {
                            ShellDragonflyKeysTreeItem keysItem = db0.getKeysChild();
                            List<ShellDragonflyKeyTreeItem> children = keysItem.keyChildren();
                            ShellDragonflyKeyTreeItem stringItem = find(children, sk);
                            ShellDragonflyKeyTreeItem hashItem = find(children, hk);
                            ShellDragonflyKeyTreeItem listItem = find(children, lk);
                            ShellDragonflyKeyTreeItem setItem = find(children, setk);
                            ShellDragonflyKeyTreeItem zsetItem = find(children, zk);
                            ShellDragonflyKeyTreeItem streamItem = find(children, stk);
                            ShellDragonflyKeyTreeItem jsonItem = find(children, jk);
                            ShellDragonflyKeyTreeItem bitmapItem = find(children, bk);
                            assertNotNull("缺少 string 键节点", stringItem);
                            assertNotNull("缺少 hash 键节点", hashItem);
                            assertNotNull("缺少 list 键节点", listItem);
                            assertNotNull("缺少 set 键节点", setItem);
                            assertNotNull("缺少 zset 键节点", zsetItem);
                            assertNotNull("缺少 stream 键节点", streamItem);
                            assertNotNull("缺少 json 键节点", jsonItem);
                            assertNotNull("缺少 bitmap 键节点", bitmapItem);
                            assertEquals(ShellDragonflyKeyType.STRING, stringItem.type());
                            assertEquals(ShellDragonflyKeyType.HASH, hashItem.type());
                            assertEquals(ShellDragonflyKeyType.LIST, listItem.type());
                            assertEquals(ShellDragonflyKeyType.SET, setItem.type());
                            assertEquals(ShellDragonflyKeyType.ZSET, zsetItem.type());
                            assertEquals(ShellDragonflyKeyType.STREAM, streamItem.type());
                            assertEquals(ShellDragonflyKeyType.JSON, jsonItem.type());
                            assertEquals(ShellDragonflyKeyType.STRING, bitmapItem.type());
                            stringItem.flushMemoryUsage();
                            assertEquals("Dragonfly 不支持 MEMORY USAGE，应降级为 N/A", "N/A", stringItem.memoryUsageInfo());
                            return null;
                        });
                    });
        } finally {
            client.del(0, sk, hk, lk, setk, zk, stk, jk, bk);
            if (stageRef.get() != null) {
                runOnFx(() -> {
                    stageRef.get().close();
                    return null;
                });
            }
            client.close();
        }
    }

    @Test
    public void liveTabsHomeKeyButton() throws Throwable {
        if (!available) {
            return;
        }
        ShellDragonflyClient client = open();
        String prefix = "qa:gui:" + UUID.randomUUID() + ":";
        String sk = prefix + "string";
        String hk = prefix + "hash";
        AtomicReference<Stage> stageRef = new AtomicReference<>();
        AtomicReference<ShellDragonflyTreeView> viewRef = new AtomicReference<>();
        AtomicReference<ShellDragonflyTabPane> paneRef = new AtomicReference<>();
        try {
            client.set(0, sk, "tab-value");
            client.hset(0, hk, Map.of("f1", "v1", "f2", "v2"));
            NoSqlSupport.checkThrows(ID, MATRIX, "live-tabs-home-key-button",
                    "主页签初始化、打开 string/hash 键标签页、打开服务页签与终端页签", () -> {
                        runOnFx(() -> {
                            ShellDragonflyTabPane tabPane = new ShellDragonflyTabPane();
                            tabPane.setClient(client);
                            ShellDragonflyTreeView view = new ShellDragonflyTreeView();
                            view.setTabPane(tabPane);
                            view.setClient(client);
                            VBox box = new VBox(view, tabPane);
                            Stage stage = new Stage();
                            stage.setX(70);
                            stage.setY(70);
                            stage.setAlwaysOnTop(true);
                            stage.setScene(new Scene(box, 1000, 680));
                            stage.show();
                            view.loadItems();
                            view.root().expend();
                            paneRef.set(tabPane);
                            stageRef.set(stage);
                            viewRef.set(view);
                            return null;
                        });
                        await("数据库节点加载", () -> viewRef.get().root() != null
                                && !viewRef.get().dbItems().isEmpty(), 8000);
                        ShellDragonflyDatabaseTreeItem db0 = viewRef.get().dbItems().getFirst();
                        runOnFx(() -> {
                            db0.setExpanded(true);
                            return null;
                        });
                        await("键列表节点出现", () -> db0.getKeysChild() != null, 5000);
                        runOnFx(() -> {
                            ShellDragonflyKeysTreeItem keysItem = db0.getKeysChild();
                            keysItem.setExpanded(true);
                            return null;
                        });
                        await("键节点扫描", () -> {
                            ShellDragonflyKeysTreeItem keysItem = db0.getKeysChild();
                            return keysItem != null && keysItem.keyChildren().stream()
                                    .anyMatch(item -> sk.equals(item.key()));
                        }, 10000);
                        runOnFx(() -> {
                            ShellDragonflyTabPane pane = paneRef.get();
                            pane.initHomeTab();
                            assertNotNull("主页签应存在", pane.getHomeTab());
                            ShellDragonflyKeysTreeItem keysItem = db0.getKeysChild();
                            ShellDragonflyKeyTreeItem stringItem = find(keysItem.keyChildren(), sk);
                            ShellDragonflyKeyTreeItem hashItem = find(keysItem.keyChildren(), hk);
                            pane.openKey(stringItem);
                            pane.openKey(hashItem);
                            pane.openTerminal(db0);
                            pane.openServer();
                            pane.openNewQuery(db0);
                            pane.openSubscribe();
                            return null;
                        });
                        await("键/终端/服务/查询/订阅标签页打开", () -> {
                            ShellDragonflyTabPane pane = paneRef.get();
                            long keyTabs = pane.getTabs().stream().filter(t -> t instanceof ShellDragonflyKeyTab).count();
                            long terminalTabs = pane.getTabs().stream().filter(t -> t instanceof ShellDragonflyTerminalTab).count();
                            long serverTabs = pane.getTabs().stream().filter(t -> t instanceof ShellDragonflyServerTab).count();
                            long queryTabs = pane.getTabs().stream().filter(t -> t instanceof ShellDragonflyQueryTab).count();
                            long subscribeTabs = pane.getTabs().stream().filter(t -> t instanceof ShellDragonflySubscribeTab).count();
                            return keyTabs == 2 && terminalTabs == 1 && serverTabs == 1 && queryTabs == 1 && subscribeTabs == 1;
                        }, 10000);
                        await("服务页子控制器与数据渲染", () -> serverTabReady(paneRef.get()), 10000);
                        runOnFx(() -> {
                            ShellDragonflyTabPane pane = paneRef.get();
                            List<Tab> tabs = pane.getTabs();
                            boolean stringOpened = false;
                            boolean hashOpened = false;
                            for (Tab tab : tabs) {
                                if (tab instanceof ShellDragonflyKeyTab keyTab) {
                                    if (sk.equals(keyTab.key())) {
                                        stringOpened = true;
                                        assertEquals(0, keyTab.dbIndex());
                                        assertNotNull("string 键标签应有节点", keyTab.item());
                                        assertEquals(ShellDragonflyKeyType.STRING, keyTab.item().type());
                                    } else if (hk.equals(keyTab.key())) {
                                        hashOpened = true;
                                        assertEquals(ShellDragonflyKeyType.HASH, keyTab.item().type());
                                    }
                                }
                            }
                            assertTrue("string 键标签页应打开", stringOpened);
                            assertTrue("hash 键标签页应打开", hashOpened);
                            return null;
                        });
                    });
        } finally {
            client.del(0, sk, hk);
            if (stageRef.get() != null) {
                runOnFx(() -> {
                    stageRef.get().close();
                    return null;
                });
            }
            client.close();
        }
    }

    @SuppressWarnings("unchecked")
    private static boolean serverTabReady(ShellDragonflyTabPane pane) {
        try {
            ShellDragonflyServerTab serverTab = pane.getTabs().stream()
                    .filter(t -> t instanceof ShellDragonflyServerTab)
                    .map(t -> (ShellDragonflyServerTab) t).findFirst().orElse(null);
            if (serverTab == null || serverTab.controller() == null) {
                return false;
            }
            ShellDragonflyServerTabController controller = serverTab.controller();
            if (controller.getSubControllers() == null || controller.getSubControllers().size() != 5) {
                return false;
            }
            Field propTableField = ShellDragonflyServerTabController.class.getDeclaredField("propTable");
            propTableField.setAccessible(true);
            FXTableView<ShellDragonflyServerItem> propTable =
                    (FXTableView<ShellDragonflyServerItem>) propTableField.get(controller);
            if (propTable == null || propTable.getItems().isEmpty()) {
                return false;
            }
            ShellDragonflyServerItem serverItem = propTable.getItems().getFirst();
            if (serverItem.getServerVersion() == null || !serverItem.getServerVersion().startsWith("df-v")) {
                return false;
            }
            ShellDragonflyClientInfoTabController clientInfoController = controller.getSubControllers().stream()
                    .filter(c -> c instanceof ShellDragonflyClientInfoTabController)
                    .map(c -> (ShellDragonflyClientInfoTabController) c).findFirst().orElse(null);
            if (clientInfoController == null) {
                return false;
            }
            Field listTableField = ShellDragonflyClientInfoTabController.class.getDeclaredField("listTable");
            listTableField.setAccessible(true);
            FXTableView<?> listTable = (FXTableView<?>) listTableField.get(clientInfoController);
            return listTable != null && !listTable.getItems().isEmpty();
        } catch (ReflectiveOperationException ex) {
            return false;
        }
    }

    private static ShellDragonflyKeyTreeItem find(List<ShellDragonflyKeyTreeItem> items, String key) {
        for (ShellDragonflyKeyTreeItem item : items) {
            if (key.equals(item.key())) {
                return item;
            }
        }
        return null;
    }
}
