package cn.oyzh.easyshell.trees.greatsql;

import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.greatsql.root.ShellGreatsqlRootTreeItem;

/**
 * greatsql树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellGreatsqlTreeView extends ShellDBTreeView<ShellGreatsqlClient> {

    /**
     * 构造greatsql树视图
     */
    public ShellGreatsqlTreeView() {
        this.dragContent = "greatsql_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellGreatsqlClient> createRoot() {
        return new ShellGreatsqlRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellGreatsqlClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellGreatsqlRootTreeItem root() {
        return (ShellGreatsqlRootTreeItem) super.root();
    }
}
