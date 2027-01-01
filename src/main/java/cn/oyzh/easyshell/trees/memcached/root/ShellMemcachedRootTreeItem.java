package cn.oyzh.easyshell.trees.memcached.root;

import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeItem;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeView;
import cn.oyzh.easyshell.trees.memcached.keys.ShellMemcachedKeysTreeItem;
import cn.oyzh.easyshell.trees.memcached.query.ShellMemcachedQueriesTreeItem;
import cn.oyzh.easyshell.trees.memcached.server.ShellMemcachedServerTreeItem;
import cn.oyzh.easyshell.trees.memcached.terminal.ShellMemcachedTerminalTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * memcached树根节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedRootTreeItem extends ShellMemcachedTreeItem<ShellMemcachedRootTreeItemValue> {

    /**
     * 构造memcached树根节点
     *
     * @param treeView 树视图
     */
    public ShellMemcachedRootTreeItem(ShellMemcachedTreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellMemcachedRootTreeItemValue(this));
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
        List<TreeItem<?>> items = new ArrayList<>(4);
        items.add(new ShellMemcachedKeysTreeItem(this.getTreeView()));
        items.add(new ShellMemcachedQueriesTreeItem(this.getTreeView()));
        items.add(new ShellMemcachedTerminalTreeItem(this.getTreeView()));
        items.add(new ShellMemcachedServerTreeItem(this.getTreeView()));
        this.setChild(items);
        this.expend();
        super.loadChild();
    }

    /**
     * 获取键空间分类节点
     *
     * @return 键空间分类节点
     */
    public ShellMemcachedKeysTreeItem getKeysChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellMemcachedKeysTreeItem item) {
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
    public ShellMemcachedQueriesTreeItem getQueriesChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellMemcachedQueriesTreeItem item) {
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
    public ShellMemcachedTerminalTreeItem getTerminalChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellMemcachedTerminalTreeItem item) {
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
    public ShellMemcachedServerTreeItem getServerChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellMemcachedServerTreeItem item) {
                return item;
            }
        }
        return null;
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>(4);
        FXMenuItem refresh = MenuItemHelper.refreshData(() -> this.getTreeView().reloadAllAsync());
        items.add(refresh);
        FXMenuItem expandAll = MenuItemHelper.expandAll(this::expandAllChildren);
        items.add(expandAll);
        FXMenuItem collapseAll = MenuItemHelper.collapseAll(this::collapseAllChildren);
        items.add(collapseAll);
        return items;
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
}
