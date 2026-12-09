package cn.oyzh.easyshell.postgresql.trees;

import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.postgresql.trees.root.ShellPostgresqlRootTreeItem;

/**
 * Postgresql数据库树视图
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellPostgresqlTreeView extends ShellDBTreeView<ShellPostgresqlClient> {

    /**
     * 构造Postgresql数据库树视图
     */
    public ShellPostgresqlTreeView() {
        this.dragContent = "postgresql_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellPostgresqlClient> createRoot() {
        return new ShellPostgresqlRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellPostgresqlClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellPostgresqlRootTreeItem root() {
        return (ShellPostgresqlRootTreeItem) super.root();
    }
}
