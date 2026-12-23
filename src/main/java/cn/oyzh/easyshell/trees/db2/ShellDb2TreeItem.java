package cn.oyzh.easyshell.trees.db2;

import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Db2数据库树节点
 *
 * @author oyzh
 * @since 2026-11-29
 */
public abstract class ShellDb2TreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellDb2Client> {

    /**
     * 构造Db2数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellDb2TreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
