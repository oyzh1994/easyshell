package cn.oyzh.easyshell.trees.sqlserver.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.sqlserver.ShellSqlServerEventUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * SqlServer数据库树查询类型节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellSqlServerQueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellSqlServerClient, ShellSqlServerSchemaTreeItem> {

    /**
     * 构造SqlServer数据库树查询类型节点
     *
     * @param treeView 树视图
     */
    public ShellSqlServerQueriesTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    protected ShellDBQueryTreeItem<?, ShellSqlServerClient, ?> createQueryNode(ShellQuery query) {
        return new ShellSqlServerQueryTreeItem(query, this.getTreeView());
    }

    @Override
    protected void onAddQuery() {
        ShellSqlServerEventUtil.queryAdd(this.parent());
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
