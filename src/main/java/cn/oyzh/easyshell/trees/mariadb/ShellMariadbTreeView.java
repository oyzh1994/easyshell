package cn.oyzh.easyshell.trees.mariadb;

import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.trees.db.DBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.DBTreeView;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.mariadb.root.ShellMariadbRootTreeItem;

/**
 * mariadb树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbTreeView extends DBTreeView<ShellMariadbClient> {

    /**
     * 构造mariadb树视图
     */
    public ShellMariadbTreeView() {
        this.dragContent = "mariadb_tree_drag";
    }

    @Override
    protected DBRootTreeItem<?, ?, ShellMariadbClient> createRoot() {
        return new ShellMariadbRootTreeItem(this);
    }

    @Override
    protected DBTreeItemFilter<ShellMariadbClient> createItemFilter() {
        return new DBTreeItemFilter<>();
    }

    @Override
    public ShellMariadbRootTreeItem root() {
        return (ShellMariadbRootTreeItem) super.root();
    }
}
