// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueryGroupTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.postgresql.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
//import cn.oyzh.fx.gui.tree.view.RichTreeView;
//
///**
// * Postgresql数据库树查询类型节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellPostgresqlQueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellPostgresqlClient, ShellPostgresqlSchemaTreeItem> {
//
//    /**
//     * 构造Postgresql数据库树查询类型节点
//     *
//     * @param treeView 树视图
//     */
//    public ShellPostgresqlQueriesTreeItem(RichTreeView treeView) {
//        super(treeView);
//    }
//
//    @Override
//    protected ShellDBQueryTreeItem<?, ShellPostgresqlClient, ?> createQueryNode(ShellQuery query) {
//        return new ShellPostgresqlQueryTreeItem(query, this.getTreeView());
//    }
//
//    @Override
//    protected String queryDatabase() {
//        ShellPostgresqlSchemaTreeItem parent = this.parent();
//        return parent == null ? null : parent.dbName();
//    }
//
//    @Override
//    protected String querySchema() {
//        ShellPostgresqlSchemaTreeItem parent = this.parent();
//        return parent == null ? null : parent.schema();
//    }
//
//    @Override
//    protected void onAddQuery() {
//        ShellPostgresqlEventUtil.queryAdd(this.parent());
//    }
//
//    /**
//     * 新增查询子节点
//     *
//     * @param query 查询对象
//     */
//    public void addChild(ShellQuery query) {
//        this.addQuery(query);
//    }
//
//    /**
//     * 获取查询数量
//     *
//     * @return 查询数量
//     */
//    public int querySize() {
//        return this.getQuerySize();
//    }
//}
//
