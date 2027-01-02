package cn.oyzh.easyshell.trees.trino;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.tabs.trino.ShellTrinoTabPane;
import cn.oyzh.easyshell.trees.trino.table.ShellTrinoTableTreeItem;
import cn.oyzh.easyshell.trees.trino.view.ShellTrinoViewTreeItem;
import javafx.scene.control.TreeItem;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.trino.root.ShellTrinoRootTreeItem;

/**
 * trino树视图
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTrinoTreeView extends ShellDBTreeView<ShellTrinoClient> {

    /**
     * 构造trino树视图
     */
    public ShellTrinoTreeView() {
        this.dragContent = "trino_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellTrinoClient> createRoot() {
        return new ShellTrinoRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellTrinoClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellTrinoRootTreeItem root() {
        return (ShellTrinoRootTreeItem) super.root();
    }

    private ShellTrinoClient client;

    private ShellTrinoTabPane tabPane;

    public void setClient(ShellTrinoClient client) {
        this.client = client;
    }

    public ShellTrinoClient getClient() {
        return this.client;
    }

    public void setTabPane(ShellTrinoTabPane tabPane) {
        this.tabPane = tabPane;
    }

    public ShellTrinoTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        TreeItem<?> item = scopeItem == null ? this.root() : scopeItem;
        return this.findTableItem(item, tableName);
    }

    private ShellTrinoTableTreeItem findTableItem(TreeItem<?> item, String tableName) {
        if (item == null) {
            return null;
        }
        if (item instanceof ShellTrinoTableTreeItem tableItem && StringUtil.equals(tableItem.tableName(), tableName)) {
            return tableItem;
        }
        for (TreeItem<?> child : item.getChildren()) {
            ShellTrinoTableTreeItem result = this.findTableItem(child, tableName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    public ShellTrinoViewTreeItem findViewItem(ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        TreeItem<?> item = scopeItem == null ? this.root() : scopeItem;
        return this.findViewItem(item, viewName);
    }

    private ShellTrinoViewTreeItem findViewItem(TreeItem<?> item, String viewName) {
        if (item == null) {
            return null;
        }
        if (item instanceof ShellTrinoViewTreeItem viewItem && StringUtil.equals(viewItem.viewName(), viewName)) {
            return viewItem;
        }
        for (TreeItem<?> child : item.getChildren()) {
            ShellTrinoViewTreeItem result = this.findViewItem(child, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}