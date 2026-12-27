package cn.oyzh.easyshell.ui.sqlite;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewTreeItem;
import javafx.application.Platform;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * SQLite 视图字段列表刷新回归测试。
 *
 * @since 2026-11-04
 *
 * @author oyzh
 */
public class ShellSqliteViewColumnsRefreshTest {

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
     * 执行视图ColumnsReflectDefinitionChangesWithoutReloading树处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void viewColumnsReflectDefinitionChangesWithoutReloadingTree() throws Throwable {
        Path file = Files.createTempFile("easyshell-sqlite-view-columns-refresh-", ".db");
        Files.delete(file);
        ShellSqliteClient client = this.client(file);
        client.start();
        try {
            client.executeSqlSimple(null, null, "CREATE TABLE item (id INTEGER PRIMARY KEY, name TEXT)");
            client.executeSqlSimple(null, null, "CREATE VIEW item_view AS SELECT id, name FROM item");

            AtomicReference<Throwable> error = new AtomicReference<>();
            CountDownLatch done = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    ShellSqliteTreeView treeView = new ShellSqliteTreeView();
                    treeView.setClient(client);
                    treeView.root().loadChild();
                    ShellSqliteViewTreeItem item = treeView.findViewItem("item_view");
                    assertNotNull(item);
                    assertEquals(2, item.columns().size());

                    client.executeSqlSimple(null, null, "DROP VIEW item_view");
                    client.executeSqlSimple(null, null, "CREATE VIEW item_view AS SELECT id FROM item");
                    assertEquals(1, item.columns().size());
                    assertNotNull(item.columns().column("id"));
                    assertFalse(item.columns().columnNames().contains("name"));
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    done.countDown();
                }
            });
            assertTrue("View columns refresh test timed out", done.await(20, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw new AssertionError("View columns refresh test failed", error.get());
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
}
