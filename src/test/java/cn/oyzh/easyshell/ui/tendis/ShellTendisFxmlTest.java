package cn.oyzh.easyshell.ui.tendis;

import cn.oyzh.easyshell.controller.connect.tendis.ShellAddTendisConnectController;
import cn.oyzh.easyshell.controller.connect.tendis.ShellUpdateTendisConnectController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.tabs.tendis.ShellTendisTabController;
import cn.oyzh.easyshell.tabs.tendis.home.ShellTendisHomeTabController;
import cn.oyzh.easyshell.tabs.tendis.key.ShellTendisKeyDataController;
import cn.oyzh.easyshell.tabs.tendis.key.ShellTendisKeyTabController;
import cn.oyzh.easyshell.tabs.tendis.query.ShellTendisQueryDataTabController;
import cn.oyzh.easyshell.tabs.tendis.query.ShellTendisQueryMsgTabController;
import cn.oyzh.easyshell.tabs.tendis.query.ShellTendisQueryTabController;
import cn.oyzh.easyshell.tabs.tendis.server.ShellTendisServerTabController;
import cn.oyzh.easyshell.tabs.tendis.terminal.ShellTendisTerminalTabController;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.TendisSVGGlyph;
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
 * Tendis 界面 FXML 加载与真实 JavaFX 绑定测试。
 * <p>
 * 覆盖全部 Tendis 连接表单、主标签页、首页、键页、查询页、服务端页、终端页、弹窗表单与图标渲染；
 * 真实端点可达时进一步验证首页控制器能把 Tendis INFO/ROLE/CONFIG 结果显示到界面标签。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisFxmlTest {

    private static final String[] FXML_DIRS = {
            "/tabs/tendis", "/fxml/tendis", "/popups/tendis", "/fxml/connect/tendis"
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
     * 所有 Tendis FXML 都应能加载，控制器非空，且每个 fx:id 都注入了非空值。
     *
     * @throws Throwable 异常
     */
    @Test
    public void allFxmlLoadWithInjectedIds() throws Throwable {
        Pattern idPattern = Pattern.compile("fx:id=\"([^\"]+)\"");
        List<String> resources = new ArrayList<>();
        for (String dir : FXML_DIRS) {
            URL url = ShellTendisFxmlTest.class.getResource(dir);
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
        assertEquals("应发现 47 个 Tendis FXML", 47, resources.size());
        for (String resource : resources) {
            FXMLResult result = loadFxml(resource);
            assertNotNull("FXML 应成功加载: " + resource, result.getNode());
            assertNotNull("控制器不应为空: " + resource, result.getController());
            String content = Files.readString(Paths.get(ShellTendisFxmlTest.class.getResource(resource).toURI()),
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
     * 校验 Tendis 新建/编辑连接表单加载及代理、跳板共享面板注入。
     *
     * @throws Throwable 异常
     */
    @Test
    public void connectFormsLoad() throws Throwable {
        verify("/fxml/connect/tendis/shellAddTendisConnect.fxml", ShellAddTendisConnectController.class,
                "tabPane", "name", "hostIp", "hostPort", "userName", "password", "readonlyMode", "osType",
                "executeTimOut", "connectTimeOut", "remark", "sslTab", "enableSSL", "sslClientKey",
                "sslClientCrt", "sslClientPwd", "sslCaCrt", "proxyTab", "proxyPane", "jumpPane");
        verify("/fxml/connect/tendis/shellUpdateTendisConnect.fxml", ShellUpdateTendisConnectController.class,
                "tabPane", "name", "hostIp", "hostPort", "userName", "password", "readonlyMode", "osType",
                "executeTimOut", "connectTimeOut", "remark", "sslTab", "enableSSL", "sslClientKey",
                "sslClientCrt", "sslClientPwd", "sslCaCrt", "proxyTab", "proxyPane", "jumpPane");
    }

    /**
     * 校验 Tendis 主标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void mainTabLoads() throws Throwable {
        verify("/tabs/tendis/shellTendisTab.fxml", ShellTendisTabController.class,
                "root", "filterType", "filterKW", "treeView", "tabPane");
    }

    /**
     * 校验 Tendis 首页标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void homeTabLoads() throws Throwable {
        verify("/tabs/tendis/home/shellTendisHomeTab.fxml", ShellTendisHomeTabController.class,
                "version", "mode", "role", "databases", "keyCount", "usedMemory", "clients", "uptime", "commands");
    }

    /**
     * 校验 Tendis 服务端标签页与子页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void serverTabsLoad() throws Throwable {
        verify("/tabs/tendis/server/shellTendisServerTab.fxml", ShellTendisServerTabController.class,
                "propTable", "tabPane", "aggregationController", "serverInfoController", "slowlogController",
                "clientInfoController", "pubsubController", "pubsub", "slowlog", "clientInfo");
        verify("/tabs/tendis/server/shellTendisAggregationTab.fxml", "clientChart", "memoryChart", "commandChart", "networkChart");
        verify("/tabs/tendis/server/shellTendisServerInfoTab.fxml", "tabPane");
        verify("/tabs/tendis/server/shellTendisSlowlogTab.fxml", "listTable");
        verify("/tabs/tendis/server/shellTendisClientInfoTab.fxml", "listTable");
        verify("/tabs/tendis/server/shellTendisPubsubTab.fxml", "listTable");
    }

    /**
     * 校验 Tendis 键标签页、数据类型页、附加与信息页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTabsLoad() throws Throwable {
        verify("/tabs/tendis/key/shellTendisKeyTab.fxml", ShellTendisKeyTabController.class,
                "keyDataController", "keyHexController", "keyInfoController");
        verify("/tabs/tendis/key/shellTendisKeyDataTab.fxml", ShellTendisKeyDataController.class,
                "dataRoot", "jsonKeyController", "stringKeyController", "hylogKeyController", "listKeyController",
                "hashKeyController", "setKeyController", "zsetKeyController", "streamKeyController",
                "coordinateKeyController", "keyExtraController");
        verify("/tabs/tendis/key/shellTendisStringKey.fxml", "format", "saveNodeData", "dataUndo", "dataRedo",
                "binary", "filter", "nodeData");
        verify("/tabs/tendis/key/shellTendisHashKey.fxml", "filter", "listTable", "hashField", "nodeData");
        verify("/tabs/tendis/key/shellTendisListKey.fxml", "filter", "listTable", "nodeData");
        verify("/tabs/tendis/key/shellTendisSetKey.fxml", "filter", "listTable", "nodeData");
        verify("/tabs/tendis/key/shellTendisZSetKey.fxml", "reverseView", "filter", "listTable", "scoreVal", "nodeData");
        verify("/tabs/tendis/key/shellTendisKeyExtra.fxml", "ttl", "memoryUsage", "loadTime");
        verify("/tabs/tendis/key/shellTendisKeyHexTab.fxml", "hexRoot", "hexView", "statusLabel");
        verify("/tabs/tendis/key/shellTendisKeyInfoTab.fxml", "infoRoot", "objectEncoding", "objectIdletime", "objectRefcount");
    }

    /**
     * 校验 Tendis 查询相关标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void queryTabsLoad() throws Throwable {
        verify("/tabs/tendis/query/shellTendisQueryTab.fxml", ShellTendisQueryTabController.class,
                "splitPane", "content", "resultTabPane");
        verify("/tabs/tendis/query/shellTendisQueryDataTab.fxml", ShellTendisQueryDataTabController.class, "dataTable");
        verify("/tabs/tendis/query/shellTendisQueryMsgTab.fxml", ShellTendisQueryMsgTabController.class, "msg");
    }

    /**
     * 校验 Tendis 终端标签页加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void terminalTabLoads() throws Throwable {
        verify("/tabs/tendis/terminal/shellTendisTerminalTab.fxml", ShellTendisTerminalTabController.class, "terminal");
    }

    /**
     * 校验 Tendis 弹窗表单与关键业务表单加载。
     *
     * @throws Throwable 异常
     */
    @Test
    public void dialogFormsLoad() throws Throwable {
        verify("/fxml/tendis/key/shellTendisKeyTTL.fxml", "ttl", "expirePreview");
        verify("/fxml/tendis/key/shellTendisKeyAdd.fxml", "root", "type", "key", "ttlValue", "hashBox", "setBox",
                "listBox", "zSetBox");
        verify("/fxml/tendis/key/shellTendisKeyMove.fxml", "key", "targetDB", "retainTTL", "submit");
        verify("/fxml/tendis/key/shellTendisKeyCopy.fxml", "key", "targetDB", "replace", "submit");
        verify("/popups/tendis/shellTendisKeyFilterPopup.fxml", "keyFilter");
        verify("/popups/tendis/shellTendisPageSettingPopup.fxml", "limit");
    }

    /**
     * TendisSVGGlyph 应可实例化，单色渲染有内容且不是实心块。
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
                SVGGlyph glyph = new TendisSVGGlyph();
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
     * 真实 Tendis 可达时，首页控制器应把 INFO/ROLE/CONFIG 结果绑定到界面标签。
     *
     * @throws Throwable 异常
     */
    @Test
    public void liveHomeTabDisplaysTendisInfo() throws Throwable {
        String host = System.getProperty("tendis.host", "127.0.0.1:16381");
        String[] parts = host.split(":");
        boolean reachable = false;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(parts[0], Integer.parseInt(parts[1])), 1500);
            reachable = true;
        } catch (IOException ignored) {
            // 端点不可达时显式跳过，不能当作通过
        }
        assumeTrue("Tendis endpoint unreachable: " + host, reachable);
        ShellConnect connect = new ShellConnect();
        connect.setName("qa-tendis-gui");
        connect.setType(ShellPrototype.TENDIS);
        connect.setHost(host);
        connect.setUser(System.getProperty("tendis.user", ""));
        connect.setPassword(System.getProperty("tendis.password", "123456"));
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(8);
        connect.setReadonly(false);
        ShellTendisClient client = new ShellTendisClient(connect);
        client.startDatabase(0);
        try {
            FXMLResult result = loadFxml("/tabs/tendis/home/shellTendisHomeTab.fxml");
            ShellTendisHomeTabController controller = (ShellTendisHomeTabController) result.getController();
            AtomicReference<Throwable> error = new AtomicReference<>();
            AtomicReference<String> version = new AtomicReference<>();
            AtomicReference<String> mode = new AtomicReference<>();
            AtomicReference<String> role = new AtomicReference<>();
            AtomicReference<String> databases = new AtomicReference<>();
            CountDownLatch latch = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    Field clientField = findField(ShellTendisHomeTabController.class, "client");
                    assertNotNull(clientField);
                    clientField.setAccessible(true);
                    clientField.set(controller, client);
                    Method initInfo = ShellTendisHomeTabController.class.getDeclaredMethod("initInfo");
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
            assertNotNull("版本标签应回显 Tendis 版本", version.get());
            assertTrue("版本标签应包含 2.8.0: " + version.get(), version.get().contains("2.8.0"));
            assertTrue("版本标签应包含 rocksdb 后缀: " + version.get(), version.get().contains("rocksdb"));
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
