package cn.oyzh.easyshell.trees.dameng;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.trees.db.DBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.DBTreeView;
import cn.oyzh.easyshell.trees.db.DBRootTreeItem;
import cn.oyzh.easyshell.trees.dameng.root.ShellDamengRootTreeItem;

/**
 * Dameng数据库树视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDamengTreeView extends DBTreeView<ShellDamengClient> {

    /**
     * 构造Dameng数据库树视图
     */
    public ShellDamengTreeView() {
        this.dragContent = "dameng_tree_drag";
    }

    @Override
    protected DBRootTreeItem<?, ?, ShellDamengClient> createRoot() {
        return new ShellDamengRootTreeItem(this);
    }

    @Override
    protected DBTreeItemFilter<ShellDamengClient> createItemFilter() {
        return new DBTreeItemFilter<>();
    }

    @Override
    public ShellDamengRootTreeItem root() {
        return (ShellDamengRootTreeItem) super.root();
    }
}
