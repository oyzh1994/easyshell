package cn.oyzh.easyshell.ui.login;

import cn.oyzh.easyshell.controller.login.ShellAddLoginScriptController;
import cn.oyzh.easyshell.controller.login.ShellUpdateLoginScriptController;
import cn.oyzh.easyshell.domain.ShellLoginScript;
import cn.oyzh.easyshell.fx.login.ShellLoginScriptProviderPane;
import cn.oyzh.easyshell.fx.login.ShellLoginScriptTableView;
import cn.oyzh.fx.plus.gui.text.field.HighlightTextField;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.application.Platform;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.scene.control.TableView;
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
 * 登录脚本弹窗与配置面板 FXML 装载测试。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellLoginScriptFxmlTest {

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
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 添加登录脚本弹窗可加载并绑定字段
     */
    @Test
    public void addDialogLoads() throws Exception {
        FXMLResult result = this.load("/fxml/login/shellAddLoginScript.fxml");
        assertTrue(result.getController() instanceof ShellAddLoginScriptController);
        assertDialogFields(result.getController());
        assertNotNull(ShellAddLoginScriptController.class.getDeclaredMethod("add"));
    }

    /**
     * 修改登录脚本弹窗可加载并绑定字段
     */
    @Test
    public void updateDialogLoads() throws Exception {
        FXMLResult result = this.load("/fxml/login/shellUpdateLoginScript.fxml");
        assertTrue(result.getController() instanceof ShellUpdateLoginScriptController);
        assertDialogFields(result.getController());
        assertNotNull(ShellUpdateLoginScriptController.class.getDeclaredMethod("update"));
    }

    /**
     * 全部连接表单均绑定登录脚本配置面板
     *
     * @throws Exception 异常
     */
    @Test
    public void connectFormsBindLoginScriptPane() throws Exception {
        String[][] forms = {
                {"ssh", "SSH"}, {"local", "Local"}, {"telnet", "Telnet"}, {"serial", "Serial"},
                {"mosh", "Mosh"}, {"rlogin", "RLogin"}, {"rsh", "Rsh"}, {"ipmi", "Ipmi"}
        };
        for (String[] form : forms) {
            for (String action : new String[]{"Add", "Update"}) {
                String path = "/fxml/connect/" + form[0] + "/shell" + action + form[1] + "Connect.fxml";
                FXMLResult result = this.load(path);
                Field field = result.getController().getClass().getDeclaredField("loginScriptPane");
                field.setAccessible(true);
                assertTrue(path + " 应绑定登录脚本配置面板",
                        field.get(result.getController()) instanceof ShellLoginScriptProviderPane);
            }
        }
    }

    /**
     * 登录脚本弹窗可正常显示并可重复打开（加载皮肤、关闭后再次打开）
     *
     * @throws Exception 异常
     */
    @Test
    public void dialogsShowAndReopen() throws Exception {
        this.runFx(() -> {
            this.showAndClose(ShellAddLoginScriptController.class);
            this.showAndClose(ShellAddLoginScriptController.class);
            this.showAndClose(ShellUpdateLoginScriptController.class);
            this.showAndClose(ShellUpdateLoginScriptController.class);
        });
    }

    /**
     * 显示弹窗并在展示后立即关闭，校验弹窗可正常完成加载与关闭
     *
     * @param controllerClass 控制器类
     */
    private void showAndClose(Class<?> controllerClass) {
        StageAdapter adapter = StageManager.parseStage(controllerClass, null);
        if (controllerClass == ShellUpdateLoginScriptController.class) {
            adapter.setProp("loginScript", new ShellLoginScript());
        }
        Platform.runLater(adapter::close);
        adapter.showAndWait();
        assertTrue(!adapter.isShowing());
    }

    /**
     * 登录脚本配置面板可构造并包含特征/内容/状态三列
     */
    @Test
    public void providerPaneLoads() throws Exception {
        this.runFx(() -> {
            ShellLoginScriptProviderPane pane = new ShellLoginScriptProviderPane();
            Field tableField = ShellLoginScriptProviderPane.class.getDeclaredField("scriptTableView");
            tableField.setAccessible(true);
            Object tableValue = tableField.get(pane);
            assertTrue(tableValue instanceof ShellLoginScriptTableView);
            TableView<?> table = (TableView<?>) tableValue;
            assertEquals(4, table.getColumns().size());
            assertEquals("patternDisplay", ((FXTableColumn) table.getColumns().get(0)).getValueName());
            assertEquals("contentDisplay", ((FXTableColumn) table.getColumns().get(1)).getValueName());
            assertEquals("sendEnterStatus", ((FXTableColumn) table.getColumns().get(2)).getValueName());
            assertEquals("enabledStatus", ((FXTableColumn) table.getColumns().get(3)).getValueName());
            assertNotNull(pane.getItems());
            assertTrue(pane.getItems().isEmpty());
        });
    }

    /**
     * 校验弹窗字段绑定
     *
     * @param controller 控制器
     * @throws Exception 异常
     */
    private static void assertDialogFields(Object controller) throws Exception {
        Field pattern = controller.getClass().getDeclaredField("pattern");
        pattern.setAccessible(true);
        assertTrue(pattern.get(controller) instanceof HighlightTextField);
        Field content = controller.getClass().getDeclaredField("content");
        content.setAccessible(true);
        assertTrue(content.get(controller) instanceof FXTextArea);
        Field sendEnter = controller.getClass().getDeclaredField("sendEnter");
        sendEnter.setAccessible(true);
        assertTrue(sendEnter.get(controller) instanceof FXToggleSwitch);
        assertTrue("发送回车默认开启", ((FXToggleSwitch) sendEnter.get(controller)).isSelected());
    }

    /**
     * 加载 FXML
     *
     * @param path 资源路径
     * @return 加载结果
     * @throws Exception 异常
     */
    private FXMLResult load(String path) throws Exception {
        AtomicReference<FXMLResult> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(FXMLLoaderExt.loadFromUrl(path));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("FXML load timed out", latch.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
        return result.get();
    }

    /**
     * 在 JavaFX 线程执行
     *
     * @param action 操作
     * @throws Exception 异常
     */
    private void runFx(ThrowingRunnable action) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("JavaFX action timed out", latch.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 可抛异常操作
     */
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
