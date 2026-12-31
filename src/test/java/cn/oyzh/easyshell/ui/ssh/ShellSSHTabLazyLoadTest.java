package cn.oyzh.easyshell.ui.ssh;

import cn.oyzh.easyshell.tabs.ssh.ShellSSHTabController;
import cn.oyzh.easyshell.tabs.ssh.ShellSSHProcessTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * SSH 懒加载页签回归测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellSSHTabLazyLoadTest {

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
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 验证未点击时容器等页签资源不会加载
     *
     * @throws Throwable 异常
     */
    @Test
    public void heavyTabsStayUnloadedUntilSelected() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/ssh/shellSSHTab2.fxml");
                FXTabPane tabPane = (FXTabPane) result.getNode();
                ShellSSHTabController controller = (ShellSSHTabController) result.getController();
                assertNotNull(tabPane);
                assertNotNull(controller);
                assertEquals(6, tabPane.getTabs().size());
                assertNull(field(controller, "serverTabController"));
                assertNull(field(controller, "containerTabController"));
                assertNull(field(controller, "monitorTabController"));
                assertNull(field(controller, "processTabController"));
                assertNull(field(controller, "configTabController"));
                for (String name : new String[]{"serverTab", "containerTab", "monitorTab", "processTab", "configTab"}) {
                    FXTab tab = (FXTab) field(controller, name);
                    assertNotNull(tab);
                    assertNull(tab.getContent());
                }
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("SSH lazy tab test timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("SSH lazy tab test failed", error.get());
        }
    }

    /**
     * 验证选中占位页签后延迟加载且不触发监听器异常
     *
     * @throws Throwable 异常
     */
    @Test
    public void selectingPlaceholderLoadsTabLater() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/ssh/shellSSHTab2.fxml");
                FXTabPane tabPane = (FXTabPane) result.getNode();
                ShellSSHTabController controller = (ShellSSHTabController) result.getController();
                controller.onTabInit(new FXTab());
                Platform.setImplicitExit(false);
                Stage stage = new Stage();
                stage.setScene(new Scene(tabPane, 800, 600));
                stage.show();
                FXTab processTab = (FXTab) field(controller, "processTab");
                tabPane.getSelectionModel().select(processTab);
                Platform.runLater(() -> {
                    try {
                        assertNotNull(field(controller, "processTabController"));
                        assertTrue(tabPane.getTabs().stream().noneMatch(tab -> tab == processTab));
                        assertEquals(6, tabPane.getTabs().size());
                        if (field(controller, "processTabController") instanceof ShellSSHProcessTabController processController) {
                            processController.closeRefreshTask();
                        }
                    } catch (Throwable ex) {
                        error.set(ex);
                    } finally {
                        stage.close();
                        done.countDown();
                    }
                });
            } catch (Throwable ex) {
                error.set(ex);
                done.countDown();
            }
        });
        assertTrue("SSH lazy tab selection test timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("SSH lazy tab selection test failed", error.get());
        }
    }

    /**
     * 验证各懒加载页签的 FXML 均可正常装载
     *
     * @throws Throwable 异常
     */
    @Test
    public void lazyTabFxmlLoads() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                String[] urls = {
                        "/tabs/ssh/server/shellSSHServerTab.fxml",
                        "/tabs/ssh/container/shellSSHContainerTab.fxml",
                        "/tabs/ssh/shellSSHMonitorTab.fxml",
                        "/tabs/ssh/shellSSHProcessTab.fxml",
                        "/tabs/ssh/config/shellSSHConfigTab.fxml"
                };
                for (String url : urls) {
                    FXMLResult result = FXMLLoaderExt.loadFromUrl(url);
                    assertNotNull(url, result.getNode());
                    assertNotNull(url, result.getController());
                }
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("SSH lazy tab FXML load timed out", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("SSH lazy tab FXML load failed", error.get());
        }
    }

    /**
     * 获取字段值
     *
     * @param target    目标对象
     * @param fieldName 字段名
     * @return 字段值
     * @throws Exception 异常
     */
    private static Object field(Object target, String fieldName) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(target);
    }
}
