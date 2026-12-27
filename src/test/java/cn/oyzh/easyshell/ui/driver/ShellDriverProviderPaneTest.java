package cn.oyzh.easyshell.ui.driver;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.fx.driver.ShellDriverProviderPane;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 驱动选择面板的行为测试。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class ShellDriverProviderPaneTest {

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        Assert.assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 扩展协议只保留「自动」一项，且不在连接上写 JDBC 的驱动选择。
     */
    @Test
    public void protocolPaneOnlyHasAuto() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellDriverProviderPane pane = new ShellDriverProviderPane();
                pane.setProtocol("zookeeper");
                FXComboBox<ShellDriverProviderPane.ProviderSelection> combo = combo(pane);
                Assert.assertEquals(1, combo.getItems().size());
                Assert.assertTrue(combo.getItems().getFirst().isAuto());
                ShellConnect connect = new ShellConnect();
                pane.applyTo(connect);
                Assert.assertNull(ShellDBProviderConfig.driverId(connect));
                Assert.assertNull(ShellDBProviderConfig.driverVersion(connect));
                // 表单里的 protocol 属性能被 FXMLLoader 识别
                FXMLResult result = FXMLLoaderExt.loadFromUrl(
                        "/fxml/connect/zk/shellAddZKConnect.fxml");
                Assert.assertNotNull(result.getController());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        Assert.assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    /**
     * mosh 的新增/编辑表单也能加载驱动面板（外置 protobuf 后必须能引导安装）。
     */
    @Test
    public void moshConnectFormsLoadWithDriverPane() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult add = FXMLLoaderExt.loadFromUrl(
                        "/fxml/connect/mosh/shellAddMoshConnect.fxml");
                Assert.assertNotNull(add.getController());
                FXMLResult update = FXMLLoaderExt.loadFromUrl(
                        "/fxml/connect/mosh/shellUpdateMoshConnect.fxml");
                Assert.assertNotNull(update.getController());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        Assert.assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    /**
     * 扩展协议只有「自动」一项，装了驱动就不能再提示「尚未安装」。
     */
    @Test
    public void installedProtocolDoesNotShowMissingHint() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellDriverProviderPane installed = new ShellDriverProviderPane() {
                    @Override
                    protected boolean protocolDriverInstalled() {
                        return true;
                    }
                };
                installed.setProtocol("zookeeper");
                Assert.assertFalse(emptyLabel(installed).isVisible());

                ShellDriverProviderPane missing = new ShellDriverProviderPane() {
                    @Override
                    protected boolean protocolDriverInstalled() {
                        return false;
                    }
                };
                missing.setProtocol("zookeeper");
                FXLabel label = emptyLabel(missing);
                Assert.assertTrue(label.isVisible());
                Assert.assertTrue(label.getText(), label.getText().contains("zookeeper"));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        Assert.assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    /**
     * 读取面板内部的「尚未安装」提示标签。
     *
     * @param pane 面板
     * @return 提示标签
     * @throws Exception 反射失败
     */
    private FXLabel emptyLabel(ShellDriverProviderPane pane) throws Exception {
        Field field = ShellDriverProviderPane.class.getDeclaredField("emptyLabel");
        field.setAccessible(true);
        return (FXLabel) field.get(pane);
    }

    /**
     * 读取面板内部的版本下拉框。
     *
     * @param pane 面板
     * @return 下拉框
     * @throws Exception 反射失败
     */
    @SuppressWarnings("unchecked")
    private FXComboBox<ShellDriverProviderPane.ProviderSelection> combo(
            ShellDriverProviderPane pane) throws Exception {
        Field field = ShellDriverProviderPane.class.getDeclaredField("combo");
        field.setAccessible(true);
        return (FXComboBox<ShellDriverProviderPane.ProviderSelection>) field.get(pane);
    }
}
