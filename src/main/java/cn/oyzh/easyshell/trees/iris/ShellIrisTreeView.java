package cn.oyzh.easyshell.trees.iris;

import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeView;
import cn.oyzh.easyshell.trees.iris.root.ShellIrisRootTreeItem;

/**
 * Iris数据库树视图
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisTreeView extends ShellDBTreeView<ShellIrisClient> {

    /**
     * 构造Iris数据库树视图
     */
    public ShellIrisTreeView() {
        this.dragContent = "iris_tree_drag";
    }

    @Override
    protected ShellDBTreeItem<?, ShellIrisClient> createRoot() {
        return new ShellIrisRootTreeItem(this);
    }

    @Override
    public ShellIrisRootTreeItem root() {
        return (ShellIrisRootTreeItem) super.root();
    }
}
