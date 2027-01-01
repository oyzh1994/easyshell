package cn.oyzh.easyshell.trees.garnet;

import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * 基础树节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public abstract class ShellGarnetTreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造redis树节点
     *
     * @param treeView 树视图
     */
    public ShellGarnetTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellGarnetTreeView getTreeView() {
        return (ShellGarnetTreeView) super.getTreeView();
    }
}
