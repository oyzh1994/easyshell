package cn.oyzh.easyshell.trees.postgresql.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.postgresql.ShellPostgresqlEventUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * Postgresql数据库树查询节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellPostgresqlQueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellPostgresqlClient, ShellPostgresqlQueriesTreeItem> {

    /**
     * 构造Postgresql数据库树查询节点
     *
     * @param query    查询对象
     * @param treeView 树视图
     */
    public ShellPostgresqlQueryTreeItem(ShellQuery query, RichTreeView treeView) {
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
    public ShellPostgresqlSchemaTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    protected void openQuery() {
        ShellPostgresqlEventUtil.queryOpen(this.value(), this.dbItem());
    }

    @Override
    protected void onDeleted() {
        ShellPostgresqlEventUtil.queryDeleted(this);
    }

    @Override
    protected void onRenamed(String oldName) {
        ShellPostgresqlEventUtil.queryRenamed(this, oldName);
    }
}
