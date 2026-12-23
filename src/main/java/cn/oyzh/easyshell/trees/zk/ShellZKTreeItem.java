package cn.oyzh.easyshell.trees.zk;

import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * 基础树节点
 *
 * @author oyzh
 * @since 2026-06-29
 */
public abstract class ShellZKTreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造zk树节点
     *
     * @param treeView 树视图
     */
    public ShellZKTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellZKTreeView getTreeView() {
        return (ShellZKTreeView) super.getTreeView();
    }
}
