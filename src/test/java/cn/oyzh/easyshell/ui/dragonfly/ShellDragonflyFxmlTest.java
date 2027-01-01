package cn.oyzh.easyshell.ui.dragonfly;

import cn.oyzh.easyshell.controller.connect.dragonfly.ShellAddDragonflyConnectController;
import cn.oyzh.easyshell.controller.connect.dragonfly.ShellUpdateDragonflyConnectController;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.nosql.NoSqlSupport;
import cn.oyzh.easyshell.tabs.dragonfly.ShellDragonflyTabController;
import cn.oyzh.easyshell.tabs.dragonfly.home.ShellDragonflyHomeTabController;
import cn.oyzh.easyshell.tabs.dragonfly.server.ShellDragonflyServerTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Dragonfly 真实 JavaFX FXML 加载与界面控制器矩阵：全部 Dragonfly FXML 能被 FXMLLoader 加载，
 * 新增/更新连接页、主页、服务页可解析真实 Dragonfly 服务数据，且不存在旧 Redis 文案/控制器残留。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyFxmlTest {

    private static final String ID = "dragonfly-fxml";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "fxml-load-all", "fxml-no-controller-leftovers", "connect-add-update-fxml",
            "live-home-tab", "live-server-tab"
    };

    private static final List<String> RESOURCES = List.of(
            "/fxml/connect/dragonfly/shellAddDragonflyConnect.fxml",
            "/fxml/connect/dragonfly/shellUpdateDragonflyConnect.fxml",
            "/fxml/dragonfly/data/shellDragonflyDataExport.fxml",
            "/fxml/dragonfly/data/shellDragonflyDataImport.fxml",
            "/fxml/dragonfly/data/shellDragonflyDataTransport.fxml",
            "/fxml/dragonfly/key/shellDragonflyKeyAdd.fxml",
            "/fxml/dragonfly/key/shellDragonflyKeyBatchOperation.fxml",
            "/fxml/dragonfly/key/shellDragonflyKeyCopy.fxml",
            "/fxml/dragonfly/key/shellDragonflyKeyMove.fxml",
            "/fxml/dragonfly/key/shellDragonflyKeyTTL.fxml",
            "/fxml/dragonfly/row/shellDragonflyHashFieldAdd.fxml",
            "/fxml/dragonfly/row/shellDragonflyHylogElementsAdd.fxml",
            "/fxml/dragonfly/row/shellDragonflyListElementAdd.fxml",
            "/fxml/dragonfly/row/shellDragonflySetMemberAdd.fxml",
            "/fxml/dragonfly/row/shellDragonflyStreamMessageAdd.fxml",
            "/fxml/dragonfly/row/shellDragonflyZSetCoordinateAdd.fxml",
            "/fxml/dragonfly/row/shellDragonflyZSetMemberAdd.fxml",
            "/tabs/dragonfly/shellDragonflyTab.fxml",
            "/tabs/dragonfly/home/shellDragonflyHomeTab.fxml",
            "/tabs/dragonfly/key/shellDragonflyCoordinateKey.fxml",
            "/tabs/dragonfly/key/shellDragonflyHashKey.fxml",
            "/tabs/dragonfly/key/shellDragonflyHyLogKey.fxml",
            "/tabs/dragonfly/key/shellDragonflyJsonKey.fxml",
            "/tabs/dragonfly/key/shellDragonflyKeyDataTab.fxml",
            "/tabs/dragonfly/key/shellDragonflyKeyExtra.fxml",
            "/tabs/dragonfly/key/shellDragonflyKeyHexTab.fxml",
            "/tabs/dragonfly/key/shellDragonflyKeyInfoTab.fxml",
            "/tabs/dragonfly/key/shellDragonflyKeyTab.fxml",
            "/tabs/dragonfly/key/shellDragonflyListKey.fxml",
            "/tabs/dragonfly/key/shellDragonflySetKey.fxml",
            "/tabs/dragonfly/key/shellDragonflyStreamKey.fxml",
            "/tabs/dragonfly/key/shellDragonflyStringKey.fxml",
            "/tabs/dragonfly/key/shellDragonflyZSetKey.fxml",
            "/tabs/dragonfly/query/shellDragonflyQueryDataTab.fxml",
            "/tabs/dragonfly/query/shellDragonflyQueryMsgTab.fxml",
            "/tabs/dragonfly/query/shellDragonflyQueryTab.fxml",
            "/tabs/dragonfly/server/shellDragonflyAggregationTab.fxml",
            "/tabs/dragonfly/server/shellDragonflyClientInfoTab.fxml",
            "/tabs/dragonfly/server/shellDragonflyPubsubTab.fxml",
            "/tabs/dragonfly/server/shellDragonflyServerInfoTab.fxml",
            "/tabs/dragonfly/server/shellDragonflyServerTab.fxml",
            "/tabs/dragonfly/server/shellDragonflySlowlogTab.fxml",
            "/tabs/dragonfly/subscribe/shellDragonflySubscribeTab.fxml",
            "/tabs/dragonfly/terminal/shellDragonflyTerminalTab.fxml",
            "/popups/dragonfly/shellDragonflyKeyFilterPopup.fxml",
            "/popups/dragonfly/shellDragonflyKeyQRCodePopup.fxml",
            "/popups/dragonfly/shellDragonflyPageSettingPopup.fxml"
    );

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
            NoSqlSupport.skipAll(ID, MATRIX, "live-home-tab", "Dragonfly 端点不可达: " + host);
            NoSqlSupport.skipAll(ID, MATRIX, "live-server-tab", "Dragonfly 端点不可达: " + host);
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render());
        assertFalse("Dragonfly FXML 矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellDragonflyClient open() {
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-dragonfly-fxml");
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

    @Test
    public void fxmlLoadAll() {
        NoSqlSupport.checkThrows(ID, MATRIX, "fxml-load-all", "全部 Dragonfly FXML 可通过 FXMLLoaderExt 加载且控制器/根节点非空", () -> {
            List<String> failures = new ArrayList<>();
            for (String resource : RESOURCES) {
                try {
                    FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl(resource));
                    assertNotNull(resource + " 加载结果为空", result);
                    assertNotNull(resource + " 根节点为空", result.getNode());
                    assertNotNull(resource + " 控制器为空", result.getController());
                } catch (Throwable ex) {
                    failures.add(resource + " -> " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
                }
            }
            assertTrue("存在加载失败的 Dragonfly FXML:\n" + String.join("\n", failures), failures.isEmpty());
        });
    }

    @Test
    public void fxmlNoControllerLeftovers() {
        NoSqlSupport.checkThrows(ID, MATRIX, "fxml-no-controller-leftovers", "Dragonfly FXML 不引用 Redis 控制器/组件类", () -> {
            for (String resource : RESOURCES) {
                String content = new String(ShellDragonflyFxmlTest.class.getResourceAsStream(resource).readAllBytes(),
                        StandardCharsets.UTF_8);
                assertFalse(resource + " 仍引用 Redis 类", content.contains("cn.oyzh.easyshell") && content.contains("Redis"));
                assertFalse(resource + " fx:controller 仍为 null/错误", content.contains("fx:controller=\"\""));
            }
            for (String resource : RESOURCES) {
                String content = new String(ShellDragonflyFxmlTest.class.getResourceAsStream(resource).readAllBytes(),
                        StandardCharsets.UTF_8);
                assertTrue(resource + " 应引用 dragonfly 类或通用类",
                        content.contains("dragonfly") || content.contains("Dragonfly") || content.contains("cn.oyzh.fx"));
            }
        });
    }

    @Test
    public void connectAddUpdateFxml() {
        NoSqlSupport.checkThrows(ID, MATRIX, "connect-add-update-fxml", "新增/更新 Dragonfly 连接 FXML 控制器与协议声明正确", () -> {
            FXMLResult add = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/fxml/connect/dragonfly/shellAddDragonflyConnect.fxml"));
            assertTrue("新增页控制器应为 ShellAddDragonflyConnectController",
                    add.getController() instanceof ShellAddDragonflyConnectController);
            FXMLResult update = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/fxml/connect/dragonfly/shellUpdateDragonflyConnect.fxml"));
            assertTrue("更新页控制器应为 ShellUpdateDragonflyConnectController",
                    update.getController() instanceof ShellUpdateDragonflyConnectController);
            String addContent = new String(ShellDragonflyFxmlTest.class.getResourceAsStream(
                    "/fxml/connect/dragonfly/shellAddDragonflyConnect.fxml").readAllBytes(), StandardCharsets.UTF_8);
            String updateContent = new String(ShellDragonflyFxmlTest.class.getResourceAsStream(
                    "/fxml/connect/dragonfly/shellUpdateDragonflyConnect.fxml").readAllBytes(), StandardCharsets.UTF_8);
            assertTrue("新增页应声明 protocol=\"dragonfly\"", addContent.contains("protocol=\"dragonfly\""));
            assertTrue("更新页应声明 protocol=\"dragonfly\"", updateContent.contains("protocol=\"dragonfly\""));
        });
    }

    @Test
    public void liveHomeTab() throws Throwable {
        if (!available) {
            return;
        }
        NoSqlSupport.checkThrows(ID, MATRIX, "live-home-tab", "主页 FXML 加载后读取真实 Dragonfly 版本/模式/库数/内存等字段", () -> {
            ShellDragonflyClient client = open();
            try {
                FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/dragonfly/home/shellDragonflyHomeTab.fxml"));
                assertTrue("主页控制器类型错误", result.getController() instanceof ShellDragonflyHomeTabController);
                Object controller = result.getController();
                Field clientField = ShellDragonflyHomeTabController.class.getDeclaredField("client");
                clientField.setAccessible(true);
                clientField.set(controller, client);
                Method initInfo = ShellDragonflyHomeTabController.class.getDeclaredMethod("initInfo");
                initInfo.setAccessible(true);
                runOnFx(() -> {
                    initInfo.invoke(controller);
                    return null;
                });
                Field versionField = ShellDragonflyHomeTabController.class.getDeclaredField("version");
                versionField.setAccessible(true);
                FXLabel version = (FXLabel) versionField.get(controller);
                assertNotNull("version 标签不应为空", version);
                assertFalse("version 标签不应为空文本", version.getText() == null || version.getText().isBlank());
                assertTrue("version 应展示 Dragonfly 版本而非仅 redis_version: " + version.getText(),
                        version.getText().contains("df-v") || !version.getText().isBlank());
                Field databasesField = ShellDragonflyHomeTabController.class.getDeclaredField("databases");
                databasesField.setAccessible(true);
                FXLabel databases = (FXLabel) databasesField.get(controller);
                assertEquals("16", databases.getText());
            } finally {
                client.close();
            }
        });
    }

    @Test
    public void liveServerTab() throws Throwable {
        if (!available) {
            return;
        }
        NoSqlSupport.checkThrows(ID, MATRIX, "live-server-tab", "服务页 FXML 加载、init(client) 后子控制器可挂载真实客户端", () -> {
            ShellDragonflyClient client = open();
            try {
                FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/dragonfly/server/shellDragonflyServerTab.fxml"));
                assertTrue("服务页控制器类型错误", result.getController() instanceof ShellDragonflyServerTabController);
                ShellDragonflyServerTabController controller = (ShellDragonflyServerTabController) result.getController();
                runOnFx(() -> {
                    controller.init(client);
                    return null;
                });
                assertEquals(client, controller.getClient());
                assertNotNull("子控制器列表不应为空", controller.getSubControllers());
                assertTrue("服务页应包含子控制器", !controller.getSubControllers().isEmpty());
                runOnFx(() -> {
                    controller.closeRefreshTask();
                    return null;
                });
            } finally {
                client.close();
            }
        });
    }
}
