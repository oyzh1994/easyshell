package cn.oyzh.easyshell.trees.questdb;

import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.tabs.questdb.ShellQuestdbTabPane;
import cn.oyzh.easyshell.trees.questdb.root.ShellQuestdbRootTreeItem;
import cn.oyzh.easyshell.trees.questdb.table.ShellQuestdbTableTreeItem;
import cn.oyzh.easyshell.trees.questdb.view.ShellQuestdbViewTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import javafx.scene.control.TreeItem;

/**
 * QuestDB 数据库树视图。
 * <p>
 * QuestDB 为单库时序数据库，采用 FLAT 模式在根节点直接挂载表、视图、索引、查询与终端分组。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbTreeView extends ShellDBTreeView<ShellQuestdbClient> {

    /**
     * 数据库标签页
     */
    private ShellQuestdbTabPane tabPane;

    /**
     * 构造 QuestDB 数据库树视图
     */
    public ShellQuestdbTreeView() {
        this.dragContent = "questdb_tree_drag";
    }

    @Override
    protected ShellQuestdbRootTreeItem createRoot() {
        return new ShellQuestdbRootTreeItem(this);
    }

    /**
     * 设置数据库标签页
     *
     * @param tabPane 数据库标签页
     */
    public void setTabPane(ShellQuestdbTabPane tabPane) {
        this.tabPane = tabPane;
    }

    /**
     * 获取数据库标签页
     *
     * @return 数据库标签页
     */
    public ShellQuestdbTabPane getTabPane() {
        return this.tabPane;
    }

    @Override
    public ShellQuestdbRootTreeItem root() {
        return (ShellQuestdbRootTreeItem) super.root();
    }

    /**
     * 查找表节点
     *
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellQuestdbTableTreeItem findTableItem(String tableName) {
        return this.searchTableItem(this.root(), tableName);
    }

    /**
     * 在指定作用域节点下查找表节点
     *
     * @param scopeItem 作用域节点
     * @param tableName 表名称
     * @return 表节点
     */
    public ShellQuestdbTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        return scopeItem == null ? this.findTableItem(tableName) : this.searchTableItem(scopeItem, tableName);
    }

    /**
     * 递归查找表节点
     *
     * @param parent    父节点
     * @param tableName 表名称
     * @return 表节点
     */
    private ShellQuestdbTableTreeItem searchTableItem(TreeItem<?> parent, String tableName) {
        if (parent instanceof ShellDBTablesTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellQuestdbTableTreeItem item && item.tableName().equals(tableName)) {
                return item;
            }
            ShellQuestdbTableTreeItem result = this.searchTableItem(child, tableName);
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
    public ShellQuestdbViewTreeItem findViewItem(String viewName) {
        return this.searchViewItem(this.root(), viewName);
    }

    /**
     * 在指定作用域节点下查找视图节点
     *
     * @param scopeItem 作用域节点
     * @param viewName  视图名称
     * @return 视图节点
     */
    public ShellQuestdbViewTreeItem findViewItem(ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        return scopeItem == null ? this.findViewItem(viewName) : this.searchViewItem(scopeItem, viewName);
    }

    /**
     * 递归查找视图节点
     *
     * @param parent   父节点
     * @param viewName 视图名称
     * @return 视图节点
     */
    private ShellQuestdbViewTreeItem searchViewItem(TreeItem<?> parent, String viewName) {
        if (parent instanceof ShellDBViewsTreeItem<?> group && !group.isLoaded()) {
            group.loadChildSync();
        }
        for (TreeItem<?> child : parent.getChildren()) {
            if (child instanceof ShellQuestdbViewTreeItem item && item.viewName().equals(viewName)) {
                return item;
            }
            ShellQuestdbViewTreeItem result = this.searchViewItem(child, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
