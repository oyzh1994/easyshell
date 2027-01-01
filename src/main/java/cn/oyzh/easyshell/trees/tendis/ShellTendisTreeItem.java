package cn.oyzh.easyshell.trees.tendis;

import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * 基础树节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class ShellTendisTreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造redis树节点
     *
     * @param treeView 树视图
     */
    public ShellTendisTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellTendisTreeView getTreeView() {
        return (ShellTendisTreeView) super.getTreeView();
    }
}
