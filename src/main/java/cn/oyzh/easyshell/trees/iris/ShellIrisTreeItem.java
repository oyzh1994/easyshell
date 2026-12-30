package cn.oyzh.easyshell.trees.iris;

import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Iris数据库树节点
 *
 * @author oyzh
 * @since 2026-12-30
 */
public abstract class ShellIrisTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellIrisClient> {

    /**
     * 构造Iris数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellIrisTreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
