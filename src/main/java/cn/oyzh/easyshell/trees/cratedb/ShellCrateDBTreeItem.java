package cn.oyzh.easyshell.trees.cratedb;

import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * CrateDB 树节点基类。
 *
 * @param <V> 节点值类型
 * @author oyzh
 * @since 2026-12-31
 */
public abstract class ShellCrateDBTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellCrateDBClient> {

    /**
     * 构造 CrateDB 树节点
     *
     * @param treeView 树视图
     */
    public ShellCrateDBTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellCrateDBTreeView getTreeView() {
        return (ShellCrateDBTreeView) super.getTreeView();
    }
}
