package cn.oyzh.easyshell.trees.dolt;

import cn.oyzh.easyshell.dolt.ShellDoltClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.dolt.root.ShellDoltRootTreeItem;

/**
 * dolt树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDoltTreeView extends ShellDBTreeView<ShellDoltClient> {

    /**
     * 构造dolt树视图
     */
    public ShellDoltTreeView() {
        this.dragContent = "dolt_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellDoltClient> createRoot() {
        return new ShellDoltRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellDoltClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellDoltRootTreeItem root() {
        return (ShellDoltRootTreeItem) super.root();
    }
}
