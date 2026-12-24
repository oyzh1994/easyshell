package cn.oyzh.easyshell.trees.opengauss;

import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
//import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.opengauss.root.ShellOpenGaussRootTreeItem;

/**
 * OpenGauss数据库树视图
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOpenGaussTreeView extends ShellDBTreeView<ShellOpenGaussClient> {

    /**
     * 构造OpenGauss数据库树视图
     */
    public ShellOpenGaussTreeView() {
        this.dragContent = "opengauss_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellOpenGaussClient> createRoot() {
        return new ShellOpenGaussRootTreeItem(this);
    }

    // 旧实现：与基类完全一致（只返回 new ShellDBTreeItemFilter<>()），已由 ShellDBTreeView#createItemFilter() 提供默认实现，原文注释保留待清理
//    @Override
//    protected ShellDBTreeItemFilter<ShellOpenGaussClient> createItemFilter() {
//        return new ShellDBTreeItemFilter<>();
//    }

    @Override
    public ShellOpenGaussRootTreeItem root() {
        return (ShellOpenGaussRootTreeItem) super.root();
    }
}
