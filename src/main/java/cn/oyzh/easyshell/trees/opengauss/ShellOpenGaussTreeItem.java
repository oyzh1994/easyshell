package cn.oyzh.easyshell.trees.opengauss;

import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * OpenGauss数据库树节点
 *
 * @author oyzh
 * @since 2026-12-24
 */
public abstract class ShellOpenGaussTreeItem<V extends RichTreeItemValue> extends ShellDBTreeItem<V, ShellOpenGaussClient> {

    /**
     * 构造OpenGauss数据库树节点
     *
     * @param treeView 树视图
     */
    public ShellOpenGaussTreeItem(RichTreeView treeView) {
        super(treeView);
    }
}
