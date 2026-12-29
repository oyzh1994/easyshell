package cn.oyzh.easyshell.trees.clickhouse;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.tabs.clickhouse.ShellClickhouseTabPane;
import cn.oyzh.easyshell.trees.clickhouse.table.ShellClickhouseTableTreeItem;
import cn.oyzh.easyshell.trees.clickhouse.view.ShellClickhouseViewTreeItem;
import javafx.scene.control.TreeItem;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.clickhouse.root.ShellClickhouseRootTreeItem;

/**
 * clickhouse树视图
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseTreeView extends ShellDBTreeView<ShellClickhouseClient> {

    /**
     * 构造clickhouse树视图
     */
    public ShellClickhouseTreeView() {
        this.dragContent = "clickhouse_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellClickhouseClient> createRoot() {
        return new ShellClickhouseRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellClickhouseClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellClickhouseRootTreeItem root() {
        return (ShellClickhouseRootTreeItem) super.root();
    }
    private ShellClickhouseClient client;

    private ShellClickhouseTabPane tabPane;

    public void setClient(ShellClickhouseClient client) {
        this.client = client;
    }

    public ShellClickhouseClient getClient() {
        return this.client;
    }

    public void setTabPane(ShellClickhouseTabPane tabPane) {
        this.tabPane = tabPane;
    }

    public ShellClickhouseTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        TreeItem<?> item = scopeItem == null ? this.root() : scopeItem;
        return this.findTableItem(item, tableName);
    }

    private ShellClickhouseTableTreeItem findTableItem(TreeItem<?> item, String tableName) {
        if (item == null) {
            return null;
        }
        if (item instanceof ShellClickhouseTableTreeItem tableItem && StringUtil.equals(tableItem.tableName(), tableName)) {
            return tableItem;
        }
        for (TreeItem<?> child : item.getChildren()) {
            ShellClickhouseTableTreeItem result = this.findTableItem(child, tableName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }

    public ShellClickhouseViewTreeItem findViewItem(ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        TreeItem<?> item = scopeItem == null ? this.root() : scopeItem;
        return this.findViewItem(item, viewName);
    }

    private ShellClickhouseViewTreeItem findViewItem(TreeItem<?> item, String viewName) {
        if (item == null) {
            return null;
        }
        if (item instanceof ShellClickhouseViewTreeItem viewItem && StringUtil.equals(viewItem.viewName(), viewName)) {
            return viewItem;
        }
        for (TreeItem<?> child : item.getChildren()) {
            ShellClickhouseViewTreeItem result = this.findViewItem(child, viewName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}