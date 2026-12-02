package cn.oyzh.easyshell.trees.h2.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.h2.ShellH2EventUtil;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * H2查询节点
 *
 * @author oyzh
 * @since 2026-11-02
 */
public class ShellH2QueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellH2Client, ShellH2QueriesTreeItem> {

    /**
     * 构造查询节点
     *
     * @param query    查询对象
     * @param treeView 树视图
     */
    public ShellH2QueryTreeItem(ShellQuery query, RichTreeView treeView) {
        super(treeView, query);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::queryName, QuerySVGGlyph::new));
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellH2SchemaTreeItem schemaItem() {
        return this.scopeItem();
    }

    /**
     * 刷新节点值
     */
    public void refreshValue() {
        this.refresh();
    }

    @Override
    protected void openQuery() {
        ShellH2EventUtil.queryOpen(this.client(), this.value());
    }

    @Override
    protected void onDeleted() {
        ShellH2EventUtil.queryDeleted(this.client(), this.value());
    }

    @Override
    protected void onRenamed(String oldName) {
        ShellH2EventUtil.queryRenamed(this.client(), this.value(), oldName);
    }
}
