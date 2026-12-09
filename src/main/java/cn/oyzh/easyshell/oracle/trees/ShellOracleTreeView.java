package cn.oyzh.easyshell.oracle.trees;

import cn.oyzh.easyshell.oracle.ShellOracleClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.oracle.trees.root.ShellOracleRootTreeItem;

/**
 * Oracle数据库树视图
 *
 * @author oyzh
 * @since 2026-11-18
 */
public class ShellOracleTreeView extends ShellDBTreeView<ShellOracleClient> {

    /**
     * 构造Oracle数据库树视图
     */
    public ShellOracleTreeView() {
        this.dragContent = "oracle_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellOracleClient> createRoot() {
        return new ShellOracleRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellOracleClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellOracleRootTreeItem root() {
        return (ShellOracleRootTreeItem) super.root();
    }
}
