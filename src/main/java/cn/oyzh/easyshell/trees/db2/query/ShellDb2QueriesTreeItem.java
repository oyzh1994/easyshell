package cn.oyzh.easyshell.trees.db2.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.db2.ShellDb2EventUtil;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * Db2数据库树查询类型节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2QueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellDb2Client, ShellDb2SchemaTreeItem> {

    /**
     * 构造Db2数据库树查询类型节点
     *
     * @param treeView 树视图
     */
    public ShellDb2QueriesTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    protected ShellDBQueryTreeItem<?, ShellDb2Client, ?> createQueryNode(ShellQuery query) {
        return new ShellDb2QueryTreeItem(query, this.getTreeView());
    }

    @Override
    protected void onAddQuery() {
        ShellDb2EventUtil.queryAdd(this.parent());
    }

    /**
     * 新增查询子节点
     *
     * @param query 查询对象
     */
    public void addChild(ShellQuery query) {
        this.addQuery(query);
    }

    /**
     * 获取查询数量
     *
     * @return 查询数量
     */
    public int querySize() {
        return this.getQuerySize();
    }
}
