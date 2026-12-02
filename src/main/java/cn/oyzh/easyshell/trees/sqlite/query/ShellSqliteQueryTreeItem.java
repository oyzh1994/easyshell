package cn.oyzh.easyshell.trees.sqlite.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.sqlite.ShellSqliteEventUtil;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * SQLite查询节点
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class ShellSqliteQueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellSqliteClient, ShellSqliteQueriesTreeItem> {

    /**
     * 构造查询节点
     *
     * @param query    查询对象
     * @param treeView 树视图
     */
    public ShellSqliteQueryTreeItem(ShellQuery query, RichTreeView treeView) {
        super(treeView, query);
        super.setFilterable(true);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::queryName, QuerySVGGlyph::new));
    }

    /**
     * 刷新节点值
     */
    public void refreshValue() {
        this.refresh();
    }

    @Override
    protected void openQuery() {
        ShellSqliteEventUtil.queryOpen(this.client(), this.value());
    }

    @Override
    protected void onDeleted() {
        ShellSqliteEventUtil.queryDeleted(this.client(), this.value());
    }

    @Override
    protected void onRenamed(String oldName) {
        ShellSqliteEventUtil.queryRenamed(this.client(), this.value(), oldName);
    }
}
