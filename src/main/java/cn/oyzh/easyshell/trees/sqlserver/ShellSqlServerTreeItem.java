package cn.oyzh.easyshell.trees.sqlserver;

import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * SqlServer数据库树节点
 *
 * @author oyzh
 * @since 2026-11-22
 */
public abstract class ShellSqlServerTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellSqlServerClient> {

    /**
     * 构造SqlServer数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellSqlServerTreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
