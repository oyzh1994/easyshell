package cn.oyzh.easyshell.trees.sqlserver.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.sqlserver.ShellSqlServerEventUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * SqlServer数据库树查询节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellSqlServerQueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellSqlServerClient, ShellSqlServerQueriesTreeItem> {

    /**
     * 构造SqlServer数据库树查询节点
     *
     * @param query    查询对象
     * @param treeView 树视图
     */
    public ShellSqlServerQueryTreeItem(ShellQuery query, RichTreeView treeView) {
        super(treeView, query);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::queryName, QuerySVGGlyph::new));
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.dbName();
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellSqlServerSchemaTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    protected void openQuery() {
        ShellSqlServerEventUtil.queryOpen(this.value(), this.dbItem());
    }

    @Override
    protected void onDeleted() {
        ShellSqlServerEventUtil.queryDeleted(this);
    }

    @Override
    protected void onRenamed(String oldName) {
        ShellSqlServerEventUtil.queryRenamed(this, oldName);
    }
}
