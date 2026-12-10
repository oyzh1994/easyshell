package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.tabs.dameng.view.ShellDamengViewDesignTabController;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦视图设计页「高级」Tab 隐藏只读/安全性选项的测试。
 * 达梦不支持 BEQUEATH（安全性）子句，这两个选项在 UI 上隐藏，避免误导用户。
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
     * 视图页正常加载且 controller 类型正确
     */
    @Test
    public void viewDesignPageLoads() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/dameng/view/shellDamengViewDesignTab.fxml");
                assertTrue(result.getController() instanceof ShellDamengViewDesignTabController);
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
     * 只读与安全性控件自身或所在行不可见
     */
    @Test
    public void readonlyAndSecurityTypeAreHidden() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/dameng/view/shellDamengViewDesignTab.fxml");
                Parent root = (Parent) result.getNode();
                Node readonly = root.lookup("#readonly");
                Node securityType = root.lookup("#securityType");
                assertNotNull("readonly checkbox not found", readonly);
                assertNotNull("securityType combo not found", securityType);
                assertTrue("readonly checkbox should be hidden", isHidden(readonly));
                assertTrue("securityType combo should be hidden", isHidden(securityType));
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("view design hidden check timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("readonly/securityType hidden assertion failed", error.get());
        }
    }

    /**
     * 节点自身或任一祖先不可见即视为隐藏
     */
    private static boolean isHidden(Node node) {
        Node current = node;
        while (current != null) {
            if (!current.isVisible() || !current.isManaged()) {
                return true;
            }
            if (!(current instanceof Parent)) {
                break;
            }
            current = ((Parent) current).getParent();
        }
        return false;
    }
}
