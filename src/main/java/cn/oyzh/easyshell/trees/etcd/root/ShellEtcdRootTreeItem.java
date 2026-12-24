package cn.oyzh.easyshell.trees.etcd.root;

import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeItem;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.trees.etcd.auth.ShellEtcdAuthTreeItem;
import cn.oyzh.easyshell.trees.etcd.keys.ShellEtcdKeysTreeItem;
import cn.oyzh.easyshell.trees.etcd.query.ShellEtcdQueriesTreeItem;
import cn.oyzh.easyshell.trees.etcd.server.ShellEtcdServerTreeItem;
import cn.oyzh.easyshell.trees.etcd.terminal.ShellEtcdTerminalTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd树根节点
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdRootTreeItem extends ShellEtcdTreeItem<ShellEtcdRootTreeItemValue> {

    /**
     * 构造etcd树根节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdRootTreeItem(ShellEtcdTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellEtcdRootTreeItemValue(this));
    }

    /**
     * 获取键总数
     *
     * @return 键总数
     */
    public int getKeyCount() {
        ShellEtcdKeysTreeItem keysItem = this.getKeysChild();
        return keysItem == null ? 0 : keysItem.getKeyCount();
    }

    @Override
    public boolean isRootItem() {
        return true;
    }

    @Override
    public String filterText() {
        return "";
    }

    @Override
    public void loadChild() {
        List<TreeItem<?>> items = new ArrayList<>(5);
        items.add(new ShellEtcdKeysTreeItem(this.getTreeView()));
        items.add(new ShellEtcdQueriesTreeItem(this.getTreeView()));
        items.add(new ShellEtcdAuthTreeItem(this.getTreeView()));
        items.add(new ShellEtcdTerminalTreeItem(this.getTreeView()));
        items.add(new ShellEtcdServerTreeItem(this.getTreeView()));
        this.setChild(items);
        this.expend();
        super.loadChild();
    }

    /**
     * 获取键空间分类节点
     *
     * @return 键空间分类节点
     */
    public ShellEtcdKeysTreeItem getKeysChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdKeysTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取查询分类节点
     *
     * @return 查询分类节点
     */
    public ShellEtcdQueriesTreeItem getQueriesChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdQueriesTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取用户管理节点
     *
     * @return 用户管理节点
     */
    public ShellEtcdAuthTreeItem getAuthChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdAuthTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取终端节点
     *
     * @return 终端节点
     */
    public ShellEtcdTerminalTreeItem getTerminalChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdTerminalTreeItem item) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取服务节点
     *
     * @return 服务节点
     */
    public ShellEtcdServerTreeItem getServerChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdServerTreeItem item) {
                return item;
            }
        }
        return null;
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(6);
        FXMenuItem addKey = MenuItemHelper.addKey(this::addKey);
        items.add(addKey);
        items.add(MenuItemHelper.separator());
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().reloadAllAsync());
        items.add(refresh);
        FXMenuItem expandAll = MenuItemHelper.expandAll(this::expandAllChildren);
        items.add(expandAll);
        FXMenuItem collapseAll = MenuItemHelper.collapseAll(this::collapseAllChildren);
        items.add(collapseAll);
        return items;
    }

    @Override
    public void onPrimaryDoubleClick() {
        // JavaFX TreeCell 默认会在双击时切换展开/收起，这里不再手动切换
        super.onPrimaryDoubleClick();
    }

    /**
     * 展开全部子节点
     */
    private void expandAllChildren() {
        this.expandAll(this);
    }

    /**
     * 收缩全部子节点
     */
    private void collapseAllChildren() {
        this.collapseAll(this);
    }

    /**
     * 新增键
     */
    private void addKey() {
        this.getTreeView().addKey(null);
    }
}