package cn.oyzh.easyshell.trees.dameng.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.dameng.ShellDamengEventUtil;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * Dameng数据库树查询节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDamengQueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellDamengClient, ShellDamengQueriesTreeItem> {

    /**
     * 构造Dameng数据库树查询节点
     *
     * @param query    查询对象
     * @param treeView 树视图
     */
    public ShellDamengQueryTreeItem(ShellQuery query, RichTreeView treeView) {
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
    public ShellDamengSchemaTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    protected void openQuery() {
        ShellDamengEventUtil.queryOpen(this.value(), this.dbItem());
    }

    @Override
    protected void onDeleted() {
        ShellDamengEventUtil.queryDeleted(this);
    }

    @Override
    protected void onRenamed(String oldName) {
        ShellDamengEventUtil.queryRenamed(this, oldName);
    }
}
