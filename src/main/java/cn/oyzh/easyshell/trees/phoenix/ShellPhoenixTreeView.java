package cn.oyzh.easyshell.trees.phoenix;

import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.tabs.phoenix.ShellPhoenixTabPane;
import cn.oyzh.easyshell.trees.phoenix.root.ShellPhoenixRootTreeItem;
import cn.oyzh.easyshell.trees.phoenix.table.ShellPhoenixTableTreeItem;
import cn.oyzh.easyshell.trees.phoenix.view.ShellPhoenixViewTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import javafx.scene.control.TreeItem;

/**
 * Phoenix 数据库树视图。
 * <p>
 * Phoenix 为单 catalog、多 schema，树结构为「根（catalog）→ 模式 → 表/视图/查询/终端等分组」。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellPhoenixTreeView extends ShellDBTreeView<ShellPhoenixClient> {

    /**
     * 数据库标签页
     */
    private ShellPhoenixTabPane tabPane;

    /**
     * 构造 Phoenix 数据库树视图
     */
    public ShellPhoenixTreeView() {
        this.dragContent = "phoenix_tree_drag";
    }

    @Override
    protected ShellPhoenixRootTreeItem createRoot() {
        return new ShellPhoenixRootTreeItem(this);
    }

    /**
     * 设置数据库标签页
     *
     * @param tabPane 数据库标签页
     */
    public void setTabPane(ShellPhoenixTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellPhoenixTabPane getTabPane() {
        return this.tabPane;
    }

    @Override
    public ShellPhoenixRootTreeItem root() {
        return (ShellPhoenixRootTreeItem) super.root();
    }

    /**
     * 查找表节点
     *
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellPhoenixTableTreeItem findTableItem(String tableName) {
        return this.searchTableItem(this.root(), tableName);
    }

    /**
     * 在指定作用域节点下查找表节点
     *
     * @param scopeItem 作用域节点
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellPhoenixTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        return scopeItem == null ? this.findTableItem(tableName) : this.searchTableItem(scopeItem, tableName);
    }

    /**
     * 递归查找表节点
     *
     * @param parent    父节点
     * @param tableName 表名称
     * @return 表节点
     */
    private ShellPhoenixTableTreeItem searchTableItem(TreeItem<?> parent, String tableName) {
        if (parent instanceof ShellDBTablesTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellPhoenixTableTreeItem item && item.tableName().equals(tableName)) {
                return item;
            }
            ShellPhoenixTableTreeItem result = this.searchTableItem(child, tableName);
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
    public ShellPhoenixViewTreeItem findViewItem(String viewName) {
        return this.searchViewItem(this.root(), viewName);
    }

    /**
     * 在指定作用域节点下查找视图节点
     *
     * @param scopeItem 作用域节点
     * @param viewName  视图名称
     * @return 视图节点
     */
    public ShellPhoenixViewTreeItem findViewItem(ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        return scopeItem == null ? this.findViewItem(viewName) : this.searchViewItem(scopeItem, viewName);
    }

    /**
     * 递归查找视图节点
     *
     * @param parent   父节点
     * @param viewName 视图名称
     * @return 视图节点
     */
    private ShellPhoenixViewTreeItem searchViewItem(TreeItem<?> parent, String viewName) {
        if (parent instanceof ShellDBViewsTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellPhoenixViewTreeItem item && item.viewName().equals(viewName)) {
                return item;
            }
            ShellPhoenixViewTreeItem result = this.searchViewItem(child, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
