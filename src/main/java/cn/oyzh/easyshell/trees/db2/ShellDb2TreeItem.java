package cn.oyzh.easyshell.trees.db2;


import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * Db2数据库树节点基类
 *
 * @author oyzh
 * @since 2026-09-02
 */
public abstract class ShellDb2TreeItem<V extends RichTreeItemValue> extends RichTreeItem<V> {

    /**
     * 构造Db2数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellDb2TreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellDb2TreeView getTreeView() {
        return (ShellDb2TreeView) super.getTreeView();
    }
}
