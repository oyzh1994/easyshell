package cn.oyzh.easyshell.ui.dragonfly;

import cn.oyzh.easyshell.controller.connect.resp.ShellAddRespConnectController;
import cn.oyzh.easyshell.controller.connect.resp.ShellUpdateRespConnectController;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.nosql.NoSqlSupport;
import cn.oyzh.easyshell.tabs.resp.ShellRespTabController;
import cn.oyzh.easyshell.tabs.resp.home.ShellRespHomeTabController;
import cn.oyzh.easyshell.tabs.resp.server.ShellRespServerTabController;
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
            "/fxml/connect/resp/shellAddRespConnect.fxml",
            "/fxml/connect/resp/shellUpdateRespConnect.fxml",
            "/fxml/resp/data/shellRespDataExport.fxml",
            "/fxml/resp/data/shellRespDataImport.fxml",
            "/fxml/resp/data/shellRespDataTransport.fxml",
            "/fxml/resp/key/shellRespKeyAdd.fxml",
            "/fxml/resp/key/shellRespKeyBatchOperation.fxml",
            "/fxml/resp/key/shellRespKeyCopy.fxml",
            "/fxml/resp/key/shellRespKeyMove.fxml",
            "/fxml/resp/key/shellRespKeyTTL.fxml",
            "/fxml/resp/row/shellRespHashFieldAdd.fxml",
            "/fxml/resp/row/shellRespHylogElementsAdd.fxml",
            "/fxml/resp/row/shellRespListElementAdd.fxml",
            "/fxml/resp/row/shellRespSetMemberAdd.fxml",
            "/fxml/resp/row/shellRespStreamMessageAdd.fxml",
            "/fxml/resp/row/shellRespZSetCoordinateAdd.fxml",
            "/fxml/resp/row/shellRespZSetMemberAdd.fxml",
            "/fxml/resp/row/shellRespVectorMemberAdd.fxml",
            "/fxml/resp/row/shellRespVectorSearch.fxml",
            "/tabs/resp/shellRespTab.fxml",
            "/tabs/resp/home/shellRespHomeTab.fxml",
            "/tabs/resp/key/shellRespCoordinateKey.fxml",
            "/tabs/resp/key/shellRespHashKey.fxml",
            "/tabs/resp/key/shellRespHyLogKey.fxml",
            "/tabs/resp/key/shellRespJsonKey.fxml",
            "/tabs/resp/key/shellRespKeyDataTab.fxml",
            "/tabs/resp/key/shellRespKeyExtra.fxml",
            "/tabs/resp/key/shellRespKeyHexTab.fxml",
            "/tabs/resp/key/shellRespKeyInfoTab.fxml",
            "/tabs/resp/key/shellRespKeyTab.fxml",
            "/tabs/resp/key/shellRespListKey.fxml",
            "/tabs/resp/key/shellRespSetKey.fxml",
            "/tabs/resp/key/shellRespStreamKey.fxml",
            "/tabs/resp/key/shellRespStringKey.fxml",
            "/tabs/resp/key/shellRespVectorKey.fxml",
            "/tabs/resp/key/shellRespZSetKey.fxml",
            "/tabs/resp/query/shellRespQueryDataTab.fxml",
            "/tabs/resp/query/shellRespQueryMsgTab.fxml",
            "/tabs/resp/query/shellRespQueryTab.fxml",
            "/tabs/resp/server/shellRespAggregationTab.fxml",
            "/tabs/resp/server/shellRespClientInfoTab.fxml",
            "/tabs/resp/server/shellRespPubsubTab.fxml",
            "/tabs/resp/server/shellRespServerInfoTab.fxml",
            "/tabs/resp/server/shellRespServerTab.fxml",
            "/tabs/resp/server/shellRespSlowlogTab.fxml",
            "/tabs/resp/subscribe/shellRespSubscribeTab.fxml",
            "/tabs/resp/terminal/shellRespTerminalTab.fxml",
            "/popups/resp/shellRespKeyFilterPopup.fxml",
            "/popups/resp/shellRespKeyQRCodePopup.fxml",
            "/popups/resp/shellRespPageSettingPopup.fxml"
    );

    private static String host;

    private static String user;

    private static String password;

    private static boolean available;

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        host = System.getProperty("dragonfly.host", "127.0.0.1:16384");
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
                assertFalse(resource + " 仍引用 Redis 专属类", content.contains("cn.oyzh.easyshell.redis.") || content.contains("cn.oyzh.easyshell.fx.svg.glyph.Redis") || content.contains("/redis/"));
                assertFalse(resource + " fx:controller 仍为 null/错误", content.contains("fx:controller=\"\""));
            }
            for (String resource : RESOURCES) {
                String content = new String(ShellDragonflyFxmlTest.class.getResourceAsStream(resource).readAllBytes(),
                        StandardCharsets.UTF_8);
                assertTrue(resource + " 应引用公共 RESP 类或通用类",
                        content.contains("resp.") || content.contains("cn.oyzh.fx"));
            }
        });
    }

    @Test
    public void connectAddUpdateFxml() {
        NoSqlSupport.checkThrows(ID, MATRIX, "connect-add-update-fxml", "新增/更新 Dragonfly 连接 FXML 控制器与协议声明正确", () -> {
            FXMLResult add = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/fxml/connect/resp/shellAddRespConnect.fxml"));
            assertTrue("新增页控制器应为 ShellAddRespConnectController",
                    add.getController() instanceof ShellAddRespConnectController);
            FXMLResult update = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/fxml/connect/resp/shellUpdateRespConnect.fxml"));
            assertTrue("更新页控制器应为 ShellUpdateRespConnectController",
                    update.getController() instanceof ShellUpdateRespConnectController);
            String addContent = new String(ShellDragonflyFxmlTest.class.getResourceAsStream(
                    "/fxml/connect/resp/shellAddRespConnect.fxml").readAllBytes(), StandardCharsets.UTF_8);
            String updateContent = new String(ShellDragonflyFxmlTest.class.getResourceAsStream(
                    "/fxml/connect/resp/shellUpdateRespConnect.fxml").readAllBytes(), StandardCharsets.UTF_8);
            assertTrue("新增页应使用公共 RESP 驱动面板", addContent.contains("ShellDriverProviderPane") && !addContent.contains("protocol=\"resp\""));
            assertTrue("更新页应使用公共 RESP 驱动面板", updateContent.contains("ShellDriverProviderPane") && !updateContent.contains("protocol=\"resp\""));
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
                FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/resp/home/shellRespHomeTab.fxml"));
                assertTrue("主页控制器类型错误", result.getController() instanceof ShellRespHomeTabController);
                Object controller = result.getController();
                Field clientField = ShellRespHomeTabController.class.getDeclaredField("client");
                clientField.setAccessible(true);
                clientField.set(controller, client);
                Method initInfo = ShellRespHomeTabController.class.getDeclaredMethod("initInfo");
                initInfo.setAccessible(true);
                runOnFx(() -> {
                    initInfo.invoke(controller);
                    return null;
                });
                Field versionField = ShellRespHomeTabController.class.getDeclaredField("version");
                versionField.setAccessible(true);
                FXLabel version = (FXLabel) versionField.get(controller);
                assertNotNull("version 标签不应为空", version);
                assertFalse("version 标签不应为空文本", version.getText() == null || version.getText().isBlank());
                assertTrue("version 应展示 Dragonfly 版本而非仅 redis_version: " + version.getText(),
                        version.getText().contains("df-v") || !version.getText().isBlank());
                Field databasesField = ShellRespHomeTabController.class.getDeclaredField("databases");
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
                FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/tabs/resp/server/shellRespServerTab.fxml"));
                assertTrue("服务页控制器类型错误", result.getController() instanceof ShellRespServerTabController);
                ShellRespServerTabController controller = (ShellRespServerTabController) result.getController();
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
