package cn.oyzh.easyshell.trees.etcdv3.root;

import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeItem;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.easyshell.trees.etcdv3.auth.ShellEtcdV3AuthTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.keys.ShellEtcdV3KeysTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.query.ShellEtcdV3QueriesTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.server.ShellEtcdV3ServerTreeItem;
import cn.oyzh.easyshell.trees.etcdv3.terminal.ShellEtcdV3TerminalTreeItem;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3树根节点
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3RootTreeItem extends ShellEtcdV3TreeItem<ShellEtcdV3RootTreeItemValue> {

    /**
     * 构造etcdv3树根节点
     *
     * @param treeView 树视图
     */
    public ShellEtcdV3RootTreeItem(ShellEtcdV3TreeView treeView) {
        super(treeView);
        super.setFilterable(true);
        super.setSortable(false);
        this.setValue(new ShellEtcdV3RootTreeItemValue(this));
    }

    /**
     * 获取键总数
     *
     * @return 键总数
     */
    public int getKeyCount() {
        ShellEtcdV3KeysTreeItem keysItem = this.getKeysChild();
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
        items.add(new ShellEtcdV3KeysTreeItem(this.getTreeView()));
        items.add(new ShellEtcdV3QueriesTreeItem(this.getTreeView()));
        items.add(new ShellEtcdV3AuthTreeItem(this.getTreeView()));
        items.add(new ShellEtcdV3TerminalTreeItem(this.getTreeView()));
        items.add(new ShellEtcdV3ServerTreeItem(this.getTreeView()));
        this.setChild(items);
        this.expend();
        super.loadChild();
    }

    /**
     * 获取键空间分类节点
     *
     * @return 键空间分类节点
     */
    public ShellEtcdV3KeysTreeItem getKeysChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdV3KeysTreeItem item) {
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
    public ShellEtcdV3QueriesTreeItem getQueriesChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdV3QueriesTreeItem item) {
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
    public ShellEtcdV3AuthTreeItem getAuthChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdV3AuthTreeItem item) {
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
    public ShellEtcdV3TerminalTreeItem getTerminalChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdV3TerminalTreeItem item) {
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
    public ShellEtcdV3ServerTreeItem getServerChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellEtcdV3ServerTreeItem item) {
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