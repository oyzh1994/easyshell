package cn.oyzh.easyshell.trees.hive;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.tabs.hive.ShellHiveTabPane;
import cn.oyzh.easyshell.trees.hive.table.ShellHiveTableTreeItem;
import cn.oyzh.easyshell.trees.hive.view.ShellHiveViewTreeItem;
import javafx.scene.control.TreeItem;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.hive.root.ShellHiveRootTreeItem;

/**
 * hive树视图
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveTreeView extends ShellDBTreeView<ShellHiveClient> {

    /**
     * 构造hive树视图
     */
    public ShellHiveTreeView() {
        this.dragContent = "hive_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellHiveClient> createRoot() {
        return new ShellHiveRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellHiveClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellHiveRootTreeItem root() {
        return (ShellHiveRootTreeItem) super.root();
    }

    private ShellHiveClient client;

    private ShellHiveTabPane tabPane;

    public void setClient(ShellHiveClient client) {
        this.client = client;
    }

    public ShellHiveClient getClient() {
        return this.client;
    }

    public void setTabPane(ShellHiveTabPane tabPane) {
        this.tabPane = tabPane;
    }

    public ShellHiveTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        TreeItem<?> item = scopeItem == null ? this.root() : scopeItem;
        return this.findTableItem(item, tableName);
    }

    private ShellHiveTableTreeItem findTableItem(TreeItem<?> item, String tableName) {
        if (item == null) {
            return null;
        }
        if (item instanceof ShellHiveTableTreeItem tableItem && StringUtil.equals(tableItem.tableName(), tableName)) {
            return tableItem;
        }
        for (TreeItem<?> child : item.getChildren()) {
            ShellHiveTableTreeItem result = this.findTableItem(child, tableName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    public ShellHiveViewTreeItem findViewItem(ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        TreeItem<?> item = scopeItem == null ? this.root() : scopeItem;
        return this.findViewItem(item, viewName);
    }

    private ShellHiveViewTreeItem findViewItem(TreeItem<?> item, String viewName) {
        if (item == null) {
            return null;
        }
        if (item instanceof ShellHiveViewTreeItem viewItem && StringUtil.equals(viewItem.viewName(), viewName)) {
            return viewItem;
        }
        for (TreeItem<?> child : item.getChildren()) {
            ShellHiveViewTreeItem result = this.findViewItem(child, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}