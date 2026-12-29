package cn.oyzh.easyshell.trees.firebird;

import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.firebird.root.ShellFirebirdRootTreeItem;

/**
 * Firebird数据库树视图
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdTreeView extends ShellDBTreeView<ShellFirebirdClient> {

    /**
     * 构造Firebird数据库树视图
     */
    public ShellFirebirdTreeView() {
        this.dragContent = "Firebird_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellFirebirdClient> createRoot() {
        return new ShellFirebirdRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellFirebirdClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellFirebirdRootTreeItem root() {
        return (ShellFirebirdRootTreeItem) super.root();
    }
}
