package cn.oyzh.easyshell.trees.sqlite.view;

import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.sqlite.ShellSqliteEventUtil;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.view.SQLiteView;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * SQLite视图类型节点
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class ShellSqliteViewsTreeItem extends ShellDBViewGroupTreeItem<ShellDBObjectGroupTreeItemValue, SQLiteView, ShellSqliteClient, ShellSqliteRootTreeItem> {

    /**
     * 构造视图类型节点
     *
     * @param treeView 树视图
     */
    public ShellSqliteViewsTreeItem(RichTreeView treeView) {
        super(treeView);
        this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::view, ViewSVGGlyph::new, this::getObjectSize));
    }

    @Override
    protected List<SQLiteView> selectItems() {
        return this.client().<SQLiteView>selectViews(null, null);
    }

    @Override
    protected ShellDBViewTreeItem<?, SQLiteView, ShellSqliteClient, ?> createItemNode(SQLiteView item) {
        return new ShellSqliteViewTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBViewTreeItem<?, SQLiteView, ShellSqliteClient, ?> node, SQLiteView item) {
        if (node instanceof ShellSqliteViewTreeItem viewItem) {
            viewItem.value().copy(item);
        }
    }

    @Override
    protected MenuItem createAddMenuItem() {
        return MenuItemHelper.addView(() -> ShellSqliteEventUtil.designView(this.client(), null));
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
    public void addView(SQLiteView view) {
        if (view == null || StringUtil.isBlank(view.getName())) {
            return;
        }
        for (var child : this.richChildren()) {
            if (child instanceof ShellSqliteViewTreeItem item
                    && StringUtil.equals(item.viewName(), view.getName())) {
                this.refreshCount();
                return;
            }
        }
        this.addItem(view);
        this.expend();
        this.refreshCount();
    }

    /**
     * 刷新视图数量
     */
    public void refreshCount() {
        this.refresh();
    }
}
