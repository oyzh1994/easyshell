package cn.oyzh.easyshell.trees.sqlserver.view;

import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.event.sqlserver.ShellSqlServerEventUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.view.SqlServerView;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * SqlServer数据库树视图类型节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellSqlServerViewsTreeItem extends ShellDBViewGroupTreeItem<ShellDBObjectGroupTreeItemValue, SqlServerView, ShellSqlServerClient, ShellSqlServerSchemaTreeItem> {

    /**
     * 构造SqlServer数据库树视图类型节点
     *
     * @param treeView 树视图
     */
    public ShellSqlServerViewsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::view, ViewSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<SqlServerView> selectItems() {
        // 注意：父节点是模式节点，dbName() 返回的是模式名，库名需通过 databaseName() 获取
        ShellSqlServerSchemaTreeItem parent = this.parent();
        return this.client().selectViewsSimple(parent == null ? null : parent.databaseName(), this.dbName());
    }

    @Override
    protected ShellDBViewTreeItem<?, SqlServerView, ShellSqlServerClient, ?> createItemNode(SqlServerView item) {
        return new ShellSqlServerViewTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBViewTreeItem<?, SqlServerView, ShellSqlServerClient, ?> node, SqlServerView item) {
        if (node instanceof ShellSqlServerViewTreeItem viewItem) {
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
        SqlServerView view = new SqlServerView();
        view.setDbName(this.parent().databaseName());
        view.setSchema(this.dbName());
        ShellSqlServerEventUtil.designView(view, this.parent());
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
    public void addView(SqlServerView view) {
        this.addItem(view);
    }
}
