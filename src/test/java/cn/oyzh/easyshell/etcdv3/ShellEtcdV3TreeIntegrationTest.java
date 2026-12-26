package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Lease;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeItem;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.easyshell.trees.etcdv3.auth.ShellEtcdV3AuthTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.folder.ShellEtcdV3FolderTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.folder.ShellEtcdV3FolderTreeItemValue;
import cn.oyzh.easyshell.trees.etcdv3.key.ShellEtcdV3KeyTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.key.ShellEtcdV3KeyTreeItemValue;
import cn.oyzh.easyshell.trees.etcdv3.keys.ShellEtcdV3KeysTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.query.ShellEtcdV3QueriesTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.server.ShellEtcdV3ServerTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.terminal.ShellEtcdV3TerminalTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.root.ShellEtcdV3RootTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.plus.gui.svg.glyph.TimeSVGGlyph;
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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * etcdv3键树集成测试（需本地 127.0.0.1:2379 运行 etcdv3，未运行则跳过）
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3TreeIntegrationTest {

    /**
     * 测试用键前缀
     */
    private final static String PREFIX = "easyshell-tree-test/";

    /**
     * 客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 检查本地etcdv3是否可用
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
        Assume.assumeTrue("本地 etcdv3(127.0.0.1:2379) 未运行，跳过集成测试", available());
        JavaFxToolkitSupport.ensureStarted();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCDV3);
        connect.setName("etcdv3-tree-test");
        connect.setHost("127.0.0.1:2379");
        this.client = new ShellEtcdV3Client(connect);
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
                ShellEtcdV3TreeView treeView = new ShellEtcdV3TreeView();
                treeView.client(this.client);
                treeView.loadItems();
                ShellEtcdV3RootTreeItem root = treeView.root();
                assertNotNull(root);
                // 对齐 ZK：根节点下为键空间/查询/用户/终端/服务分类节点
                List<TreeItem<?>> rootChildren = root.unfilteredChildren();
                assertEquals(5, rootChildren.size());
                assertTrue(rootChildren.get(0) instanceof ShellEtcdV3KeysTreeItem);
                assertTrue(rootChildren.get(1) instanceof ShellEtcdV3QueriesTreeItem);
                assertTrue(rootChildren.get(2) instanceof ShellEtcdV3AuthTreeItem);
                assertTrue(rootChildren.get(3) instanceof ShellEtcdV3TerminalTreeItem);
                assertTrue(rootChildren.get(4) instanceof ShellEtcdV3ServerTreeItem);
                ShellEtcdV3AuthTreeItem authItem = root.getAuthChild();
                assertNotNull(authItem);
                assertEquals(ShellI18nHelper.etcdv3AuthNode(), authItem.getValue().name());
                assertNotNull(authItem.getMenuItems());
                assertFalse(authItem.getMenuItems().isEmpty());
                ShellEtcdV3KeysTreeItem keysItem = root.getKeysChild();
                assertNotNull(keysItem);
                // 默认不展开键空间，但仍加载键总数
                assertFalse(keysItem.isExpanded());
                assertTrue(keysItem.isLoaded());
                assertTrue(root.getKeyCount() >= 3);
                // 键空间分类节点下查找测试前缀对应的目录节点
                ShellEtcdV3FolderTreeItem folder = null;
                for (TreeItem<?> item : keysItem.unfilteredChildren()) {
                    if (item instanceof ShellEtcdV3FolderTreeItem folderItem && PREFIX.equals(folderItem.prefix())) {
                        folder = folderItem;
                        break;
                    }
                }
                assertNotNull("未找到测试前缀目录节点", folder);
                // 目录下：a/ 目录 + x 键（按名称排序）
                List<TreeItem<?>> children = folder.unfilteredChildren();
                assertEquals(2, children.size());
                assertTrue(children.get(0) instanceof ShellEtcdV3FolderTreeItem);
                assertTrue(children.get(1) instanceof ShellEtcdV3KeyTreeItem);
                assertEquals(PREFIX + "x", ((ShellEtcdV3KeyTreeItem) children.get(1)).key());
                // a/ 目录下：b/ 目录 + d 键
                ShellEtcdV3FolderTreeItem aFolder = (ShellEtcdV3FolderTreeItem) children.get(0);
                assertEquals(PREFIX + "a/", aFolder.prefix());
                List<TreeItem<?>> aChildren = aFolder.unfilteredChildren();
                assertEquals(2, aChildren.size());
                assertTrue(aChildren.get(0) instanceof ShellEtcdV3FolderTreeItem);
                assertTrue(aChildren.get(1) instanceof ShellEtcdV3KeyTreeItem);
                // b/ 目录下：c 键
                ShellEtcdV3FolderTreeItem bFolder = (ShellEtcdV3FolderTreeItem) aChildren.get(0);
                assertEquals(PREFIX + "a/b/", bFolder.prefix());
                List<TreeItem<?>> bChildren = bFolder.unfilteredChildren();
                assertEquals(1, bChildren.size());
                ShellEtcdV3KeyTreeItem cKey = (ShellEtcdV3KeyTreeItem) bChildren.get(0);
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

    /**
     * 校验新增键保存后刷新可立即在键空间找到并自动展开父目录
     *
     * @throws Throwable 异常
     */
    @Test
    public void newlyAddedKeyVisibleAfterReloadAndSelect() throws Throwable {
        this.client.put(PREFIX + "existing", "1".getBytes(), null);
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellEtcdV3TreeView treeView = new ShellEtcdV3TreeView();
                treeView.client(this.client);
                treeView.loadItems();
                assertNotNull(treeView.findKeyItem(PREFIX + "existing"));
                // 模拟键标签页保存后：写入新键 -> reloadAll -> selectKey
                String newKey = PREFIX + "new/nested/key";
                this.client.put(newKey, "v".getBytes(), null);
                treeView.reloadAll();
                treeView.selectKey(newKey);

                ShellEtcdV3TreeItem<?> added = treeView.findKeyItem(newKey);
                assertNotNull("新增键未出现在键空间", added);
                ShellEtcdV3KeysTreeItem keysItem = treeView.root().getKeysChild();
                assertNotNull(keysItem);
                assertTrue(keysItem.isExpanded());
                assertTrue("键总数未刷新", keysItem.getKeyCount() >= 2);
                // 新键路径上的父目录必须全部展开，否则键仍不可见
                TreeItem<?> parent = added.getParent();
                while (parent instanceof ShellEtcdV3FolderTreeItem folder) {
                    assertTrue("目录未展开: " + folder.prefix(), folder.isExpanded());
                    parent = parent.getParent();
                }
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

    /**
     * 校验目录/键节点展示对齐zookeeper：名称精简、数量、路径显示、键与目录重合时合并
     *
     * @throws Throwable 异常
     */
    @Test
    public void nodeDisplayAlignedWithZookeeper() throws Throwable {
        this.client.put(PREFIX + "a", "a-value".getBytes(), null);
        this.client.put(PREFIX + "a/b/c", "c-value".getBytes(), null);
        this.client.put(PREFIX + "a/d", "d-value".getBytes(), null);
        this.client.put(PREFIX + "x", "x-value".getBytes(), null);
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellEtcdV3TreeView treeView = new ShellEtcdV3TreeView();
                treeView.client(this.client);
                treeView.loadItems();
                ShellEtcdV3KeysTreeItem keysItem = treeView.root().getKeysChild();
                assertNotNull(keysItem);
                ShellEtcdV3FolderTreeItem folder = null;
                for (TreeItem<?> item : keysItem.unfilteredChildren()) {
                    if (item instanceof ShellEtcdV3FolderTreeItem folderItem && PREFIX.equals(folderItem.prefix())) {
                        folder = folderItem;
                        break;
                    }
                }
                assertNotNull("未找到测试前缀目录节点", folder);
                // 目录显示名称仅为最后一段，路径去掉多余的尾部斜杠
                assertEquals("easyshell-tree-test", folder.displayName());
                assertEquals("easyshell-tree-test", folder.path());
                assertEquals(4, folder.keyCount());
                ShellEtcdV3FolderTreeItemValue folderValue = folder.getValue();
                boolean showNodePath = ShellSettingStore.SETTING.isShowNodePath();
                assertEquals(showNodePath ? folder.path() : folder.displayName(), folderValue.name());
                assertEquals("(4)", folderValue.extra());

                // a 键与 a/ 目录重合，合并为同一个目录节点，不再出现重复的 a 节点
                List<TreeItem<?>> children = folder.unfilteredChildren();
                assertEquals(2, children.size());
                ShellEtcdV3FolderTreeItem aFolder = (ShellEtcdV3FolderTreeItem) children.get(0);
                assertEquals(PREFIX + "a/", aFolder.prefix());
                assertEquals("a", aFolder.displayName());
                assertTrue(aFolder.hasKey());
                assertEquals(PREFIX + "a", aFolder.key());
                assertEquals(3, aFolder.keyCount());
                assertEquals("(3)", ((ShellEtcdV3FolderTreeItemValue) aFolder.getValue()).extra());
                assertSame(aFolder, treeView.findKeyItem(PREFIX + "a"));
                List<TreeItem<?>> aChildren = aFolder.unfilteredChildren();
                assertEquals(2, aChildren.size());
                assertTrue(aChildren.get(0) instanceof ShellEtcdV3FolderTreeItem);
                assertTrue(aChildren.get(1) instanceof ShellEtcdV3KeyTreeItem);
                assertEquals(PREFIX + "a/d", ((ShellEtcdV3KeyTreeItem) aChildren.get(1)).key());
                assertEquals("d", ((ShellEtcdV3KeyTreeItem) aChildren.get(1)).displayName());
                ShellEtcdV3FolderTreeItem bFolder = (ShellEtcdV3FolderTreeItem) aChildren.get(0);
                assertEquals("b", bFolder.displayName());
                assertEquals(1, bFolder.keyCount());
                ShellEtcdV3KeyTreeItem cKey = (ShellEtcdV3KeyTreeItem) bFolder.unfilteredChildren().get(0);
                assertEquals("c", cKey.displayName());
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

    /**
     * 校验带租约的键使用临时节点图标（对齐zookeeper临时节点标识）
     *
     * @throws Throwable 异常
     */
    @Test
    public void leaseKeyUsesLeaseGlyph() throws Throwable {
        ShellEtcdV3Lease lease = this.client.grantLease(60);
        String key = PREFIX + "lease-key";
        this.client.put(key, "v".getBytes(), lease.getId());
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                ShellEtcdV3TreeView treeView = new ShellEtcdV3TreeView();
                treeView.client(this.client);
                treeView.loadItems();
                ShellEtcdV3TreeItem<?> item = treeView.findKeyItem(key);
                assertNotNull(item);
                assertTrue(item.hasLease());
                ShellEtcdV3KeyTreeItemValue value = (ShellEtcdV3KeyTreeItemValue) item.getValue();
                assertTrue(value.graphic() instanceof TimeSVGGlyph);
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