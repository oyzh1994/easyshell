package cn.oyzh.easyshell.ui.ipmi;

import cn.oyzh.easyshell.controller.connect.ipmi.ShellAddIpmiConnectController;
import cn.oyzh.easyshell.controller.connect.ipmi.ShellUpdateIpmiConnectController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PortTextField;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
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
        // 高级选项控件（extras）绑定
        assertAdvancedFields(result.getController());
        // 局域网发现入口
        assertDiscoverEntry(result.getController());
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
        assertAdvancedFields(result.getController());
        assertDiscoverEntry(result.getController());
    }

    /**
     * 校验局域网发现入口按钮与动作方法
     *
     * @param controller 控制器
     * @throws Exception 异常
     */
    private static void assertDiscoverEntry(Object controller) throws Exception {
        Field buttonField = controller.getClass().getDeclaredField("discoverButton");
        buttonField.setAccessible(true);
        Object button = buttonField.get(controller);
        assertNotNull("连接表单应绑定发现按钮", button);
        assertTrue("发现按钮应为 FXButton",
                button instanceof cn.oyzh.fx.plus.controls.button.FXButton);
        assertTrue("控制器应提供 discover 动作方法",
                controller.getClass().getDeclaredMethod("discover") != null);
    }

    /**
     * 校验连接表单高级选项控件绑定与默认值
     *
     * @param controller 控制器
     * @throws Exception 异常
     */
    private static void assertAdvancedFields(Object controller) throws Exception {
        Field cipherField = controller.getClass().getDeclaredField("cipherSuiteCombo");
        cipherField.setAccessible(true);
        Object cipher = cipherField.get(controller);
        assertTrue("加密套件应为 FXComboBox", cipher instanceof FXComboBox);
        Field privilegeField = controller.getClass().getDeclaredField("privilegeCombo");
        privilegeField.setAccessible(true);
        Object privilege = privilegeField.get(controller);
        assertTrue("特权级别应为 FXComboBox", privilege instanceof FXComboBox);
        Field timeoutField = controller.getClass().getDeclaredField("messageTimeout");
        timeoutField.setAccessible(true);
        Object timeout = timeoutField.get(controller);
        assertTrue("消息超时应为 NumberTextField", timeout instanceof NumberTextField);
        assertEquals("消息超时默认值应为 2000ms", 2000L,
                ((Number) ((NumberTextField) timeout).getValue()).longValue());
        Field retriesField = controller.getClass().getDeclaredField("retries");
        retriesField.setAccessible(true);
        Object retries = retriesField.get(controller);
        assertTrue("重试次数应为 NumberTextField", retries instanceof NumberTextField);
        assertEquals("重试次数默认值应为 2", 2L,
                ((Number) ((NumberTextField) retries).getValue()).longValue());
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
