package cn.oyzh.easyshell.trees.kingbase;

import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.kingbase.root.ShellKingbaseRootTreeItem;

/**
 * Kingbase数据库树视图
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellKingbaseTreeView extends ShellDBTreeView<ShellKingbaseClient> {

    /**
     * 构造Kingbase数据库树视图
     */
    public ShellKingbaseTreeView() {
        this.dragContent = "kingbase_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellKingbaseClient> createRoot() {
        return new ShellKingbaseRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellKingbaseClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellKingbaseRootTreeItem root() {
        return (ShellKingbaseRootTreeItem) super.root();
    }
}
