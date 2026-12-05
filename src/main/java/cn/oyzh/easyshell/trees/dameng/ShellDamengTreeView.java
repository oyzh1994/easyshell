package cn.oyzh.easyshell.trees.dameng;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.dameng.root.ShellDamengRootTreeItem;

/**
 * Dameng数据库树视图
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDamengTreeView extends ShellDBTreeView<ShellDamengClient> {

    /**
     * 构造Dameng数据库树视图
     */
    public ShellDamengTreeView() {
        this.dragContent = "dameng_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellDamengClient> createRoot() {
        return new ShellDamengRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellDamengClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellDamengRootTreeItem root() {
        return (ShellDamengRootTreeItem) super.root();
    }
}
