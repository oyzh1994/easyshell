package cn.oyzh.easyshell.trees.postgresql;

import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.postgresql.root.ShellPostgresqlRootTreeItem;

/**
 * Postgresql数据库树视图
 *
 * @author oyzh
 * @since 2025-11-06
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

    @Override
    protected ShellDBTreeItemFilter<ShellPostgresqlClient> createItemFilter() {
        return new ShellDBTreeItemFilter<>();
    }

    @Override
    public ShellPostgresqlRootTreeItem root() {
        return (ShellPostgresqlRootTreeItem) super.root();
    }
}
