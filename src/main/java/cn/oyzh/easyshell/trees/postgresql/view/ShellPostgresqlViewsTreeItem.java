package cn.oyzh.easyshell.trees.postgresql.view;

import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.event.postgresql.ShellPostgresqlEventUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.view.PostgresqlView;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * Postgresql数据库树视图类型节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellPostgresqlViewsTreeItem extends ShellDBViewGroupTreeItem<ShellDBObjectGroupTreeItemValue, PostgresqlView, ShellPostgresqlClient, ShellPostgresqlSchemaTreeItem> {

    /**
     * 构造Postgresql数据库树视图类型节点
     *
     * @param treeView 树视图
     */
    public ShellPostgresqlViewsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::view, ViewSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<PostgresqlView> selectItems() {
        // 注意：父节点是模式节点，dbName() 返回的是模式名，库名需通过 databaseName() 获取
        ShellPostgresqlSchemaTreeItem parent = this.parent();
        return this.client().selectViewsSimple(parent == null ? null : parent.databaseName(), this.dbName());
    }

    @Override
    protected ShellDBViewTreeItem<?, PostgresqlView, ShellPostgresqlClient, ?> createItemNode(PostgresqlView item) {
        return new ShellPostgresqlViewTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBViewTreeItem<?, PostgresqlView, ShellPostgresqlClient, ?> node, PostgresqlView item) {
        if (node instanceof ShellPostgresqlViewTreeItem viewItem) {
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
        PostgresqlView view = new PostgresqlView();
        view.setSchema(this.dbName());
        ShellPostgresqlEventUtil.designView(view, this.parent());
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
    public void addView(PostgresqlView view) {
        this.addItem(view);
    }
}
