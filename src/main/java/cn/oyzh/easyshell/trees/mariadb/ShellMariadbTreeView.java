package cn.oyzh.easyshell.trees.mariadb;

import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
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

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellMariadbClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellMariadbRootTreeItem root() {
        return (ShellMariadbRootTreeItem) super.root();
    }
}
