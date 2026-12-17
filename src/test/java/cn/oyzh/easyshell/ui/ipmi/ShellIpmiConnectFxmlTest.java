package cn.oyzh.easyshell.ui.ipmi;

import cn.oyzh.easyshell.controller.connect.ipmi.ShellAddIpmiConnectController;
import cn.oyzh.easyshell.controller.connect.ipmi.ShellUpdateIpmiConnectController;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * IPMI 连接新增/修改表单 FXML 装载测试：校验主机与端口已拆分为独立字段。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class ShellIpmiConnectFxmlTest {

    /**
     * 启动 JavaFX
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
     * 加载新增 IPMI 连接表单并校验主机、端口字段
     *
     * @throws Exception 异常
     */
    @Test
    public void addFormSeparatesHostAndPort() throws Exception {
        FXMLResult result = load("/fxml/connect/ipmi/shellAddIpmiConnect.fxml");
        assertTrue("controller should be ShellAddIpmiConnectController",
                result.getController() instanceof ShellAddIpmiConnectController);
        Field hostIp = result.getController().getClass().getDeclaredField("hostIp");
        hostIp.setAccessible(true);
        Field hostPort = result.getController().getClass().getDeclaredField("hostPort");
        hostPort.setAccessible(true);
        assertNotNull("新增表单应绑定主机输入框", hostIp.get(result.getController()));
        Object port = hostPort.get(result.getController());
        assertTrue("新增表单应绑定端口输入框", port instanceof PortTextField);
        assertEquals("新增表单默认端口应为 623", 623L, ((Number) ((PortTextField) port).getValue()).longValue());
        Field legacy = null;
        try {
            legacy = result.getController().getClass().getDeclaredField("host");
        } catch (NoSuchFieldException ignored) {
            // 旧合拼地址字段应已移除
        }
        assertTrue("不应再保留合并的 host 字段", legacy == null);
    }

    /**
     * 加载修改 IPMI 连接表单并校验主机、端口字段
     *
     * @throws Exception 异常
     */
    @Test
    public void updateFormSeparatesHostAndPort() throws Exception {
        FXMLResult result = load("/fxml/connect/ipmi/shellUpdateIpmiConnect.fxml");
        assertTrue("controller should be ShellUpdateIpmiConnectController",
                result.getController() instanceof ShellUpdateIpmiConnectController);
        Field hostIp = result.getController().getClass().getDeclaredField("hostIp");
        hostIp.setAccessible(true);
        Field hostPort = result.getController().getClass().getDeclaredField("hostPort");
        hostPort.setAccessible(true);
        assertTrue("修改表单应绑定主机输入框", hostIp.get(result.getController()) instanceof ClearableTextField);
        assertTrue("修改表单应绑定端口输入框", hostPort.get(result.getController()) instanceof PortTextField);
    }

    /**
     * 在 FX 线程加载 FXML
     *
     * @param url FXML 路径
     * @return 加载结果
     * @throws Exception 异常
     */
    private static FXMLResult load(String url) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        AtomicReference<FXMLResult> resultRef = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                resultRef.set(FXMLLoaderExt.loadFromUrl(url));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("加载超时: " + url, done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("加载失败: " + url + ", " + error.get(), error.get());
        }
        FXMLResult result = resultRef.get();
        assertNotNull(result);
        return result;
    }
}
