package cn.oyzh.easyshell.trees.mariadb;

import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.mariadb.root.ShellMariadbRootTreeItem;

/**
 * mariadb树视图
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellMariadbTreeView extends ShellDBTreeView<ShellMariadbClient> {

    /**
     * 构造mariadb树视图
     */
    public ShellMariadbTreeView() {
        this.dragContent = "mariadb_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellMariadbClient> createRoot() {
        return new ShellMariadbRootTreeItem(this);
    }

    @Override
    protected ShellDBTreeItemFilter<ShellMariadbClient> createItemFilter() {
        return new ShellDBTreeItemFilter<>();
    }

    @Override
    public ShellMariadbRootTreeItem root() {
        return (ShellMariadbRootTreeItem) super.root();
    }
}
