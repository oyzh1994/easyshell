package cn.oyzh.easyshell.etcd;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.trees.etcd.folder.ShellEtcdFolderTreeItem;
import cn.oyzh.easyshell.trees.etcd.key.ShellEtcdKeyTreeItem;
import cn.oyzh.easyshell.trees.etcd.root.ShellEtcdRootTreeItem;
import javafx.application.Platform;
import javafx.scene.control.TreeItem;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcd键树集成测试（需本地 127.0.0.1:2379 运行 etcd，未运行则跳过）
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdTreeIntegrationTest {

    /**
     * 测试用键前缀
     */
    private final static String PREFIX = "easyshell-tree-test/";

    /**
     * 客户端
     */
    private ShellEtcdClient client;

    /**
     * 检查本地etcd是否可用
     *
     * @return 是否可用
     */
    private static boolean available() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", 2379), 800);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * 初始化
     */
    @Before
    public void setUp() {
        Assume.assumeTrue("本地 etcd(127.0.0.1:2379) 未运行，跳过集成测试", available());
        JavaFxToolkitSupport.ensureStarted();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCD);
        connect.setName("etcd-tree-test");
        connect.setHost("127.0.0.1:2379");
        this.client = new ShellEtcdClient(connect);
        this.client.start(3000);
        // 清理历史数据
        this.client.deletePrefix(PREFIX);
    }

    /**
     * 清理
     */
    @After
    public void tearDown() {
        if (this.client != null) {
            if (this.client.isConnected()) {
                try {
                    this.client.deletePrefix(PREFIX);
                } catch (Exception ignored) {
                }
            }
            this.client.close();
        }
    }

    /**
     * 校验键树按斜杠分组、排序及键节点信息
     *
     * @throws Throwable 异常
     */
    @Test
    public void treeGroupsKeysBySlash() throws Throwable {
        this.client.put(PREFIX + "a/b/c", "c-value".getBytes(), null);
        this.client.put(PREFIX + "a/d", "d-value".getBytes(), null);
        this.client.put(PREFIX + "x", "x-value".getBytes(), null);
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellEtcdTreeView treeView = new ShellEtcdTreeView();
                treeView.client(this.client);
                treeView.loadItems();
                ShellEtcdRootTreeItem root = treeView.root();
                assertNotNull(root);
                assertTrue(root.getKeyCount() >= 3);
                // 根节点下查找测试前缀对应的目录节点
                ShellEtcdFolderTreeItem folder = null;
                for (TreeItem<?> item : root.unfilteredChildren()) {
                    if (item instanceof ShellEtcdFolderTreeItem folderItem && PREFIX.equals(folderItem.prefix())) {
                        folder = folderItem;
                        break;
                    }
                }
                assertNotNull("未找到测试前缀目录节点", folder);
                // 目录下：a/ 目录 + x 键（按名称排序）
                List<TreeItem<?>> children = folder.unfilteredChildren();
                assertEquals(2, children.size());
                assertTrue(children.get(0) instanceof ShellEtcdFolderTreeItem);
                assertTrue(children.get(1) instanceof ShellEtcdKeyTreeItem);
                assertEquals(PREFIX + "x", ((ShellEtcdKeyTreeItem) children.get(1)).key());
                // a/ 目录下：b/ 目录 + d 键
                ShellEtcdFolderTreeItem aFolder = (ShellEtcdFolderTreeItem) children.get(0);
                assertEquals(PREFIX + "a/", aFolder.prefix());
                List<TreeItem<?>> aChildren = aFolder.unfilteredChildren();
                assertEquals(2, aChildren.size());
                assertTrue(aChildren.get(0) instanceof ShellEtcdFolderTreeItem);
                assertTrue(aChildren.get(1) instanceof ShellEtcdKeyTreeItem);
                // b/ 目录下：c 键
                ShellEtcdFolderTreeItem bFolder = (ShellEtcdFolderTreeItem) aChildren.get(0);
                assertEquals(PREFIX + "a/b/", bFolder.prefix());
                List<TreeItem<?>> bChildren = bFolder.unfilteredChildren();
                assertEquals(1, bChildren.size());
                ShellEtcdKeyTreeItem cKey = (ShellEtcdKeyTreeItem) bChildren.get(0);
                assertEquals(PREFIX + "a/b/c", cKey.key());
                // 查找与定位
                assertNotNull(treeView.findKeyItem(PREFIX + "a/b/c"));
                assertNull(treeView.findKeyItem(PREFIX + "not-exists"));
                // 重新加载
                treeView.reloadAll();
                assertNotNull(treeView.findKeyItem(PREFIX + "a/b/c"));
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
    }
}