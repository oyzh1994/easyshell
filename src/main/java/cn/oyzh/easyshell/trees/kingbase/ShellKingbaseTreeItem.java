package cn.oyzh.easyshell.trees.kingbase;

import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Kingbase数据库树节点
 *
 * @author oyzh
 * @since 2026-11-06
 */
public abstract class ShellKingbaseTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellKingbaseClient> {

    /**
     * 构造Kingbase数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellKingbaseTreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
