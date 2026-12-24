package cn.oyzh.easyshell.trees.oceanbase;

import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.oceanbase.root.ShellOceanbaseRootTreeItem;

/**
 * oceanbase树视图
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellOceanbaseTreeView extends ShellDBTreeView<ShellOceanbaseClient> {

    /**
     * 构造oceanbase树视图
     */
    public ShellOceanbaseTreeView() {
        this.dragContent = "oceanbase_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellOceanbaseClient> createRoot() {
        return new ShellOceanbaseRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellOceanbaseClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellOceanbaseRootTreeItem root() {
        return (ShellOceanbaseRootTreeItem) super.root();
    }
}
