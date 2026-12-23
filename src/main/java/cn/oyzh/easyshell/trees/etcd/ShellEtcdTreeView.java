package cn.oyzh.easyshell.trees.etcd;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.tabs.etcd.ShellEtcdTabPane;
import cn.oyzh.easyshell.trees.etcd.key.ShellEtcdKeyTreeItem;
import cn.oyzh.easyshell.trees.etcd.root.ShellEtcdRootTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeCell;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeLifeCycle;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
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
            this.root().reloadChild();
            this.root().expend();
        } finally {
            FXUtil.runWait(this::enable);
        }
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
    public ShellEtcdKeyTreeItem findKeyItem(String key) {
        if (StringUtil.isEmpty(key)) {
            return null;
        }
        for (TreeItem<?> item : this.getAllItem()) {
            if (item instanceof ShellEtcdKeyTreeItem keyItem && key.equals(keyItem.key())) {
                return keyItem;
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
            ShellEtcdKeyTreeItem item = this.findKeyItem(key);
            if (item != null) {
                FXUtil.runPulse(() -> this.selectAndScroll(item));
            }
        });
    }

    /**
     * 提示输入新增键名
     *
     * @param prefix 键前缀（可为null）
     * @return 键名，取消或非法返回null
     */
    public String promptAddKey(String prefix) {
        String key = MessageBox.prompt(ShellI18nHelper.etcdNewKeyTitle(), prefix == null ? "" : prefix, this.getWindow());
        if (key == null) {
            return null;
        }
        key = key.trim();
        if (StringUtil.isEmpty(key)) {
            MessageBox.warn(ShellI18nHelper.etcdKeyEmpty(), this.getWindow());
            return null;
        }
        return key;
    }

    /**
     * 新增键（打开键标签页进行编辑）
     *
     * @param key 键名
     */
    public void addKey(String key) {
        if (StringUtil.isEmpty(key)) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellEtcdKV kv = this.client.get(key);
                FXUtil.runWait(() -> {
                    if (kv != null) {
                        MessageBox.warn(ShellI18nHelper.etcdKeyExists(key), this.getWindow());
                        return;
                    }
                    if (this.tabPane != null) {
                        this.tabPane.openNewKey(key);
                    }
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 打开键标签页
     *
     * @param item 键节点
     */
    public void openKey(ShellEtcdKeyTreeItem item) {
        if (this.tabPane != null) {
            this.tabPane.openKey(item);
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
}