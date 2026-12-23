package cn.oyzh.easyshell.trees.sqlite;

import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * SQLite树节点基类
 *
 * @param <V> 节点值类型
 * @author oyzh
 * @since 2026-11-03
 */
public abstract class ShellSqliteTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellSqliteClient> {

    /**
     * 构造SQLite树节点
     *
     * @param treeView 树视图
     */
    public ShellSqliteTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellSqliteTreeView getTreeView() {
        return (ShellSqliteTreeView) super.getTreeView();
    }
}
