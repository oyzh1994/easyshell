package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController;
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
 * 达梦视图设计页复用统一设计页。
 * 达梦没有方言高级特性，因此高级特性页签由公共控制器按 ShellViewTarget 动态移除；
 * 公共注释页签则始终保留。
 */
public class DamengViewAdvancedHiddenTest {

    /**
     * 启动 JavaFX
     */
    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 统一视图页正常加载且 controller 类型正确
     */
    @Test
    public void viewDesignPageLoads() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/view/shellDBViewDesignTab.fxml");
                assertTrue(result.getController() instanceof ShellDBViewDesignTabController);
                assertNotNull(result.getNode());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("view design page FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("view design page FXML load failed", error.get());
        }
    }

    /**
     * 公共注释页签存在，所有 JDBC 方言都保留该页签
     */
    @Test
    public void commentTabIsPresent() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/view/shellDBViewDesignTab.fxml");
                Parent root = (Parent) result.getNode();
                assertNotNull("comment editor not found", root.lookup("#comment"));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("comment tab check timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("comment tab assertion failed", error.get());
        }
    }
}
