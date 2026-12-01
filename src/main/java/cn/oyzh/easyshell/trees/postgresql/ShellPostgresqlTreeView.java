package cn.oyzh.easyshell.trees.postgresql;

import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.trees.db.DBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.DBTreeView;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.postgresql.root.ShellPostgresqlRootTreeItem;

/**
 * Postgresql数据库树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPostgresqlTreeView extends DBTreeView<ShellPostgresqlClient> {

    /**
     * 构造Postgresql数据库树视图
     */
    public ShellPostgresqlTreeView() {
        this.dragContent = "postgresql_tree_drag";
    }

    @Override
    protected DBRootTreeItem<?, ?, ShellPostgresqlClient> createRoot() {
        return new ShellPostgresqlRootTreeItem(this);
    }

    @Override
    protected DBTreeItemFilter<ShellPostgresqlClient> createItemFilter() {
        return new DBTreeItemFilter<>();
    }

    @Override
    public ShellPostgresqlRootTreeItem root() {
        return (ShellPostgresqlRootTreeItem) super.root();
    }
}
