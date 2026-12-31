package cn.oyzh.easyshell.trees.questdb;

import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * QuestDB 树节点基类。
 *
 * @param <V> 节点值类型
 * @author oyzh
 * @since 2026-12-31
 */
public abstract class ShellQuestdbTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellQuestdbClient> {

    /**
     * 构造 QuestDB 树节点
     *
     * @param treeView 树视图
     */
    public ShellQuestdbTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    public ShellQuestdbTreeView getTreeView() {
        return (ShellQuestdbTreeView) super.getTreeView();
    }
}
