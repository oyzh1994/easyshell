package cn.oyzh.easyshell.trees.dameng;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Dameng数据库树节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public abstract class ShellDamengTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellDamengClient> {

    /**
     * 构造Dameng数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellDamengTreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
