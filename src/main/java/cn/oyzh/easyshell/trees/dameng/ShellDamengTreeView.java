package cn.oyzh.easyshell.trees.dameng;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.dameng.root.ShellDamengRootTreeItem;

/**
 * Dameng数据库树视图
 *
 * @author oyzh
 * @since 2025-11-06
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

    @Override
    protected ShellDBTreeItemFilter<ShellDamengClient> createItemFilter() {
        return new ShellDBTreeItemFilter<>();
    }

    @Override
    public ShellDamengRootTreeItem root() {
        return (ShellDamengRootTreeItem) super.root();
    }
}
