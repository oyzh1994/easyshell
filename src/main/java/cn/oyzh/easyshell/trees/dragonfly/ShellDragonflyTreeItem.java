package cn.oyzh.easyshell.trees.dragonfly;

import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * 基础树节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class ShellDragonflyTreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造dragonfly树节点
     *
     * @param treeView 树视图
     */
    public ShellDragonflyTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellDragonflyTreeView getTreeView() {
        return (ShellDragonflyTreeView) super.getTreeView();
    }
}
