package cn.oyzh.easyshell.ui.access;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.access.object.AccessView;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.tabs.access.ShellAccessTabPane;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.trees.access.ShellAccessTreeView;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import javafx.application.Platform;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Access 损坏视图导航回归测试。
 * <p>
 * 视图列元数据读取失败时，打开记录应降级打开视图设计页，不能静默无反馈。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class ShellAccessBrokenViewNavigationTest {

    @Test
    public void brokenViewOpensDesignerInsteadOfRecordTab() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        Path file = Files.createTempFile("easyshell-access-broken-view-nav-", ".accdb");
        Files.delete(file);
        ShellAccessClient client = this.client(file);
        client.start(15000);
        try {
            AccessView view = new AccessView();
            view.setName("broken_view");
            view.setDefinition("SELECT id FROM missing_view_source");
            client.createView(new DBViewCreateParam<>(view));

            AtomicReference<ShellAccessTreeView> treeRef = new AtomicReference<>();
            AtomicReference<RecordingTabPane> paneRef = new AtomicReference<>();
            CountDownLatch built = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    ShellAccessTreeView treeView = new ShellAccessTreeView();
                    treeView.setClient(client);
                    RecordingTabPane tabPane = new RecordingTabPane();
                    tabPane.setClient(client);
                    tabPane.setTreeView(treeView);
                    treeView.setTabPane(tabPane);
                    treeView.root().loadChild();
                    treeRef.set(treeView);
                    paneRef.set(tabPane);
                } finally {
                    built.countDown();
                }
            });
            assertTrue("Access broken view tree build timed out", built.await(20, TimeUnit.SECONDS));

            AtomicBoolean ready = new AtomicBoolean(false);
            long deadline = System.currentTimeMillis() + 10_000;
            while (!ready.get() && System.currentTimeMillis() < deadline) {
                CountDownLatch step = new CountDownLatch(1);
                Platform.runLater(() -> {
                    try {
                        ready.set(treeRef.get().findViewItem("broken_view") != null);
                    } finally {
                        step.countDown();
                    }
                });
                step.await(5, TimeUnit.SECONDS);
                if (!ready.get()) {
                    Thread.sleep(100);
                }
            }
            assertTrue("Access broken view item not ready in time", ready.get());

            AtomicReference<Throwable> error = new AtomicReference<>();
            CountDownLatch done = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    RecordingTabPane tabPane = paneRef.get();
                    tabPane.openViewRecord("broken_view");
                    assertEquals("broken_view", tabPane.designViewName);
                    assertFalse(tabPane.getTabs().stream()
                            .anyMatch(tab -> tab instanceof ShellDBRecordTab));
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    done.countDown();
                }
            });
            assertTrue("Access broken view navigation timed out", done.await(20, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw new AssertionError("Access broken view navigation failed", error.get());
            }
        } finally {
            client.close();
            Files.deleteIfExists(file);
        }
    }

    private ShellAccessClient client(Path file) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ACCESS);
        connect.setName("access-ui-it-" + file.getFileName());
        connect.setHost(file.toAbsolutePath().normalize().toString());
        connect.setOsType(ShellPrototype.ACCESS);
        connect.setConnectTimeOut(15);
        connect.setEnvironment("createIfMissing=true");
        ShellDBProviderConfig.select(connect, "ucanaccess", "5.4.0", "remote");
        return new ShellAccessClient(connect);
    }

    private static class RecordingTabPane extends ShellAccessTabPane {

        private String designViewName;

        @Override
        public void openViewDesign(String viewName) {
            this.designViewName = viewName;
        }
    }
}
