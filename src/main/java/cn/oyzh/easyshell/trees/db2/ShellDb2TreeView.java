package cn.oyzh.easyshell.trees.db2;

import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.trees.db.DBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.DBTreeView;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.db2.root.ShellDb2RootTreeItem;

/**
 * Db2数据库树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2TreeView extends DBTreeView<ShellDb2Client> {

    /**
     * 构造Db2数据库树视图
     */
    public ShellDb2TreeView() {
        this.dragContent = "db2_tree_drag";
    }

    @Override
    protected DBRootTreeItem<?, ?, ShellDb2Client> createRoot() {
        return new ShellDb2RootTreeItem(this);
    }

    @Override
    protected DBTreeItemFilter<ShellDb2Client> createItemFilter() {
        return new DBTreeItemFilter<>();
    }

    @Override
    public ShellDb2RootTreeItem root() {
        return (ShellDb2RootTreeItem) super.root();
    }
}
