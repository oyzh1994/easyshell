package cn.oyzh.easyshell.trees.duckdb;

import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Duckdb 树节点基类。
 *
 * @param <V> 节点值类型
 * @author oyzh
 * @since 2026-12-19
 */
public abstract class ShellDuckdbTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellDuckdbClient> {

    /**
     * 构造 Duckdb 树节点
     *
     * @param treeView 树视图
     */
    public ShellDuckdbTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellDuckdbTreeView getTreeView() {
        return (ShellDuckdbTreeView) super.getTreeView();
    }
}
