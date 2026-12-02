package cn.oyzh.easyshell.trees.oracle;

import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * Oracle数据库树节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellOracleTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellOracleClient> {

    /**
     * 构造Oracle数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellOracleTreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
