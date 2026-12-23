package cn.oyzh.easyshell.trees.postgresql;

import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Postgresql数据库树节点
 *
 * @author oyzh
 * @since 2026-11-06
 */
public abstract class ShellPostgresqlTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellPostgresqlClient> {

    /**
     * 构造Postgresql数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellPostgresqlTreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
