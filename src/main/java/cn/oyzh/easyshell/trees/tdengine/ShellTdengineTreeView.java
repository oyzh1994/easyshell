package cn.oyzh.easyshell.trees.tdengine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tabs.tdengine.ShellTdengineTabPane;
import cn.oyzh.easyshell.trees.tdengine.table.ShellTdengineTableTreeItem;
import javafx.scene.control.TreeItem;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.tdengine.root.ShellTdengineRootTreeItem;

/**
 * tdengine树视图
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineTreeView extends ShellDBTreeView<ShellTdengineClient> {

    /**
     * 构造tdengine树视图
     */
    public ShellTdengineTreeView() {
        this.dragContent = "tdengine_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellTdengineClient> createRoot() {
        return new ShellTdengineRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellTdengineClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellTdengineRootTreeItem root() {
        return (ShellTdengineRootTreeItem) super.root();
    }
    private ShellTdengineClient client;

    private ShellTdengineTabPane tabPane;

    public void setClient(ShellTdengineClient client) {
        this.client = client;
    }

    public ShellTdengineClient getClient() {
        return this.client;
    }

    public void setTabPane(ShellTdengineTabPane tabPane) {
        this.tabPane = tabPane;
    }

    public ShellTdengineTableTreeItem findTableItem(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        TreeItem<?> item = scopeItem == null ? this.root() : scopeItem;
        return this.findTableItem(item, tableName);
    }

    private ShellTdengineTableTreeItem findTableItem(TreeItem<?> item, String tableName) {
        if (item == null) {
            return null;
        }
        if (item instanceof ShellTdengineTableTreeItem tableItem && StringUtil.equals(tableItem.tableName(), tableName)) {
            return tableItem;
        }
        for (TreeItem<?> child : item.getChildren()) {
            ShellTdengineTableTreeItem result = this.findTableItem(child, tableName);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
