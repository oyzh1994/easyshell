package cn.oyzh.easyshell.trees.postgresql.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;

/**
 * Postgresql数据库树查询类型节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellPostgresqlQueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellPostgresqlClient, ShellPostgresqlSchemaTreeItem> {

    /**
     * 构造Postgresql数据库树查询类型节点
     *
     * @param treeView 树视图
     */
    public ShellPostgresqlQueriesTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    protected ShellDBQueryTreeItem<?, ShellPostgresqlClient, ?> createQueryNode(ShellQuery query) {
        return new ShellPostgresqlQueryTreeItem(query, this.getTreeView());
    }

    /**
     * 获取查询所属的数据库名称
     * <p>
     * PostgreSQL为三级结构，查询按「库+模式」保存与查询。
     *
     * @return 数据库名称
     */
    @Override
    protected String queryDatabase() {
        ShellPostgresqlSchemaTreeItem parent = this.parent();
        return parent == null ? null : parent.databaseName();
    }

    /**
     * 获取查询所属的模式名称
     *
     * @return 模式名称
     */
    @Override
    protected String querySchema() {
        ShellPostgresqlSchemaTreeItem parent = this.parent();
        return parent == null ? null : parent.schema();
    }

//    @Override
//    protected void onAddQuery() {
//        ShellPostgresqlEventUtil.queryAdd(this.parent());
//    }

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
