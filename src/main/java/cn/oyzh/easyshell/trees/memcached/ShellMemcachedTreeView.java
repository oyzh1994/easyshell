package cn.oyzh.easyshell.trees.memcached;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.tabs.memcached.ShellMemcachedTabPane;
import cn.oyzh.easyshell.tabs.memcached.query.ShellMemcachedQueryTab;
import cn.oyzh.easyshell.trees.memcached.keys.ShellMemcachedKeysTreeItem;
import cn.oyzh.easyshell.trees.memcached.query.ShellMemcachedQueriesTreeItem;
import cn.oyzh.easyshell.trees.memcached.query.ShellMemcachedQueryTreeItem;
import cn.oyzh.easyshell.trees.memcached.root.ShellMemcachedRootTreeItem;
import cn.oyzh.easyshell.util.memcached.ShellMemcachedViewFactory;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeCell;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeLifeCycle;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.util.Callback;

/**
 * memcached键树视图
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedTreeView extends RichTreeView implements NodeLifeCycle {

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 标签页面板
     */
    private ShellMemcachedTabPane tabPane;

    /**
     * 设置memcached客户端
     *
     * @param client memcached客户端
     */
    public void client(ShellMemcachedClient client) {
        this.client = client;
        FXUtil.runWait(() -> {
            if (!(super.root() instanceof ShellMemcachedRootTreeItem)) {
                this.setRoot(new ShellMemcachedRootTreeItem(this));
            }
        });
    }

    /**
     * 获取memcached客户端
     *
     * @return memcached客户端
     */
    public ShellMemcachedClient client() {
        return this.client;
    }

    /**
     * 获取shell连接信息
     *
     * @return shell连接信息
     */
    public ShellConnect connect() {
        return this.client.getShellConnect();
    }

    /**
     * 获取标签页面板
     *
     * @return 标签页面板
     */
    public ShellMemcachedTabPane getTabPane() {
        return tabPane;
    }

    /**
     * 设置标签页面板
     *
     * @param tabPane 标签页面板
     */
    public void setTabPane(ShellMemcachedTabPane tabPane) {
        this.tabPane = tabPane;
    }

    @Override
    protected void initTreeView() {
        this.setCellFactory((Callback<TreeView<?>, TreeCell<?>>) param -> new RichTreeCell<>());
        super.initTreeView();
    }

    @Override
    public ShellMemcachedTreeItemFilter getItemFilter() {
        if (this.itemFilter == null) {
            this.itemFilter = new ShellMemcachedTreeItemFilter();
        }
        return (ShellMemcachedTreeItemFilter) this.itemFilter;
    }

    @Override
    public ShellMemcachedRootTreeItem root() {
        return (ShellMemcachedRootTreeItem) super.root();
    }

    /**
     * 加载键树
     */
    public void loadItems() {
        FXUtil.runWait(this::disable);
        try {
            this.root().loadChild();
            this.root().expend();
            ShellMemcachedKeysTreeItem keysItem = this.root().getKeysChild();
            if (keysItem != null) {
                keysItem.loadChild();
            }
        } finally {
            FXUtil.runWait(this::enable);
        }
    }

    /**
     * 重新加载全部键
     */
    public void reloadAll() {
        FXUtil.runWait(this::disable);
        try {
            ShellMemcachedRootTreeItem root = this.root();
            ShellMemcachedKeysTreeItem keysItem = root == null ? null : root.getKeysChild();
            if (keysItem != null) {
                keysItem.reloadChild();
                FXUtil.runWait(() -> {
                    root.expend();
                    keysItem.refresh();
                });
            } else {
                root.reloadChild();
                root.expend();
            }
        } finally {
            FXUtil.runWait(this::enable);
        }
    }

    /**
     * 异步重新加载全部键
     */
    public void reloadAllAsync() {
        this.reloadAllAsync(null);
    }

    /**
     * 异步重新加载全部键
     *
     * @param selectKey 加载完成后需要选中的键（可为null）
     */
    public void reloadAllAsync(String selectKey) {
        BackgroundService.submit(() -> {
            try {
                this.reloadAll();
                if (StringUtil.isNotEmpty(selectKey)) {
                    this.selectKey(selectKey);
                }
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 查找键节点
     *
     * @param key 键
     * @return 键节点
     */
    public ShellMemcachedTreeItem<?> findKeyItem(String key) {
        if (StringUtil.isEmpty(key)) {
            return null;
        }
        for (TreeItem<?> item : this.getAllItem()) {
            if (item instanceof ShellMemcachedTreeItem<?> treeItem && key.equals(treeItem.key())) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 选中键节点
     *
     * @param key 键
     */
    public void selectKey(String key) {
        FXUtil.runWait(() -> {
            ShellMemcachedTreeItem<?> item = this.findKeyItem(key);
            if (item != null) {
                TreeItem<?> parent = item.getParent();
                while (parent != null) {
                    if (parent instanceof RichTreeItem<?> richItem) {
                        richItem.expend();
                    }
                    parent = parent.getParent();
                }
                FXUtil.runPulse(() -> this.selectAndScroll(item));
            }
        });
    }

    /**
     * 新增键
     */
    public void addKey() {
        if (this.client == null || !this.client.isConnected()) {
            return;
        }
        if (this.connect().isReadonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        StageAdapter adapter = ShellMemcachedViewFactory.addKey(this.client);
        if (adapter == null) {
            return;
        }
        String addedKey = adapter.getProp("addedKey");
        if (StringUtil.isEmpty(addedKey)) {
            return;
        }
        this.reloadAllAsync(addedKey);
        MessageBox.okToast(cn.oyzh.i18n.I18nHelper.operationSuccess(), this.getWindow());
    }

    /**
     * 打开键标签页
     *
     * @param item 键节点
     */
    public void openKey(ShellMemcachedTreeItem<?> item) {
        if (this.tabPane != null && item != null && item.key() != null) {
            this.tabPane.openKey(item);
        }
    }

    /**
     * 刷新键标签页的TTL展示
     *
     * @param key 键
     */
    public void refreshKeyTtl(String key) {
        if (this.tabPane != null) {
            this.tabPane.refreshKeyTtl(key);
        }
    }

    /**
     * 重新加载键标签页的数据
     *
     * @param key 键
     */
    public void refreshKeyData(String key) {
        if (this.tabPane != null) {
            this.tabPane.refreshKeyData(key);
        }
    }

    /**
     * 关闭键标签页
     *
     * @param key 键
     */
    public void closeKeyTab(String key) {
        if (this.tabPane != null) {
            this.tabPane.closeKeyTab(key);
        }
    }

    /**
     * 打开服务端标签页
     */
    public void openServer() {
        if (this.tabPane != null) {
            this.tabPane.openServer();
        }
    }

    /**
     * 打开终端标签页
     */
    public void openTerminal() {
        if (this.tabPane != null) {
            this.tabPane.openTerminal();
        }
    }

    /**
     * 打开查询标签页
     *
     * @param item 查询节点
     */
    public void openQuery(ShellMemcachedQueryTreeItem item) {
        if (this.tabPane != null) {
            this.tabPane.openQuery(item);
        }
    }

    /**
     * 新增查询标签页
     *
     * @param queriesItem 查询分类节点
     */
    public void openNewQuery(ShellMemcachedQueriesTreeItem queriesItem) {
        if (this.tabPane != null) {
            this.tabPane.openNewQuery(queriesItem);
        }
    }

    /**
     * 重命名查询标签页
     *
     * @param queryId 查询id
     * @param name    查询名称
     */
    public void renameQueryTab(String queryId, String name) {
        if (this.tabPane != null) {
            this.tabPane.renameQueryTab(queryId, name);
        }
    }

    /**
     * 关闭查询标签页
     *
     * @param queryId 查询id
     */
    public void closeQueryTab(String queryId) {
        if (this.tabPane != null) {
            this.tabPane.closeQueryTab(queryId);
        }
    }

    /**
     * 获取查询标签页
     *
     * @param queryId 查询id
     * @return 查询标签页
     */
    public ShellMemcachedQueryTab getQueryTab(String queryId) {
        if (this.tabPane != null) {
            return this.tabPane.getQueryTab(queryId);
        }
        return null;
    }
}
