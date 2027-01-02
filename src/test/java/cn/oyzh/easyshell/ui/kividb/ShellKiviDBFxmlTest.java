package cn.oyzh.easyshell.ui.kividb;

import cn.oyzh.easyshell.controller.connect.resp.ShellAddRespConnectController;
import cn.oyzh.easyshell.controller.connect.resp.ShellUpdateRespConnectController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.resp.ShellRespProtocol;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.tabs.resp.home.ShellRespHomeTab;
import cn.oyzh.easyshell.tabs.resp.ShellRespTabController;
import cn.oyzh.easyshell.tabs.resp.home.ShellRespHomeTabController;
import cn.oyzh.easyshell.tabs.resp.key.ShellRespKeyDataController;
import cn.oyzh.easyshell.tabs.resp.key.ShellRespKeyTabController;
import cn.oyzh.easyshell.tabs.resp.query.ShellRespQueryDataTabController;
import cn.oyzh.easyshell.tabs.resp.query.ShellRespQueryMsgTabController;
import cn.oyzh.easyshell.tabs.resp.query.ShellRespQueryTabController;
import cn.oyzh.easyshell.tabs.resp.server.ShellRespServerTabController;
import cn.oyzh.easyshell.tabs.resp.terminal.ShellRespTerminalTabController;
import cn.oyzh.easyshell.kividb.ShellKiviDBClient;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.RedisSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.KiviDBSVGGlyph;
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
 * KiviDB 界面 FXML 加载与真实 JavaFX 绑定测试。
 * <p>
 * 覆盖全部 KiviDB 连接表单、主标签页、首页、键页、查询页、服务端页、终端页、弹窗表单与图标渲染；
 * 真实端点可达时进一步验证首页控制器能把 KiviDB INFO/ROLE/CONFIG 结果显示到界面标签。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKiviDBFxmlTest {

    private static final String[] FXML_DIRS = {
            "/tabs/resp", "/fxml/resp", "/popups/resp", "/fxml/connect/resp"
    };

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
     * 所有 KiviDB FXML 都应能加载，控制器非空，且每个 fx:id 都注入了非空值。
     *
     * @throws Throwable 异常
     */
    @Test
    public void allFxmlLoadWithInjectedIds() throws Throwable {
        Pattern idPattern = Pattern.compile("fx:id=\"([^\"]+)\"");
        List<String> resources = new ArrayList<>();
        for (String dir : FXML_DIRS) {
            URL url = ShellKiviDBFxmlTest.class.getResource(dir);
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
        assertEquals("应发现 50 个 KiviDB FXML", 50, resources.size());
        for (String resource : resources) {
            FXMLResult result = loadFxml(resource);
            assertNotNull("FXML 应成功加载: " + resource, result.getNode());
            assertNotNull("控制器不应为空: " + resource, result.getController());
            String content = Files.readString(Paths.get(ShellKiviDBFxmlTest.class.getResource(resource).toURI()),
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
     * 校验 KiviDB 新建/编辑连接表单加载及代理、跳板共享面板注入。
     *
     * @throws Throwable 异常
     */
    @Test
    public void connectFormsLoad() throws Throwable {
        verify("/fxml/connect/resp/shellAddRespConnect.fxml", ShellAddRespConnectController.class,
                "tabPane", "name", "hostIp", "hostPort", "userName", "password", "readonlyMode", "osType",
                "executeTimOut", "connectTimeOut", "remark", "sslTab", "enableSSL", "sslClientKey",
                "sslClientCrt", "sslClientPwd", "sslCaCrt", "proxyTab", "proxyPane", "jumpPane");
        verify("/fxml/connect/resp/shellUpdateRespConnect.fxml", ShellUpdateRespConnectController.class,
                "tabPane", "name", "hostIp", "hostPort", "userName", "password", "readonlyMode", "osType",
                "executeTimOut", "connectTimeOut", "remark", "sslTab", "enableSSL", "sslClientKey",
                "sslClientCrt", "sslClientPwd", "sslCaCrt", "proxyTab", "proxyPane", "jumpPane");
    }

    /**
     * 校验 KiviDB 主标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void mainTabLoads() throws Throwable {
        verify("/tabs/resp/shellRespTab.fxml", ShellRespTabController.class,
                "root", "filterType", "filterKW", "treeView", "tabPane");
    }

    /**
     * 校验 KiviDB 首页标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void homeTabLoads() throws Throwable {
        verify("/tabs/resp/home/shellRespHomeTab.fxml", ShellRespHomeTabController.class,
                "version", "mode", "role", "databases", "keyCount", "usedMemory", "clients", "uptime", "commands");
    }

    /**
     * 校验 KiviDB 服务端标签页与子页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void serverTabsLoad() throws Throwable {
        verify("/tabs/resp/server/shellRespServerTab.fxml", ShellRespServerTabController.class,
                "propTable", "tabPane", "aggregationController", "serverInfoController", "slowlogController",
                "clientInfoController", "pubsubController", "pubsub", "slowlog", "clientInfo");
        verify("/tabs/resp/server/shellRespAggregationTab.fxml", "clientChart", "memoryChart", "commandChart", "networkChart");
        verify("/tabs/resp/server/shellRespServerInfoTab.fxml", "tabPane");
        verify("/tabs/resp/server/shellRespSlowlogTab.fxml", "listTable");
        verify("/tabs/resp/server/shellRespClientInfoTab.fxml", "listTable");
        verify("/tabs/resp/server/shellRespPubsubTab.fxml", "listTable");
    }

    /**
     * 校验 KiviDB 键标签页、数据类型页、附加与信息页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTabsLoad() throws Throwable {
        verify("/tabs/resp/key/shellRespKeyTab.fxml", ShellRespKeyTabController.class,
                "keyDataController", "keyHexController", "keyInfoController");
        verify("/tabs/resp/key/shellRespKeyDataTab.fxml", ShellRespKeyDataController.class,
                "dataRoot", "jsonKeyController", "stringKeyController", "hylogKeyController", "listKeyController",
                "hashKeyController", "setKeyController", "zsetKeyController", "streamKeyController",
                "coordinateKeyController", "vectorKeyController", "keyExtraController");
        verify("/tabs/resp/key/shellRespStringKey.fxml", "format", "saveNodeData", "dataUndo", "dataRedo",
                "binary", "filter", "nodeData");
        verify("/tabs/resp/key/shellRespHashKey.fxml", "filter", "listTable", "hashField", "nodeData", "fieldAction", "dataAction", "saveNodeData", "saveNodeValue");
        verify("/tabs/resp/key/shellRespVectorKey.fxml", "filter", "listTable", "memberField", "nodeData", "attributeData", "saveNodeData", "saveMember", "saveNodeValue");
        verify("/tabs/resp/key/shellRespListKey.fxml", "filter", "listTable", "nodeData");
        verify("/tabs/resp/key/shellRespSetKey.fxml", "filter", "listTable", "nodeData");
        verify("/tabs/resp/key/shellRespZSetKey.fxml", "reverseView", "filter", "listTable", "scoreVal", "nodeData");
        verify("/tabs/resp/key/shellRespKeyExtra.fxml", "ttl", "memoryUsage", "loadTime");
        verify("/tabs/resp/key/shellRespKeyHexTab.fxml", "hexRoot", "hexView", "statusLabel");
        verify("/tabs/resp/key/shellRespKeyInfoTab.fxml", "infoRoot", "objectEncoding", "objectIdletime", "objectRefcount");
    }

    /**
     * 校验 KiviDB 查询相关标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void queryTabsLoad() throws Throwable {
        verify("/tabs/resp/query/shellRespQueryTab.fxml", ShellRespQueryTabController.class,
                "splitPane", "content", "resultTabPane");
        verify("/tabs/resp/query/shellRespQueryDataTab.fxml", ShellRespQueryDataTabController.class, "dataTable");
        verify("/tabs/resp/query/shellRespQueryMsgTab.fxml", ShellRespQueryMsgTabController.class, "msg");
    }

    /**
     * 校验 KiviDB 终端标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void terminalTabLoads() throws Throwable {
        verify("/tabs/resp/terminal/shellRespTerminalTab.fxml", ShellRespTerminalTabController.class, "terminal");
    }

    /**
     * 校验 KiviDB 弹窗表单与关键业务表单加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void dialogFormsLoad() throws Throwable {
        verify("/fxml/resp/key/shellRespKeyTTL.fxml", "ttl", "expirePreview");
        verify("/fxml/resp/key/shellRespKeyAdd.fxml", "root", "type", "key", "ttlValue", "hashBox", "setBox",
                "listBox", "zSetBox", "vectorBox", "vectorMember", "vectorValue", "vectorAttributes");
        verify("/fxml/resp/row/shellRespVectorMemberAdd.fxml", "member", "vector", "attributes");
        verify("/fxml/resp/row/shellRespVectorSearch.fxml", "member", "vector", "count", "resultTable");
        verify("/fxml/resp/key/shellRespKeyMove.fxml", "key", "targetDB", "retainTTL", "submit");
        verify("/fxml/resp/key/shellRespKeyCopy.fxml", "key", "targetDB", "replace", "submit");
        verify("/popups/resp/shellRespKeyFilterPopup.fxml", "keyFilter");
        verify("/popups/resp/shellRespPageSettingPopup.fxml", "limit");
    }

    /**
     * KiviDBSVGGlyph 应可实例化，单色渲染有内容且不是实心块。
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
                SVGGlyph glyph = new KiviDBSVGGlyph();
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
     * Redis/KiviDB/Valkey 的协议品牌图标应统一使用 fx-plus protol 图标，页面与数据传输入口不得回退到本地图标类。
     *
     * @throws Throwable 异常
     */
    @Test
    public void protocolGlyphsUseFxPlus() throws Throwable {
        for (String resource : new String[]{"/fxml/resp/data/shellRespDataTransport.fxml",
                "/fxml/resp/data/shellRespDataTransport.fxml",
                "/fxml/resp/data/shellRespDataTransport.fxml"}) {
            String content = Files.readString(Paths.get(ShellKiviDBFxmlTest.class.getResource(resource).toURI()),
                    StandardCharsets.UTF_8);
            String protocol = resource.contains("/resp/") ? "Redis" : resource.contains("/resp/") ? "KiviDB" : "Valkey";
            assertTrue(resource + " 应使用 fx-plus protol." + protocol + "SVGGlyph",
                    content.contains("<?import cn.oyzh.fx.plus.gui.svg.glyph.protol." + protocol + "SVGGlyph?>"));
            assertFalse(resource + " 不应引用本地 glyph." + protocol + "SVGGlyph",
                    content.contains("cn.oyzh.easyshell.fx.svg.glyph.") && content.contains("." + protocol + "SVGGlyph?>"));
        }
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicReference<Object> redisTabGlyph = new AtomicReference<>();
        AtomicReference<Object> kividbTabGlyph = new AtomicReference<>();
        AtomicReference<Object> valkeyTabGlyph = new AtomicReference<>();
        AtomicReference<Object> redisFactoryGlyph = new AtomicReference<>();
        AtomicReference<Object> kividbFactoryGlyph = new AtomicReference<>();
        AtomicReference<Object> valkeyFactoryGlyph = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellRespHomeTab redisTab = new ShellRespHomeTab(ShellPrototype.REDIS);
                redisTab.flushGraphic();
                redisTabGlyph.set(redisTab.getGraphic());
                ShellRespHomeTab kividbTab = new ShellRespHomeTab(ShellPrototype.KIVIDB);
                kividbTab.flushGraphic();
                kividbTabGlyph.set(kividbTab.getGraphic());
                ShellRespHomeTab valkeyTab = new ShellRespHomeTab(ShellPrototype.VALKEY);
                valkeyTab.flushGraphic();
                valkeyTabGlyph.set(valkeyTab.getGraphic());
                redisFactoryGlyph.set(ShellOsTypeComboBox.getGlyph(ShellPrototype.REDIS));
                kividbFactoryGlyph.set(ShellOsTypeComboBox.getGlyph(ShellPrototype.KIVIDB));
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
        assertTrue("KiviDB 首页应使用 protol.KiviDBSVGGlyph，实际 " + kividbTabGlyph.get(),
                kividbTabGlyph.get() instanceof KiviDBSVGGlyph);
        assertTrue("Valkey 首页应使用 protol.ValkeySVGGlyph，实际 " + valkeyTabGlyph.get(),
                valkeyTabGlyph.get() instanceof ValkeySVGGlyph);
        assertTrue("图标工厂 Redis 应返回 protol.RedisSVGGlyph，实际 " + redisFactoryGlyph.get(),
                redisFactoryGlyph.get() instanceof RedisSVGGlyph);
        assertTrue("图标工厂 KiviDB 应返回 protol.KiviDBSVGGlyph，实际 " + kividbFactoryGlyph.get(),
                kividbFactoryGlyph.get() instanceof KiviDBSVGGlyph);
        assertTrue("图标工厂 Valkey 应返回 protol.ValkeySVGGlyph，实际 " + valkeyFactoryGlyph.get(),
                valkeyFactoryGlyph.get() instanceof ValkeySVGGlyph);
    }

    /**
     * Redis/KiviDB/Valkey 的键类型图标应统一复用共享 resp 图标类与 /font/resp 资源，不再保留各自独立副本。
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
        for (String protocol : new String[]{"redis", "valkey", "kividb"}) {
            assertFalse("不应保留独立字体目录 font/" + protocol,
                    Files.exists(Paths.get("src/main/resources/font/" + protocol)));
            assertFalse("不应保留独立图标包 glyph." + protocol,
                    Files.exists(Paths.get("src/main/java/cn/oyzh/easyshell/fx/svg/glyph/" + protocol)));
        }
    }

    /**
     * 真实 KiviDB 可达时，首页控制器应把 INFO/ROLE/CONFIG 结果绑定到界面标签。
     *
     * @throws Throwable 异常
     */
    @Test
    public void liveHomeTabDisplaysKiviDBInfo() throws Throwable {
        String host = System.getProperty("kividb.host", "127.0.0.1:16390");
        String[] parts = host.split(":");
        boolean reachable = false;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(parts[0], Integer.parseInt(parts[1])), 1500);
            reachable = true;
        } catch (IOException ignored) {
            // 端点不可达时显式跳过，不能当作通过
        }
        assumeTrue("KiviDB endpoint unreachable: " + host, reachable);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-kividb-gui");
        connect.setType(ShellPrototype.KIVIDB);
        connect.setHost(host);
        connect.setUser(System.getProperty("kividb.user", ""));
        connect.setPassword(System.getProperty("kividb.password", "123456"));
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(8);
        connect.setReadonly(false);
        ShellKiviDBClient client = new ShellKiviDBClient(connect);
        client.startDatabase(0);
        try {
            FXMLResult result = loadFxml("/tabs/resp/home/shellRespHomeTab.fxml");
            ShellRespHomeTabController controller = (ShellRespHomeTabController) result.getController();
            AtomicReference<Throwable> error = new AtomicReference<>();
            AtomicReference<String> version = new AtomicReference<>();
            AtomicReference<String> mode = new AtomicReference<>();
            AtomicReference<String> role = new AtomicReference<>();
            AtomicReference<String> databases = new AtomicReference<>();
            CountDownLatch latch = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    Field clientField = findField(ShellRespHomeTabController.class, "client");
                    assertNotNull(clientField);
                    clientField.setAccessible(true);
                    clientField.set(controller, client);
                    Method initInfo = ShellRespHomeTabController.class.getDeclaredMethod("initInfo");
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
            assertNotNull("版本标签应回显 KiviDB 版本", version.get());
            assertTrue("版本标签应显示 KiviDB 1.3.3: " + version.get(), version.get().contains("1.3.3"));
            assertEquals("standalone", mode.get());
            assertEquals("master", role.get());
            assertEquals("16", databases.get());
        } finally {
            client.close();
        }
    }

    /**
     * 新连接入口、协议下拉和图标工厂应完整暴露 KiviDB。
     *
     * @throws Throwable 异常
     */
    @Test
    public void protocolEntryVisibleInConnectUi() throws Throwable {
        String guid = Files.readString(Paths.get(ShellKiviDBFxmlTest.class.getResource(
                "/fxml/connect/shellAddConnectGuid.fxml").toURI()), StandardCharsets.UTF_8);
        assertTrue(guid.contains("userData=\"kividb\""));
        assertTrue(guid.contains("text=\"KiviDB\""));
        assertTrue(guid.contains("KiviDBSVGGlyph"));
        assertTrue(ShellPrototype.KIVIDB.equalsIgnoreCase(ShellRespProtocol.of("kividb").prototype()));
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellOsTypeComboBox combo = new ShellOsTypeComboBox();
                assertTrue(combo.getItems().contains(ShellPrototype.KIVIDB));
                assertTrue(ShellOsTypeComboBox.getGlyph(ShellPrototype.KIVIDB) instanceof KiviDBSVGGlyph);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("协议下拉校验超时", latch.await(10, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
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
