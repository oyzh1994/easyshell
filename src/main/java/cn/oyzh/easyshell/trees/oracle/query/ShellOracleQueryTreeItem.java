package cn.oyzh.easyshell.trees.oracle.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.oracle.ShellOracleEventUtil;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.oracle.schema.ShellOracleSchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * Oracle数据库树查询节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellOracleQueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellOracleClient, ShellOracleQueriesTreeItem> {

    /**
     * 构造Oracle数据库树查询节点
     *
     * @param query    查询对象
     * @param treeView 树视图
     */
    public ShellOracleQueryTreeItem(ShellQuery query, RichTreeView treeView) {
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
    public ShellOracleSchemaTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    protected void openQuery() {
        ShellOracleEventUtil.queryOpen(this.value(), this.dbItem());
    }

    @Override
    protected void onDeleted() {
        ShellOracleEventUtil.queryDeleted(this);
    }

    @Override
    protected void onRenamed(String oldName) {
        ShellOracleEventUtil.queryRenamed(this, oldName);
    }
}
