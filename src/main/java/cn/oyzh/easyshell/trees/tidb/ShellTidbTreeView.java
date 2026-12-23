package cn.oyzh.easyshell.trees.tidb;

import cn.oyzh.easyshell.tidb.ShellTidbClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.tidb.root.ShellTidbRootTreeItem;

/**
 * tidb树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellTidbTreeView extends ShellDBTreeView<ShellTidbClient> {

    /**
     * 构造tidb树视图
     */
    public ShellTidbTreeView() {
        this.dragContent = "tidb_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellTidbClient> createRoot() {
        return new ShellTidbRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellTidbClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellTidbRootTreeItem root() {
        return (ShellTidbRootTreeItem) super.root();
    }
}
