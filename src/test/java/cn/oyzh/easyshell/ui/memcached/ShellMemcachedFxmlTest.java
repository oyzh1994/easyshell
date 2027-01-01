package cn.oyzh.easyshell.ui.memcached;

import cn.oyzh.easyshell.controller.connect.memcached.ShellAddMemcachedConnectController;
import cn.oyzh.easyshell.controller.connect.memcached.ShellUpdateMemcachedConnectController;
import cn.oyzh.easyshell.controller.memcached.node.ShellMemcachedAddKeyController;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedInfo;
import cn.oyzh.easyshell.controller.memcached.node.ShellMemcachedKeyTTLController;
import cn.oyzh.easyshell.tabs.memcached.ShellMemcachedTabController;
import cn.oyzh.easyshell.tabs.memcached.home.ShellMemcachedHomeTabController;
import cn.oyzh.easyshell.tabs.memcached.node.ShellMemcachedKeyDataTabController;
import cn.oyzh.easyshell.tabs.memcached.node.ShellMemcachedKeyHexTabController;
import cn.oyzh.easyshell.tabs.memcached.node.ShellMemcachedKeyTabController;
import cn.oyzh.easyshell.tabs.memcached.query.ShellMemcachedQueryDataTabController;
import cn.oyzh.easyshell.tabs.memcached.query.ShellMemcachedQueryKeysTabController;
import cn.oyzh.easyshell.tabs.memcached.query.ShellMemcachedQueryMsgTabController;
import cn.oyzh.easyshell.tabs.memcached.query.ShellMemcachedQueryStatTabController;
import cn.oyzh.easyshell.tabs.memcached.query.ShellMemcachedQueryTabController;
import cn.oyzh.easyshell.tabs.memcached.server.ShellMemcachedMonitorTabController;
import cn.oyzh.easyshell.tabs.memcached.server.ShellMemcachedServerTabController;
import cn.oyzh.easyshell.tabs.memcached.terminal.ShellMemcachedTerminalTabController;
import cn.oyzh.fx.plus.controls.chart.FXLineChart;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.protol.MemcachedSVGGlyph;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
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

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Memcached 界面 FXML 加载测试
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedFxmlTest {

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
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
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 校验memcached连接表单加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void connectFormsLoad() throws Throwable {
        verify("/fxml/connect/memcached/shellAddMemcachedConnect.fxml", ShellAddMemcachedConnectController.class,
                "tabPane", "name", "remark", "hostIp", "hostPort", "executeTimOut", "connectTimeOut", "osType",
                "proxyTab", "readonlyMode", "enableSSL", "proxyPane", "jumpPane");
        verify("/fxml/connect/memcached/shellUpdateMemcachedConnect.fxml", ShellUpdateMemcachedConnectController.class,
                "tabPane", "name", "remark", "hostIp", "hostPort", "executeTimOut", "connectTimeOut", "osType",
                "proxyTab", "readonlyMode", "enableSSL", "proxyPane", "jumpPane");
    }

    /**
     * 校验memcached主标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void mainTabLoads() throws Throwable {
        verify("/tabs/memcached/shellMemcachedTab.fxml", ShellMemcachedTabController.class,
                "root", "tabPane", "treeView", "filterKW");
    }

    /**
     * 校验memcached首页标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void homeTabLoads() throws Throwable {
        verify("/tabs/memcached/home/shellMemcachedHomeTab.fxml", ShellMemcachedHomeTabController.class,
                "serverVersion", "uptime", "currConnections", "currItems", "memory", "hitsMisses");
    }

    /**
     * 校验memcached服务端标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void serverTabLoads() throws Throwable {
        verify("/tabs/memcached/server/shellMemcachedServerTab.fxml", ShellMemcachedServerTabController.class,
                "refreshBtn", "endpointLabel", "updatedLabel", "monitorController", "generalTable", "settingsTable",
                "itemsTable", "slabsTable", "sizesTable");
        verify("/tabs/memcached/server/shellMemcachedMonitorTab.fxml", ShellMemcachedMonitorTabController.class,
                "memoryChart", "connectionChart", "itemChart", "hitChart");
    }

    /**
     * 校验memcached服务端监控图表可刷新数据
     *
     * @throws Throwable 异常
     */
    @Test
    @SuppressWarnings("unchecked")
    public void serverMonitorTabUpdatesCharts() throws Throwable {
        FXMLResult result = loadFxml("/tabs/memcached/server/shellMemcachedServerTab.fxml");
        ShellMemcachedServerTabController controller = (ShellMemcachedServerTabController) result.getController();
        Field monitorField = findField(ShellMemcachedServerTabController.class, "monitorController");
        assertNotNull(monitorField);
        monitorField.setAccessible(true);
        ShellMemcachedMonitorTabController monitor = (ShellMemcachedMonitorTabController) monitorField.get(controller);
        assertNotNull(monitor);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                monitor.update(new ShellMemcachedInfo());
                for (String name : new String[]{"memoryChart", "connectionChart", "itemChart", "hitChart"}) {
                    Field f = findField(ShellMemcachedMonitorTabController.class, name);
                    assertNotNull(f);
                    f.setAccessible(true);
                    FXLineChart<String, Number> chart = (FXLineChart<String, Number>) f.get(monitor);
                    assertNotNull("监控图表未初始化: " + name, chart);
                    assertNotNull("监控图表未生成序列: " + name, chart.getChartData(0));
                }
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(10, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    /**
     * 校验memcached键标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void keyTabLoads() throws Throwable {
        verify("/tabs/memcached/node/shellMemcachedKeyTab.fxml", ShellMemcachedKeyTabController.class,
                "tabPane", "dataTabController", "hexTabController");
        verify("/tabs/memcached/node/shellMemcachedKeyDataTab.fxml", ShellMemcachedKeyDataTabController.class,
                "format", "dataSave", "dataUndo", "dataRedo", "ttl", "keyData", "dataSize", "loadTime", "flags", "cas");
        verify("/tabs/memcached/node/shellMemcachedKeyHexTab.fxml", ShellMemcachedKeyHexTabController.class,
                "hexView", "statusLabel");
    }

    /**
     * 校验memcached查询相关标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void queryTabsLoad() throws Throwable {
        verify("/tabs/memcached/query/shellMemcachedQueryTab.fxml", ShellMemcachedQueryTabController.class,
                "content", "splitPane", "resultTabPane");
        verify("/tabs/memcached/query/shellMemcachedQueryDataTab.fxml", ShellMemcachedQueryDataTabController.class,
                "save", "undo", "redo", "filter", "data", "format");
        verify("/tabs/memcached/query/shellMemcachedQueryStatTab.fxml", ShellMemcachedQueryStatTabController.class,
                "statTable");
        verify("/tabs/memcached/query/shellMemcachedQueryKeysTab.fxml", ShellMemcachedQueryKeysTabController.class,
                "keyTable");
        verify("/tabs/memcached/query/shellMemcachedQueryMsgTab.fxml", ShellMemcachedQueryMsgTabController.class,
                "msg");
    }

    /**
     * 校验memcached终端标签页加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void terminalTabLoads() throws Throwable {
        verify("/tabs/memcached/terminal/shellMemcachedTerminalTab.fxml", ShellMemcachedTerminalTabController.class,
                "terminal");
    }

    /**
     * 校验memcached拦截层弹窗表单加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void dialogFormsLoad() throws Throwable {
        verify("/fxml/memcached/node/shellMemcachedAddKey.fxml", ShellMemcachedAddKeyController.class,
                "keyPath", "flags", "ttl", "keyData");
        verify("/fxml/memcached/node/shellMemcachedKeyTTL.fxml", ShellMemcachedKeyTTLController.class,
                "ttl", "expirePreview");
    }

    /**
     * 校验 MemcachedSVGGlyph 图标可正常实例化且单色渲染不为实心块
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
                SVGGlyph glyph = new MemcachedSVGGlyph();
                glyph.setPrefSize(32, 32);
                glyph.setSizeStr("32,32");
                StackPane box = new StackPane(glyph);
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
        assertTrue(latch.await(10, TimeUnit.SECONDS));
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
     * 加载并校验 FXML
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
            Field f = findField(controller, field);
            assertNotNull("控制器 " + controller.getSimpleName() + " 缺少字段: " + field, f);
            f.setAccessible(true);
            assertNotNull("FXML " + fxml + " 未注入字段: " + field, f.get(result.getController()));
        }
    }

    /**
     * 查找字段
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
     * 加载 FXML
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
        return resultRef.get();
    }
}
