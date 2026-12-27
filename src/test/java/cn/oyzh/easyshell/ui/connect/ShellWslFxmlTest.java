package cn.oyzh.easyshell.ui.connect;

import cn.oyzh.easyshell.controller.connect.wsl.ShellAddWslConnectController;
import cn.oyzh.easyshell.controller.connect.wsl.ShellUpdateWslConnectController;
import cn.oyzh.easyshell.tabs.wsl.ShellWslTabController;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * ShellWslFxmlTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-23
 */
public class ShellWslFxmlTest {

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
     * 验证WSL新增连接窗口FXML可加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void addWslConnectFxmlLoads() throws Throwable {
        FXMLResult result = load("/fxml/connect/wsl/shellAddWslConnect.fxml");
        assertTrue(result.getController() instanceof ShellAddWslConnectController);
        assertNotNull(((Parent) result.getNode()).lookup("#distribution"));
        assertNotNull(((Parent) result.getNode()).lookup("#workingDir"));
    }

    /**
     * 验证WSL修改连接窗口FXML可加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void updateWslConnectFxmlLoads() throws Throwable {
        FXMLResult result = load("/fxml/connect/wsl/shellUpdateWslConnect.fxml");
        assertTrue(result.getController() instanceof ShellUpdateWslConnectController);
        assertNotNull(((Parent) result.getNode()).lookup("#distribution"));
    }

    /**
     * 验证WSL终端标签页FXML可加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void wslTabFxmlLoads() throws Throwable {
        FXMLResult result = load("/tabs/wsl/shellWslTab.fxml");
        assertTrue(result.getController() instanceof ShellWslTabController);
        assertNotNull(((Parent) result.getNode()).lookup("#widget"));
    }

    private static FXMLResult load(String fxml) throws Throwable {
        AtomicReference<FXMLResult> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult loaded = FXMLLoaderExt.loadFromUrl(fxml);
                if (loaded != null && loaded.getNode() instanceof Parent parent) {
                    parent.applyCss();
                    parent.layout();
                }
                result.set(loaded);
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        assertNotNull(result.get());
        return result.get();
    }
}
