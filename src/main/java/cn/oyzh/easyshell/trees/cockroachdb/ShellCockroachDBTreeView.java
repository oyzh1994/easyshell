package cn.oyzh.easyshell.trees.cockroachdb;

import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.tabs.cockroachdb.ShellCockroachDBTabPane;
import cn.oyzh.easyshell.trees.cockroachdb.root.ShellCockroachDBRootTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.table.ShellCockroachDBTableTreeItem;
import cn.oyzh.easyshell.trees.cockroachdb.view.ShellCockroachDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import javafx.scene.control.TreeItem;

/**
 * CockroachDB数据库树视图
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBTreeView extends ShellDBTreeView<ShellCockroachDBClient> {

    /**
     * 数据库标签页
     */
    private ShellCockroachDBTabPane tabPane;

    /**
     * 构造CockroachDB数据库树视图
     */
    public ShellCockroachDBTreeView() {
        this.dragContent = "cockroachdb_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellCockroachDBClient> createRoot() {
        return new ShellCockroachDBRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellCockroachDBClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    /**
     * 设置数据库标签页
     *
     * @param tabPane 数据库标签页
     */
    public void setTabPane(ShellCockroachDBTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellCockroachDBTabPane getTabPane() {
        return this.tabPane;
    }

    @Override
    public ShellCockroachDBRootTreeItem root() {
        return (ShellCockroachDBRootTreeItem) super.root();
    }

    /**
     * 查找表节点
     *
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellCockroachDBTableTreeItem findTableItem(String tableName) {
        return this.searchTableItem(this.root(), tableName);
    }

    /**
     * 在指定作用域节点下查找表节点
     *
     * @param scopeItem 作用域节点
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellCockroachDBTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        return scopeItem == null ? this.findTableItem(tableName) : this.searchTableItem(scopeItem, tableName);
    }

    /**
     * 递归查找表节点
     *
     * @param parent    父节点
     * @param tableName 表名称
     * @return 表节点
     */
    private ShellCockroachDBTableTreeItem searchTableItem(TreeItem<?> parent, String tableName) {
        if (parent instanceof ShellDBTablesTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellCockroachDBTableTreeItem item && item.tableName().equals(tableName)) {
                return item;
            }
            ShellCockroachDBTableTreeItem result = this.searchTableItem(child, tableName);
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
    public ShellCockroachDBViewTreeItem findViewItem(String viewName) {
        return this.searchViewItem(this.root(), viewName);
    }

    /**
     * 在指定作用域节点下查找视图节点
     *
     * @param scopeItem 作用域节点
     * @param viewName  视图名称
     * @return 视图节点
     */
    public ShellCockroachDBViewTreeItem findViewItem(ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        return scopeItem == null ? this.findViewItem(viewName) : this.searchViewItem(scopeItem, viewName);
    }

    /**
     * 递归查找视图节点
     *
     * @param parent   父节点
     * @param viewName 视图名称
     * @return 视图节点
     */
    private ShellCockroachDBViewTreeItem searchViewItem(TreeItem<?> parent, String viewName) {
        if (parent instanceof ShellDBViewsTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellCockroachDBViewTreeItem item && item.viewName().equals(viewName)) {
                return item;
            }
            ShellCockroachDBViewTreeItem result = this.searchViewItem(child, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
