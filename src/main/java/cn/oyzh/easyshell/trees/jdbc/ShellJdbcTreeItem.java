package cn.oyzh.easyshell.trees.jdbc;

import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * 通用 JDBC 树节点基类。
 *
 * @param <V> 节点值类型
 * @author oyzh
 * @since 2026-12-16
 */
public abstract class ShellJdbcTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellJdbcClient> {

    /**
     * 构造通用 JDBC 树节点
     *
     * @param treeView 树视图
     */
    public ShellJdbcTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellJdbcTreeView getTreeView() {
        return (ShellJdbcTreeView) super.getTreeView();
    }
}
