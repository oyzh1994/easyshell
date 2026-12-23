package cn.oyzh.easyshell.trees.access;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Access 树节点基类。
 *
 * @param <V> 节点值类型
 * @author oyzh
 * @since 2026-12-19
 */
public abstract class ShellAccessTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellAccessClient> {

    /**
     * 构造 Access 树节点
     *
     * @param treeView 树视图
     */
    public ShellAccessTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellAccessTreeView getTreeView() {
        return (ShellAccessTreeView) super.getTreeView();
    }
}
