package cn.oyzh.easyshell.trees.sqlserver;

import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.sqlserver.root.ShellSqlServerRootTreeItem;

/**
 * SqlServer数据库树视图
 *
 * @author oyzh
 * @since 2026-11-22
 */
public class ShellSqlServerTreeView extends ShellDBTreeView<ShellSqlServerClient> {

    /**
     * 构造SqlServer数据库树视图
     */
    public ShellSqlServerTreeView() {
        this.dragContent = "sqlserver_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellSqlServerClient> createRoot() {
        return new ShellSqlServerRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellSqlServerClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellSqlServerRootTreeItem root() {
        return (ShellSqlServerRootTreeItem) super.root();
    }
}
