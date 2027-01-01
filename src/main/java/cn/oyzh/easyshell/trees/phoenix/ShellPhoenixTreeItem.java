package cn.oyzh.easyshell.trees.phoenix;

import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Phoenix 树节点基类。
 *
 * @param <V> 节点值类型
 * @author oyzh
 * @since 2026-12-31
 */
public abstract class ShellPhoenixTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellPhoenixClient> {

    /**
     * 构造 Phoenix 树节点
     *
     * @param treeView 树视图
     */
    public ShellPhoenixTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellPhoenixTreeView getTreeView() {
        return (ShellPhoenixTreeView) super.getTreeView();
    }
}
