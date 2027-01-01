package cn.oyzh.easyshell.trees.cockroachdb;

import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * CockroachDB数据库树节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class ShellCockroachDBTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellCockroachDBClient> {

    /**
     * 构造CockroachDB数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellCockroachDBTreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
