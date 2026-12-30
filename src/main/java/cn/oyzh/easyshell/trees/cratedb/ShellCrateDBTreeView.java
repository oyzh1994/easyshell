package cn.oyzh.easyshell.trees.cratedb;

import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.tabs.cratedb.ShellCrateDBTabPane;
import cn.oyzh.easyshell.trees.cratedb.root.ShellCrateDBRootTreeItem;
import cn.oyzh.easyshell.trees.cratedb.table.ShellCrateDBTableTreeItem;
import cn.oyzh.easyshell.trees.cratedb.view.ShellCrateDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import javafx.scene.control.TreeItem;

/**
 * CrateDB 数据库树视图。
 * <p>
 * CrateDB 为单 catalog、多 schema，树结构为「根（catalog）→ 模式 → 表/视图/查询/终端等分组」。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBTreeView extends ShellDBTreeView<ShellCrateDBClient> {

    /**
     * 数据库标签页
     */
    private ShellCrateDBTabPane tabPane;

    /**
     * 构造 CrateDB 数据库树视图
     */
    public ShellCrateDBTreeView() {
        this.dragContent = "cratedb_tree_drag";
    }

    @Override
    protected ShellCrateDBRootTreeItem createRoot() {
        return new ShellCrateDBRootTreeItem(this);
    }

    /**
     * 设置数据库标签页
     *
     * @param tabPane 数据库标签页
     */
    public void setTabPane(ShellCrateDBTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellCrateDBTabPane getTabPane() {
        return this.tabPane;
    }

    @Override
    public ShellCrateDBRootTreeItem root() {
        return (ShellCrateDBRootTreeItem) super.root();
    }

    /**
     * 查找表节点
     *
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellCrateDBTableTreeItem findTableItem(String tableName) {
        return this.searchTableItem(this.root(), tableName);
    }

    /**
     * 在指定作用域节点下查找表节点
     *
     * @param scopeItem 作用域节点
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellCrateDBTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        return scopeItem == null ? this.findTableItem(tableName) : this.searchTableItem(scopeItem, tableName);
    }

    /**
     * 递归查找表节点
     *
     * @param parent    父节点
     * @param tableName 表名称
     * @return 表节点
     */
    private ShellCrateDBTableTreeItem searchTableItem(TreeItem<?> parent, String tableName) {
        if (parent instanceof ShellDBTablesTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellCrateDBTableTreeItem item && item.tableName().equals(tableName)) {
                return item;
            }
            ShellCrateDBTableTreeItem result = this.searchTableItem(child, tableName);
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
    public ShellCrateDBViewTreeItem findViewItem(String viewName) {
        return this.searchViewItem(this.root(), viewName);
    }

    /**
     * 在指定作用域节点下查找视图节点
     *
     * @param scopeItem 作用域节点
     * @param viewName  视图名称
     * @return 视图节点
     */
    public ShellCrateDBViewTreeItem findViewItem(ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        return scopeItem == null ? this.findViewItem(viewName) : this.searchViewItem(scopeItem, viewName);
    }

    /**
     * 递归查找视图节点
     *
     * @param parent   父节点
     * @param viewName 视图名称
     * @return 视图节点
     */
    private ShellCrateDBViewTreeItem searchViewItem(TreeItem<?> parent, String viewName) {
        if (parent instanceof ShellDBViewsTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellCrateDBViewTreeItem item && item.viewName().equals(viewName)) {
                return item;
            }
            ShellCrateDBViewTreeItem result = this.searchViewItem(child, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
