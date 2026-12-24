package cn.oyzh.easyshell.trees.tdsql;

import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.tdsql.root.ShellTdsqlRootTreeItem;

/**
 * tdsql树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellTdsqlTreeView extends ShellDBTreeView<ShellTdsqlClient> {

    /**
     * 构造tdsql树视图
     */
    public ShellTdsqlTreeView() {
        this.dragContent = "tdsql_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellTdsqlClient> createRoot() {
        return new ShellTdsqlRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellTdsqlClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellTdsqlRootTreeItem root() {
        return (ShellTdsqlRootTreeItem) super.root();
    }
}
