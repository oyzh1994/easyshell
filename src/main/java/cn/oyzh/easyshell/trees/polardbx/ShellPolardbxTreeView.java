package cn.oyzh.easyshell.trees.polardbx;

import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.polardbx.root.ShellPolardbxRootTreeItem;

/**
 * polardbx树视图
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellPolardbxTreeView extends ShellDBTreeView<ShellPolardbxClient> {

    /**
     * 构造PolarDB-X树视图
     */
    public ShellPolardbxTreeView() {
        this.dragContent = "polardbx_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellPolardbxClient> createRoot() {
        return new ShellPolardbxRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellPolardbxClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellPolardbxRootTreeItem root() {
        return (ShellPolardbxRootTreeItem) super.root();
    }
}
