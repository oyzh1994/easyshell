package cn.oyzh.easyshell.trees.polardb;

import cn.oyzh.easyshell.polardb.ShellPolardbClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.polardb.root.ShellPolardbRootTreeItem;

/**
 * polardb树视图
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellPolardbTreeView extends ShellDBTreeView<ShellPolardbClient> {

    /**
     * 构造polardb树视图
     */
    public ShellPolardbTreeView() {
        this.dragContent = "polardb_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellPolardbClient> createRoot() {
        return new ShellPolardbRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellPolardbClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellPolardbRootTreeItem root() {
        return (ShellPolardbRootTreeItem) super.root();
    }
}
