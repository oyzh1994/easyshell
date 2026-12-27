package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.easyshell.tabs.dameng.view.ShellDamengViewAdvancedController;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTabController;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Parent;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 达梦视图设计页复用统一设计页，并通过方言高级面板恢复只读模式。
 * 达梦不支持 Oracle 的 BEQUEATH，因此高级面板不展示安全性类型；公共注释页签始终保留。
 *
 * @author oyzh
 * @since 2026-12-10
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

    /**
     * 达梦高级面板只提供只读选项，并正确读写 DBView.updatable
     */
    @Test
    public void advancedReadOnlyPanelLoadsAndApplies() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/dameng/view/shellDamengViewAdvanced.fxml");
                assertNotNull("readonly checkbox not found", ((Parent) result.getNode()).lookup("#readonly"));
                assertTrue(result.getController() instanceof ShellDamengViewAdvancedController);

                ShellDamengViewAdvancedController controller = (ShellDamengViewAdvancedController) result.getController();
                Field field = ShellDamengViewAdvancedController.class.getDeclaredField("readonly");
                field.setAccessible(true);
                FXCheckBox readonly = (FXCheckBox) field.get(controller);

                DBView view = new DamengView();
                view.setUpdatable(false);
                controller.init(null, view, false);
                assertTrue("只读视图应勾选只读", readonly.isSelected());

                readonly.setSelected(false);
                controller.apply(view);
                assertTrue("取消只读后视图应可更新", view.isUpdatable());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("advanced panel check timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("advanced panel assertion failed", error.get());
        }
    }
}
