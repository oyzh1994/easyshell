package cn.oyzh.easyshell.trees.firebird;

import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Firebird数据库树节点
 *
 * @author oyzh
 * @since 2026-12-29
 */
public abstract class ShellFirebirdTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellFirebirdClient> {

    /**
     * 构造Firebird数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellFirebirdTreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
