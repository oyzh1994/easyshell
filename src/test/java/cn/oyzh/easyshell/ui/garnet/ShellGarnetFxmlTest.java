package cn.oyzh.easyshell.ui.garnet;

import cn.oyzh.easyshell.controller.connect.garnet.ShellAddGarnetConnectController;
import cn.oyzh.easyshell.controller.connect.garnet.ShellUpdateGarnetConnectController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.tabs.redis.home.ShellRedisHomeTab;
import cn.oyzh.easyshell.tabs.garnet.ShellGarnetTabController;
import cn.oyzh.easyshell.tabs.garnet.home.ShellGarnetHomeTab;
import cn.oyzh.easyshell.tabs.garnet.home.ShellGarnetHomeTabController;
import cn.oyzh.easyshell.tabs.garnet.key.ShellGarnetKeyDataController;
import cn.oyzh.easyshell.tabs.garnet.key.ShellGarnetKeyTabController;
import cn.oyzh.easyshell.tabs.garnet.query.ShellGarnetQueryDataTabController;
import cn.oyzh.easyshell.tabs.garnet.query.ShellGarnetQueryMsgTabController;
import cn.oyzh.easyshell.tabs.garnet.query.ShellGarnetQueryTabController;
import cn.oyzh.easyshell.tabs.garnet.server.ShellGarnetServerTabController;
import cn.oyzh.easyshell.tabs.garnet.terminal.ShellGarnetTerminalTabController;
import cn.oyzh.easyshell.tabs.valkey.home.ShellValkeyHomeTab;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.GarnetSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.RedisSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.ValkeySVGGlyph;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

