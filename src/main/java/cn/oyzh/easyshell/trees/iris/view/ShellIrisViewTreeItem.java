package cn.oyzh.easyshell.trees.iris.view;

import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisView;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBViewTreeItemValue;
import cn.oyzh.easyshell.trees.iris.schema.ShellIrisSchemaTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

/**
 * Iris数据库树视图节点
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisViewTreeItem extends ShellDBViewTreeItem<ShellDBViewTreeItemValue, IrisView, ShellIrisClient, ShellDBViewsTreeItem<ShellIrisClient>> {

    /**
     * 构造Iris数据库树视图节点
     *
     * @param view     视图
     * @param treeView 树视图
     */
    public ShellIrisViewTreeItem(IrisView view, RichTreeView treeView) {
        super(treeView, view);
        this.setValue(new ShellDBViewTreeItemValue(this));
    }

    @Override
    public ShellIrisSchemaTreeItem dbItem() {
        return (ShellIrisSchemaTreeItem) this.parent().parent();
    }

    @Override
    protected ShellInfoDefinition loadViewInfo() {
        IrisView view = this.dbItem().selectView(this.viewName());
        if (view == null) {
            return null;
        }
        return ShellInfoDefinition.of(this.getDialect(), view.getName())
                .comment(view.getComment())
                .definition(view.getDefinition())
                .createDefinition(view.getCreateDefinition());
    }

}
