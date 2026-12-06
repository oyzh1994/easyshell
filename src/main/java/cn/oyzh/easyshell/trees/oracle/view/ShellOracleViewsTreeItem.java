package cn.oyzh.easyshell.trees.oracle.view;

import cn.oyzh.easyshell.event.db.view.ShellDBViewEventUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.event.oracle.ShellOracleEventUtil;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.view.OracleView;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * Oracle数据库树视图类型节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleViewsTreeItem extends ShellDBViewGroupTreeItem<ShellDBObjectGroupTreeItemValue, OracleView, ShellOracleClient, ShellOracleSchemaTreeItem> {

    /**
     * 构造Oracle数据库树视图类型节点
     *
     * @param treeView 树视图
     */
    public ShellOracleViewsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::view, ViewSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<OracleView> selectItems() {
        return this.client().selectViewsSimple(null, this.dbName());
    }

    @Override
    protected ShellDBViewTreeItem<?, OracleView, ShellOracleClient, ?> createItemNode(OracleView item) {
        return new ShellOracleViewTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBViewTreeItem<?, OracleView, ShellOracleClient, ?> node, OracleView item) {
        if (node instanceof ShellOracleViewTreeItem viewItem) {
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
        OracleView view = new OracleView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        ShellDBViewEventUtil.designView(view, this.parent());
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
    public void addView(OracleView view) {
        this.addItem(view);
    }
}
