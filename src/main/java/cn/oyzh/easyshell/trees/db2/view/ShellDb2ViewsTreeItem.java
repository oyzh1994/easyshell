package cn.oyzh.easyshell.trees.db2.view;

import cn.oyzh.easyshell.event.db2.ShellDb2EventUtil;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.view.Db2View;
import cn.oyzh.easyshell.trees.db.DBObjectGroupTreeItem;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * Db2数据库树视图类型节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2ViewsTreeItem extends DBObjectGroupTreeItem<DBObjectGroupTreeItemValue, Db2View, ShellDb2Client, ShellDb2SchemaTreeItem> {

    /**
     * 构造Db2数据库树视图类型节点
     *
     * @param treeView 树视图
     */
    public ShellDb2ViewsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new DBObjectGroupTreeItemValue(this, I18nHelper::view, ViewSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<Db2View> selectItems() {
        return this.client().selectViewsSimple(this.dbName());
    }

    @Override
    protected DBObjectTreeItem<?, Db2View, ShellDb2Client, ?> createItemNode(Db2View item) {
        return new ShellDb2ViewTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(DBObjectTreeItem<?, Db2View, ShellDb2Client, ?> node, Db2View item) {
        if (node instanceof ShellDb2ViewTreeItem viewItem) {
            viewItem.value().copy(item);
        }
    }

    @Override
    protected MenuItem createAddMenuItem() {
        return MenuItemHelper.addView(this::addView);
    }

    /**
     * 新增视图
     */
    private void addView() {
        Db2View view = new Db2View();
        view.setSchema(this.dbName());
        ShellDb2EventUtil.designView(view, this.parent());
    }

    /**
     * 获取视图数量
     *
     * @return 视图数量
     */
    public Integer getViewSize() {
        return this.getObjectSize();
    }

    /**
     * 新增视图并刷新排序
     *
     * @param view 视图对象
     */
    public void addView(Db2View view) {
        this.addItem(view);
    }
}
