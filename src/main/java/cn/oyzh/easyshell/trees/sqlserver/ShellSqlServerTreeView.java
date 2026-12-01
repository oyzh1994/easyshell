package cn.oyzh.easyshell.trees.sqlserver;

import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.trees.db.DBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.DBTreeView;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.root.ShellSqlServerRootTreeItem;

/**
 * SqlServer数据库树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellSqlServerTreeView extends DBTreeView<ShellSqlServerClient> {

    /**
     * 构造SqlServer数据库树视图
     */
    public ShellSqlServerTreeView() {
        this.dragContent = "sqlserver_tree_drag";
    }

    @Override
    protected DBRootTreeItem<?, ?, ShellSqlServerClient> createRoot() {
        return new ShellSqlServerRootTreeItem(this);
    }

    @Override
    protected DBTreeItemFilter<ShellSqlServerClient> createItemFilter() {
        return new DBTreeItemFilter<>();
    }

    @Override
    public ShellSqlServerRootTreeItem root() {
        return (ShellSqlServerRootTreeItem) super.root();
    }
}
