package cn.oyzh.easyshell.db2.trees;

import cn.oyzh.easyshell.db2.ShellDb2Client;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.db2.trees.root.ShellDb2RootTreeItem;

/**
 * Db2数据库树视图
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDb2TreeView extends ShellDBTreeView<ShellDb2Client> {

    /**
     * 构造Db2数据库树视图
     */
    public ShellDb2TreeView() {
        this.dragContent = "db2_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellDb2Client> createRoot() {
        return new ShellDb2RootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellDb2Client> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellDb2RootTreeItem root() {
        return (ShellDb2RootTreeItem) super.root();
    }
}