/**
 * Garnet 界面 FXML 加载与真实 JavaFX 绑定测试。
 * <p>
 * 覆盖全部 Garnet 连接表单、主标签页、首页、键页、查询页、服务端页、终端页、弹窗表单与图标渲染；
 * 真实端点可达时进一步验证首页控制器能把 Garnet INFO/ROLE/CONFIG 结果显示到界面标签。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetFxmlTest {

    private static final String[] FXML_DIRS = {
            "/tabs/garnet", "/fxml/garnet", "/popups/garnet", "/fxml/connect/garnet"
    };

    // TODO(reflect): QA 测试需校验 FXMLLoader 私有 @FXML 字段注入与首页私有 controller 方法状态，
    //     这些成员不对外暴露 setter，只能通过反射读取；维护时若新增 FXML 字段仅需同步 verify 列表。
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                Platform.setImplicitExit(false);
                startup.countDown();
            });
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 所有 Garnet FXML 都应能加载，控制器非空，且每个 fx:id 都注入了非空值。
     *
     * @throws Throwable 异常
     */
    @Test
    public void allFxmlLoadWithInjectedIds() throws Throwable {
        Pattern idPattern = Pattern.compile("fx:id=\"([^\"]+)\"");
        List<String> resources = new ArrayList<>();
        for (String dir : FXML_DIRS) {
            URL url = ShellGarnetFxmlTest.class.getResource(dir);
            assertNotNull("缺少 FXML 目录: " + dir, url);
            Path root = Paths.get(url.toURI());
            try (Stream<Path> stream = Files.walk(root)) {
                stream.filter(p -> p.toString().endsWith(".fxml"))
                        .sorted()
                        .forEach(p -> {
                            String relative = root.relativize(p).toString().replace('\\', '/');
                            resources.add(dir + "/" + relative);
                        });
            }
        }
        assertEquals("应发现 47 个 Garnet FXML", 47, resources.size());
        for (String resource : resources) {
            FXMLResult result = loadFxml(resource);
            assertNotNull("FXML 应成功加载: " + resource, result.getNode());
            assertNotNull("控制器不应为空: " + resource, result.getController());
            String content = Files.readString(Paths.get(ShellGarnetFxmlTest.class.getResource(resource).toURI()),
                    StandardCharsets.UTF_8);
            // 注释掉的旧控件即使残留 fx:id 也不会被 FXMLLoader 注入，扫描前先剥离注释
            content = content.replaceAll("(?s)<!--.*?-->", "");
            Matcher matcher = idPattern.matcher(content);
            while (matcher.find()) {
                String id = matcher.group(1);
                Field field = findField(result.getController().getClass(), id);
                if (field == null) {
                    // fx:include 的 fx:id 对应字段可能命名为 <id>Controller（注入被包含 FXML 的控制器）
                    field = findField(result.getController().getClass(), id + "Controller");
                }
                if (field == null && hasMethod(result.getController().getClass(), id)) {
                    // fx:id 与 @FXML 事件处理方法同名时由 FXMLLoader 直接绑定处理函数，无字段可注入
                    continue;
                }
                assertNotNull("控制器 " + result.getController().getClass().getSimpleName()
                        + " 缺少 @FXML 字段: " + id + " (" + resource + ")", field);
                field.setAccessible(true);
                assertNotNull("FXML " + resource + " 未注入字段: " + field.getName(), field.get(result.getController()));
            }
        }
    }

    /**
     * 校验 Garnet 新建/编辑连接表单加载及代理、跳板共享面板注入。
     *
     * @throws Throwable 异常
     */
    @Test
    public void connectFormsLoad() throws Throwable {
        verify("/fxml/connect/garnet/shellAddGarnetConnect.fxml", ShellAddGarnetConnectController.class,
                "tabPane", "name", "hostIp", "hostPort", "userName", "password", "readonlyMode", "osType",
                "executeTimOut", "connectTimeOut", "remark", "sslTab", "enableSSL", "sslClientKey",
                "sslClientCrt", "sslClientPwd", "sslCaCrt", "proxyTab", "proxyPane", "jumpPane");
        verify("/fxml/connect/garnet/shellUpdateGarnetConnect.fxml", ShellUpdateGarnetConnectController.class,
                "tabPane", "name", "hostIp", "hostPort", "userName", "password", "readonlyMode", "osType",
                "executeTimOut", "connectTimeOut", "remark", "sslTab", "enableSSL", "sslClientKey",
                "sslClientCrt", "sslClientPwd", "sslCaCrt", "proxyTab", "proxyPane", "jumpPane");
    }

    /**
     * 校验 Garnet 主标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void mainTabLoads() throws Throwable {
        verify("/tabs/garnet/shellGarnetTab.fxml", ShellGarnetTabController.class,
                "root", "filterType", "filterKW", "treeView", "tabPane");
    }

    /**
     * 校验 Garnet 首页标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void homeTabLoads() throws Throwable {
        verify("/tabs/garnet/home/shellGarnetHomeTab.fxml", ShellGarnetHomeTabController.class,
                "version", "mode", "role", "databases", "keyCount", "usedMemory", "clients", "uptime", "commands");
    }

    /**
     * 校验 Garnet 服务端标签页与子页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void serverTabsLoad() throws Throwable {
        verify("/tabs/garnet/server/shellGarnetServerTab.fxml", ShellGarnetServerTabController.class,
                "propTable", "tabPane", "aggregationController", "serverInfoController", "slowlogController",
                "clientInfoController", "pubsubController", "pubsub", "slowlog", "clientInfo");
        verify("/tabs/garnet/server/shellGarnetAggregationTab.fxml", "clientChart", "memoryChart", "commandChart", "networkChart");
        verify("/tabs/garnet/server/shellGarnetServerInfoTab.fxml", "tabPane");
        verify("/tabs/garnet/server/shellGarnetSlowlogTab.fxml", "listTable");
        verify("/tabs/garnet/server/shellGarnetClientInfoTab.fxml", "listTable");
        verify("/tabs/garnet/server/shellGarnetPubsubTab.fxml", "listTable");
    }

    /**
     * 校验 Garnet 键标签页、数据类型页、附加与信息页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTabsLoad() throws Throwable {
        verify("/tabs/garnet/key/shellGarnetKeyTab.fxml", ShellGarnetKeyTabController.class,
                "keyDataController", "keyHexController", "keyInfoController");
        verify("/tabs/garnet/key/shellGarnetKeyDataTab.fxml", ShellGarnetKeyDataController.class,
                "dataRoot", "jsonKeyController", "stringKeyController", "hylogKeyController", "listKeyController",
                "hashKeyController", "setKeyController", "zsetKeyController", "streamKeyController",
                "coordinateKeyController", "keyExtraController");
        verify("/tabs/garnet/key/shellGarnetStringKey.fxml", "format", "saveNodeData", "dataUndo", "dataRedo",
                "binary", "filter", "nodeData");
        verify("/tabs/garnet/key/shellGarnetHashKey.fxml", "filter", "listTable", "hashField", "nodeData");
        verify("/tabs/garnet/key/shellGarnetListKey.fxml", "filter", "listTable", "nodeData");
        verify("/tabs/garnet/key/shellGarnetSetKey.fxml", "filter", "listTable", "nodeData");
        verify("/tabs/garnet/key/shellGarnetZSetKey.fxml", "reverseView", "filter", "listTable", "scoreVal", "nodeData");
        verify("/tabs/garnet/key/shellGarnetKeyExtra.fxml", "ttl", "memoryUsage", "loadTime");
        verify("/tabs/garnet/key/shellGarnetKeyHexTab.fxml", "hexRoot", "hexView", "statusLabel");
        verify("/tabs/garnet/key/shellGarnetKeyInfoTab.fxml", "infoRoot", "objectEncoding", "objectIdletime", "objectRefcount");
    }

    /**
     * 校验 Garnet 查询相关标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void queryTabsLoad() throws Throwable {
        verify("/tabs/garnet/query/shellGarnetQueryTab.fxml", ShellGarnetQueryTabController.class,
                "splitPane", "content", "resultTabPane");
        verify("/tabs/garnet/query/shellGarnetQueryDataTab.fxml", ShellGarnetQueryDataTabController.class, "dataTable");
        verify("/tabs/garnet/query/shellGarnetQueryMsgTab.fxml", ShellGarnetQueryMsgTabController.class, "msg");
    }

    /**
     * 校验 Garnet 终端标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void terminalTabLoads() throws Throwable {
        verify("/tabs/garnet/terminal/shellGarnetTerminalTab.fxml", ShellGarnetTerminalTabController.class, "terminal");
    }

    /**
     * 校验 Garnet 弹窗表单与关键业务表单加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void dialogFormsLoad() throws Throwable {
        verify("/fxml/garnet/key/shellGarnetKeyTTL.fxml", "ttl", "expirePreview");
        verify("/fxml/garnet/key/shellGarnetKeyAdd.fxml", "root", "type", "key", "ttlValue", "hashBox", "setBox",
                "listBox", "zSetBox");
        verify("/fxml/garnet/key/shellGarnetKeyMove.fxml", "key", "targetDB", "retainTTL", "submit");
        verify("/fxml/garnet/key/shellGarnetKeyCopy.fxml", "key", "targetDB", "replace", "submit");
        verify("/popups/garnet/shellGarnetKeyFilterPopup.fxml", "keyFilter");
        verify("/popups/garnet/shellGarnetPageSettingPopup.fxml", "limit");
    }

    /**
     * GarnetSVGGlyph 应可实例化，单色渲染有内容且不是实心块。
     *
     * @throws Throwable 异常
     */
    @Test
    public void glyphRendersAsOutlineNotSolidBlock() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        WritableImage image = new WritableImage(48, 48);
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                SVGGlyph glyph = new GarnetSVGGlyph();
                // 仅剥离主题样式背景，避免与其它 UI 测试同 JVM 时 .svg-glyph 背景色干扰像素统计
                glyph.setStyle("-fx-background-color: transparent;");
                glyph.setPrefSize(32, 32);
                glyph.setSizeStr("32,32");
                StackPane box = new StackPane(glyph);
                box.setStyle("-fx-background-color: transparent;");
                box.setPrefSize(48, 48);
                new Scene(box);
                box.applyCss();
                box.layout();
                SnapshotParameters params = new SnapshotParameters();
                params.setFill(Color.TRANSPARENT);
                box.snapshot(params, image);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("图标渲染超时", latch.await(10, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        PixelReader reader = image.getPixelReader();
        assertNotNull("应能读取快照像素", reader);
        int painted = 0;
        int total = 48 * 48;
        for (int y = 0; y < 48; y++) {
            for (int x = 0; x < 48; x++) {
                if (reader.getArgb(x, y) != 0) {
                    painted++;
                }
            }
        }
        assertTrue("图标应绘制出内容: painted=" + painted, painted > total * 0.03);
        assertTrue("图标不应是铺满的实心块: painted=" + painted, painted < total * 0.85);
    }

    /**
     * Redis/Garnet/Valkey 的协议品牌图标应统一使用 fx-plus protol 图标，页面与数据传输入口不得回退到本地图标类。
     *
     * @throws Throwable 异常
     */
    @Test
    public void protocolGlyphsUseFxPlus() throws Throwable {
        for (String resource : new String[]{"/fxml/redis/data/shellRedisDataTransport.fxml",
                "/fxml/garnet/data/shellGarnetDataTransport.fxml",
                "/fxml/valkey/data/shellValkeyDataTransport.fxml"}) {
            String content = Files.readString(Paths.get(ShellGarnetFxmlTest.class.getResource(resource).toURI()),
                    StandardCharsets.UTF_8);
            String protocol = resource.contains("/redis/") ? "Redis" : resource.contains("/garnet/") ? "Garnet" : "Valkey";
            assertTrue(resource + " 应使用 fx-plus protol." + protocol + "SVGGlyph",
                    content.contains("<?import cn.oyzh.fx.plus.gui.svg.glyph.protol." + protocol + "SVGGlyph?>"));
            assertFalse(resource + " 不应引用本地 glyph." + protocol + "SVGGlyph",
                    content.contains("cn.oyzh.easyshell.fx.svg.glyph.") && content.contains("." + protocol + "SVGGlyph?>"));
        }
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicReference<Object> redisTabGlyph = new AtomicReference<>();
        AtomicReference<Object> garnetTabGlyph = new AtomicReference<>();
        AtomicReference<Object> valkeyTabGlyph = new AtomicReference<>();
        AtomicReference<Object> redisFactoryGlyph = new AtomicReference<>();
        AtomicReference<Object> garnetFactoryGlyph = new AtomicReference<>();
        AtomicReference<Object> valkeyFactoryGlyph = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellRedisHomeTab redisTab = new ShellRedisHomeTab();
                redisTab.flushGraphic();
                redisTabGlyph.set(redisTab.getGraphic());
                ShellGarnetHomeTab garnetTab = new ShellGarnetHomeTab();
                garnetTab.flushGraphic();
                garnetTabGlyph.set(garnetTab.getGraphic());
                ShellValkeyHomeTab valkeyTab = new ShellValkeyHomeTab();
                valkeyTab.flushGraphic();
                valkeyTabGlyph.set(valkeyTab.getGraphic());
                redisFactoryGlyph.set(ShellOsTypeComboBox.getGlyph(ShellPrototype.REDIS));
                garnetFactoryGlyph.set(ShellOsTypeComboBox.getGlyph(ShellPrototype.GARNET));
                valkeyFactoryGlyph.set(ShellOsTypeComboBox.getGlyph(ShellPrototype.VALKEY));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("协议图标校验超时", latch.await(10, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        assertTrue("Redis 首页应使用 protol.RedisSVGGlyph，实际 " + redisTabGlyph.get(),
                redisTabGlyph.get() instanceof RedisSVGGlyph);
        assertTrue("Garnet 首页应使用 protol.GarnetSVGGlyph，实际 " + garnetTabGlyph.get(),
                garnetTabGlyph.get() instanceof GarnetSVGGlyph);
        assertTrue("Valkey 首页应使用 protol.ValkeySVGGlyph，实际 " + valkeyTabGlyph.get(),
                valkeyTabGlyph.get() instanceof ValkeySVGGlyph);
        assertTrue("图标工厂 Redis 应返回 protol.RedisSVGGlyph，实际 " + redisFactoryGlyph.get(),
                redisFactoryGlyph.get() instanceof RedisSVGGlyph);
        assertTrue("图标工厂 Garnet 应返回 protol.GarnetSVGGlyph，实际 " + garnetFactoryGlyph.get(),
                garnetFactoryGlyph.get() instanceof GarnetSVGGlyph);
        assertTrue("图标工厂 Valkey 应返回 protol.ValkeySVGGlyph，实际 " + valkeyFactoryGlyph.get(),
                valkeyFactoryGlyph.get() instanceof ValkeySVGGlyph);
    }

    /**
     * Redis/Garnet/Valkey 的键类型图标应统一复用共享 resp 图标类与 /font/resp 资源，不再保留各自独立副本。
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTypeGlyphsUseSharedRespIcons() throws Throwable {
        String[] icons = {"hash", "json", "keys", "list", "set", "stream", "string", "zset"};
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                Field urlField = SVGGlyph.class.getDeclaredField("url");
                urlField.setAccessible(true);
                for (String icon : icons) {
                    String simpleName = icon.equals("zset") ? "ZSet"
                            : Character.toUpperCase(icon.charAt(0)) + icon.substring(1);
                    String clsName = "cn.oyzh.easyshell.fx.svg.glyph.resp." + simpleName + "SVGGlyph";
                    SVGGlyph glyph = (SVGGlyph) Class.forName(clsName).getDeclaredConstructor().newInstance();
                    String url = (String) urlField.get(glyph);
                    String expected = "/font/resp/" + icon + ".svg";
                    assertEquals(clsName + " 应加载共享图标 " + expected, expected, url);
                    assertTrue(clsName + " 对应资源不存在: " + expected,
                            Files.exists(Paths.get("src/main/resources" + expected)));
                }
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("共享键类型图标校验超时", latch.await(10, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        for (String protocol : new String[]{"redis", "valkey", "garnet"}) {
            assertFalse("不应保留独立字体目录 font/" + protocol,
                    Files.exists(Paths.get("src/main/resources/font/" + protocol)));
            assertFalse("不应保留独立图标包 glyph." + protocol,
                    Files.exists(Paths.get("src/main/java/cn/oyzh/easyshell/fx/svg/glyph/" + protocol)));
        }
    }

    /**
     * 真实 Garnet 可达时，首页控制器应把 INFO/ROLE/CONFIG 结果绑定到界面标签。
     *
     * @throws Throwable 异常
     */
    @Test
    public void liveHomeTabDisplaysGarnetInfo() throws Throwable {
        String host = System.getProperty("garnet.host", "127.0.0.1:16383");
        String[] parts = host.split(":");
        boolean reachable = false;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(parts[0], Integer.parseInt(parts[1])), 1500);
            reachable = true;
        } catch (IOException ignored) {
            // 端点不可达时显式跳过，不能当作通过
        }
        assumeTrue("Garnet endpoint unreachable: " + host, reachable);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-garnet-gui");
        connect.setType(ShellPrototype.GARNET);
        connect.setHost(host);
        connect.setUser(System.getProperty("garnet.user", ""));
        connect.setPassword(System.getProperty("garnet.password", "123456"));
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(8);
        connect.setReadonly(false);
        ShellGarnetClient client = new ShellGarnetClient(connect);
        client.startDatabase(0);
        try {
            FXMLResult result = loadFxml("/tabs/garnet/home/shellGarnetHomeTab.fxml");
            ShellGarnetHomeTabController controller = (ShellGarnetHomeTabController) result.getController();
            AtomicReference<Throwable> error = new AtomicReference<>();
            AtomicReference<String> version = new AtomicReference<>();
            AtomicReference<String> mode = new AtomicReference<>();
            AtomicReference<String> role = new AtomicReference<>();
            AtomicReference<String> databases = new AtomicReference<>();
            CountDownLatch latch = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    Field clientField = findField(ShellGarnetHomeTabController.class, "client");
                    assertNotNull(clientField);
                    clientField.setAccessible(true);
                    clientField.set(controller, client);
                    Method initInfo = ShellGarnetHomeTabController.class.getDeclaredMethod("initInfo");
                    initInfo.setAccessible(true);
                    initInfo.invoke(controller);
                    version.set(((FXLabel) getField(controller, "version")).getText());
                    mode.set(((FXLabel) getField(controller, "mode")).getText());
                    role.set(((FXLabel) getField(controller, "role")).getText());
                    databases.set(((FXLabel) getField(controller, "databases")).getText());
                    assertFalse("uptime 应显示", ((FXLabel) getField(controller, "uptime")).getText().isEmpty());
                    assertFalse("commands 应显示", ((FXLabel) getField(controller, "commands")).getText().isEmpty());
                    assertFalse("clients 应显示", ((FXLabel) getField(controller, "clients")).getText().isEmpty());
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    latch.countDown();
                }
            });
            assertTrue("首页数据绑定超时", latch.await(30, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw error.get();
            }
            assertNotNull("版本标签应回显 Garnet 版本", version.get());
            assertTrue("版本标签应形如 Garnet 语义版本: " + version.get(),
                    version.get().matches("\\d+\\.\\d+\\.\\d+.*"));
            assertFalse("版本标签不应包含 rocksdb 后缀: " + version.get(), version.get().contains("rocksdb"));
            assertEquals("standalone", mode.get());
            assertEquals("master", role.get());
            assertEquals("16", databases.get());
        } finally {
            client.close();
        }
    }

    /**
     * 加载并校验 FXML。
     *
     * @param fxml       FXML 路径
     * @param controller 控制器类
     * @param fields     字段
     * @throws Throwable 异常
     */
    private static void verify(String fxml, Class<?> controller, String... fields) throws Throwable {
        FXMLResult result = loadFxml(fxml);
        assertNotNull("FXML 应成功加载: " + fxml, result.getNode());
        assertTrue("控制器类型应为 " + controller + "，实际 " + result.getController(),
                controller.isInstance(result.getController()));
        for (String field : fields) {
            assertNotNull("控制器 " + controller.getSimpleName() + " 缺少字段: " + field,
                    findField(controller, field));
            assertNotNull("FXML " + fxml + " 未注入字段: " + field, getField(result.getController(), field));
        }
    }

    /**
     * 加载并校验 FXML 的部分字段。
     *
     * @param fxml   FXML 路径
     * @param fields 字段
     * @throws Throwable 异常
     */
    private static void verify(String fxml, String... fields) throws Throwable {
        FXMLResult result = loadFxml(fxml);
        assertNotNull("FXML 应成功加载: " + fxml, result.getNode());
        assertNotNull("控制器不应为空: " + fxml, result.getController());
        for (String field : fields) {
            assertNotNull("FXML " + fxml + " 未注入字段: " + field, getField(result.getController(), field));
        }
    }

    /**
     * 判断类中是否存在指定名称的方法。
     *
     * @param clazz 类
     * @param name  方法名
     * @return 是否存在
     */
    private static boolean hasMethod(Class<?> clazz, String name) {
        Class<?> current = clazz;
        while (current != null) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name)) {
                    return true;
                }
            }
            current = current.getSuperclass();
        }
        return false;
    }

    /**
     * 读取字段值。
     *
     * @param instance 实例
     * @param name     字段名
     * @return 字段值
     * @throws Exception 异常
     */
    private static Object getField(Object instance, String name) throws Exception {
        Field field = findField(instance.getClass(), name);
        assertNotNull("缺少字段: " + name, field);
        field.setAccessible(true);
        return field.get(instance);
    }

    /**
     * 查找字段。
     *
     * @param clazz 类
     * @param name  字段名
     * @return 字段
     */
    private static Field findField(Class<?> clazz, String name) {
        Class<?> current = clazz;
        while (current != null) {
            try {
                return current.getDeclaredField(name);
            } catch (NoSuchFieldException ex) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    /**
     * 在 JavaFX 线程加载 FXML。
     *
     * @param fxml FXML 路径
     * @return 加载结果
     * @throws Throwable 异常
     */
    private static FXMLResult loadFxml(String fxml) throws Throwable {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<FXMLResult> resultRef = new AtomicReference<>();
        AtomicReference<Throwable> errorRef = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl(fxml);
                if (result.getNode() instanceof Parent root) {
                    new Scene(root);
                }
                resultRef.set(result);
            } catch (Throwable ex) {
                errorRef.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("加载 FXML 超时: " + fxml, latch.await(20, TimeUnit.SECONDS));
        if (errorRef.get() != null) {
            throw errorRef.get();
        }
        FXMLResult result = resultRef.get();
        assertNotNull("FXML 加载结果为空: " + fxml, result);
        return result;
    }
}
