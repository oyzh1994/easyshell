package cn.oyzh.easyshell.ui.sqlite;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.sqlite.ShellSqliteTabPane;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import javafx.application.Platform;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * SQLite 坏视图导航回归测试。
 * <p>
 * 视图分组节点为异步加载，需等待视图节点就绪后再触发导航。
 *
 * @since 2026-11-04
 *
 * @author oyzh
 */
public class ShellSqliteBrokenViewNavigationTest {

    static {
        // 测试进程不会走应用启动流程，需要手动注册 JDBC Provider
        ShellJdbcDriverContext.initialize();
    }

    private AutoCloseable provider;

    @Before
    public void installProvider() throws Exception {
        // 隔离 registry 的 importCustom id 与默认 sqlite-3 不同，必须在创建连接时钉到真实 id/版本；
        // 改由 client(file) 调用 SqliteDriver.useTestProvider(connect)（旧无参调用会漏 pin 导致连接报 sqlite-3 未安装）
        // this.provider = SqliteDriver.useTestProvider();
    }

    @After
    public void restoreProvider() throws Exception {
        if (this.provider != null) {
            this.provider.close();
        }
    }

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
     * 执行broken视图OpensDesignerInstead记录Tab处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void brokenViewOpensDesignerInsteadOfRecordTab() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-broken-view-nav-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE VIEW broken_view AS SELECT * FROM missing_view_source");

            AtomicReference<ShellSqliteTreeView> treeRef = new AtomicReference<>();
            AtomicReference<RecordingTabPane> paneRef = new AtomicReference<>();
            CountDownLatch built = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    ShellSqliteTreeView treeView = new ShellSqliteTreeView();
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
            assertTrue("Broken view tree build timed out", built.await(20, TimeUnit.SECONDS));

            // 视图分组为异步加载，轮询等待视图节点就绪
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
            assertTrue("Broken view item not ready in time", ready.get());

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
            assertTrue("Broken view navigation timed out", done.await(20, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw new AssertionError("Broken view navigation failed", error.get());
            }
        } finally {
            client.close();
            Files.deleteIfExists(file);
        }
    }

    /**
     * 获取客户端
     *
     * @param file 文件
     * @return 处理结果
     */
    private ShellSqliteClient client(Path file) throws Exception {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.SQLITE);
        connect.setOsType(ShellPrototype.SQLITE);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("createIfMissing=true\nforeign_keys=true\n");
        this.provider = SqliteDriver.useTestProvider(connect);
        return new ShellSqliteClient(connect);
    }

    private static class RecordingTabPane extends ShellSqliteTabPane {

        private String designViewName;

        @Override
        public void openViewDesign(String viewName) {
            this.designViewName = viewName;
        }
    }
}
