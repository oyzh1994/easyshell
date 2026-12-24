package cn.oyzh.easyshell.trees.etcd;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.tabs.etcd.ShellEtcdTabPane;
import cn.oyzh.easyshell.tabs.etcd.query.ShellEtcdQueryTab;
import cn.oyzh.easyshell.trees.etcd.keys.ShellEtcdKeysTreeItem;
import cn.oyzh.easyshell.trees.etcd.query.ShellEtcdQueriesTreeItem;
import cn.oyzh.easyshell.trees.etcd.query.ShellEtcdQueryTreeItem;
import cn.oyzh.easyshell.trees.etcd.root.ShellEtcdRootTreeItem;
import cn.oyzh.easyshell.util.etcd.ShellEtcdViewFactory;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeCell;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeLifeCycle;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.util.Callback;

/**
 * etcd键树视图
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdTreeView extends RichTreeView implements NodeLifeCycle {

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 标签页面板
     */
    private ShellEtcdTabPane tabPane;

    /**
     * 设置etcd客户端
     *
     * @param client etcd客户端
     */
    public void client(ShellEtcdClient client) {
        this.client = client;
        FXUtil.runWait(() -> {
            if (!(super.root() instanceof ShellEtcdRootTreeItem)) {
                this.setRoot(new ShellEtcdRootTreeItem(this));
            }
        });
    }

    /**
     * 获取etcd客户端
     *
     * @return etcd客户端
     */
    public ShellEtcdClient client() {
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
    public ShellEtcdTabPane getTabPane() {
        return tabPane;
    }

    /**
     * 设置标签页面板
     *
     * @param tabPane 标签页面板
     */
    public void setTabPane(ShellEtcdTabPane tabPane) {
        this.tabPane = tabPane;
    }

    @Override
    protected void initTreeView() {
        this.setCellFactory((Callback<TreeView<?>, TreeCell<?>>) param -> new RichTreeCell<>());
        super.initTreeView();
    }

    @Override
    public ShellEtcdTreeItemFilter getItemFilter() {
        // 初始化过滤器
        if (this.itemFilter == null) {
            this.itemFilter = new ShellEtcdTreeItemFilter();
        }
        return (ShellEtcdTreeItemFilter) this.itemFilter;
    }

    @Override
    public ShellEtcdRootTreeItem root() {
        return (ShellEtcdRootTreeItem) super.root();
    }

    /**
     * 加载键树
     */
    public void loadItems() {
        FXUtil.runWait(this::disable);
        try {
            this.root().loadChild();
            this.root().expend();
            ShellEtcdKeysTreeItem keysItem = this.root().getKeysChild();
            if (keysItem != null) {
                // 加载键空间以展示键总数，但默认不展开键空间节点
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
            ShellEtcdRootTreeItem root = this.root();
            ShellEtcdKeysTreeItem keysItem = root == null ? null : root.getKeysChild();
            if (keysItem != null) {
                keysItem.reloadChild();
                // 仅保证根节点展开，键空间节点保持用户当前展开/折叠状态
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

    @Override
    public synchronized void filter() {
        // 有关键字时展开全部目录，便于展示深层匹配的键
        if (StringUtil.isNotEmpty(this.getHighlight())) {
            this.expandAllItems();
        }
        super.filter();
    }

    /**
     * 展开全部节点
     */
    public void expandAllItems() {
        for (TreeItem<?> item : this.getAllItem()) {
            if (!item.isLeaf()) {
                item.setExpanded(true);
            }
        }
    }

    /**
     * 查找键节点
     *
     * @param key 键
     * @return 键节点
     */
    public ShellEtcdTreeItem<?> findKeyItem(String key) {
        if (StringUtil.isEmpty(key)) {
            return null;
        }
        for (TreeItem<?> item : this.getAllItem()) {
            if (item instanceof ShellEtcdTreeItem<?> treeItem && treeItem.hasKey() && key.equals(treeItem.key())) {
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
            ShellEtcdTreeItem<?> item = this.findKeyItem(key);
            if (item != null) {
                // 逐级展开父节点，确保新增或定位的键真实可见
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
     * 新增键（弹出新增键表单，提交后写入并刷新键树）
     *
     * @param prefix 父目录前缀（可为null）
     */
    public void addKey(String prefix) {
        if (this.client == null || !this.client.isConnected()) {
            return;
        }
        if (this.connect().isReadonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        StageAdapter adapter = ShellEtcdViewFactory.addKey(prefix, this.client);
        if (adapter == null) {
            return;
        }
        String addedKey = adapter.getProp("addedKey");
        if (StringUtil.isEmpty(addedKey)) {
            return;
        }
        this.reloadAllAsync(addedKey);
        MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
    }

    /**
     * 打开键标签页
     *
     * @param item 键节点（键节点或承载键的目录节点）
     */
    public void openKey(ShellEtcdTreeItem<?> item) {
        if (this.tabPane != null && item != null && item.hasKey()) {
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
     * 刷新键节点的键值信息（用于更新租约图标等展示）
     *
     * @param key 键
     * @param kv  最新键值信息
     */
    public void refreshKeyNode(String key, ShellEtcdKV kv) {
        if (kv == null) {
            return;
        }
        FXUtil.runWait(() -> {
            ShellEtcdTreeItem<?> item = this.findKeyItem(key);
            if (item != null) {
                item.kv(kv);
                item.refresh();
            }
        });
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
     * 打开用户管理标签页
     */
    public void openAuth() {
        if (this.tabPane != null) {
            this.tabPane.openAuth();
        }
    }

    /**
     * 打开查询标签页
     *
     * @param item 查询节点
     */
    public void openQuery(ShellEtcdQueryTreeItem item) {
        if (this.tabPane != null) {
            this.tabPane.openQuery(item);
        }
    }

    /**
     * 新增查询标签页
     *
     * @param queriesItem 查询分类节点
     */
    public void openNewQuery(ShellEtcdQueriesTreeItem queriesItem) {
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
    public ShellEtcdQueryTab getQueryTab(String queryId) {
        if (this.tabPane != null) {
            return this.tabPane.getQueryTab(queryId);
        }
        return null;
    }
}