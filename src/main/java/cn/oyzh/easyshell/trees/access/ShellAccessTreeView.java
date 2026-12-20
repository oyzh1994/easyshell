package cn.oyzh.easyshell.trees.access;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.tabs.access.ShellAccessTabPane;
import cn.oyzh.easyshell.trees.access.root.ShellAccessRootTreeItem;
import cn.oyzh.easyshell.trees.access.table.ShellAccessTableTreeItem;
import cn.oyzh.easyshell.trees.access.view.ShellAccessViewTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import javafx.scene.control.TreeItem;

/**
 * Access 数据库树视图。
 * <p>
 * Access 是单文件数据库，采用 FLAT 模式在根节点直接挂载表、视图、查询与终端分组。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessTreeView extends ShellDBTreeView<ShellAccessClient> {

    /**
     * 数据库标签页
     */
    private ShellAccessTabPane tabPane;

    /**
     * 构造 Access 数据库树视图
     */
    public ShellAccessTreeView() {
        this.dragContent = "access_tree_drag";
    }

    @Override
    protected ShellAccessRootTreeItem createRoot() {
        return new ShellAccessRootTreeItem(this);
    }

    /**
     * 设置数据库标签页
     *
     * @param tabPane 数据库标签页
     */
    public void setTabPane(ShellAccessTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellAccessTabPane getTabPane() {
        return this.tabPane;
    }

    @Override
    public ShellAccessRootTreeItem root() {
        return (ShellAccessRootTreeItem) super.root();
    }

    /**
     * 查找表节点
     *
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellAccessTableTreeItem findTableItem(String tableName) {
        return this.searchTableItem(this.root(), tableName);
    }

    /**
     * 在指定作用域节点下查找表节点
     *
     * @param scopeItem 作用域节点
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellAccessTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        return scopeItem == null ? this.findTableItem(tableName) : this.searchTableItem(scopeItem, tableName);
    }

    /**
     * 递归查找表节点
     *
     * @param parent    父节点
     * @param tableName 表名称
     * @return 表节点
     */
    private ShellAccessTableTreeItem searchTableItem(TreeItem<?> parent, String tableName) {
        if (parent instanceof ShellDBTablesTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellAccessTableTreeItem item && item.tableName().equals(tableName)) {
                return item;
            }
            ShellAccessTableTreeItem result = this.searchTableItem(child, tableName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    /**
     * 查找视图节点
     *
     * @param viewName 视图名称
     * @return 视图节点
     */
    public ShellAccessViewTreeItem findViewItem(String viewName) {
        return this.searchViewItem(this.root(), viewName);
    }

    /**
     * 在指定作用域节点下查找视图节点
     *
     * @param scopeItem 作用域节点
     * @param viewName  视图名称
     * @return 视图节点
     */
    public ShellAccessViewTreeItem findViewItem(ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        return scopeItem == null ? this.findViewItem(viewName) : this.searchViewItem(scopeItem, viewName);
    }

    /**
     * 递归查找视图节点
     *
     * @param parent   父节点
     * @param viewName 视图名称
     * @return 视图节点
     */
    private ShellAccessViewTreeItem searchViewItem(TreeItem<?> parent, String viewName) {
        if (parent instanceof ShellDBViewsTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellAccessViewTreeItem item && item.viewName().equals(viewName)) {
                return item;
            }
            ShellAccessViewTreeItem result = this.searchViewItem(child, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
