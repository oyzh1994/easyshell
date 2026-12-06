// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueryGroupTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.sqlserver.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
//import cn.oyzh.fx.gui.tree.view.RichTreeView;
//
///**
// * SqlServer数据库树查询类型节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellSqlServerQueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellSqlServerClient, ShellSqlServerSchemaTreeItem> {
//
//    /**
//     * 构造SqlServer数据库树查询类型节点
//     *
//     * @param treeView 树视图
//     */
//    public ShellSqlServerQueriesTreeItem(RichTreeView treeView) {
//        super(treeView);
//    }
//
//    @Override
//    protected ShellDBQueryTreeItem<?, ShellSqlServerClient, ?> createQueryNode(ShellQuery query) {
//        return new ShellSqlServerQueryTreeItem(query, this.getTreeView());
//    }
//
//    @Override
//    protected String queryDatabase() {
//        ShellSqlServerSchemaTreeItem parent = this.parent();
//        return parent == null ? null : parent.dbName();
//    }
//
//    @Override
//    protected String querySchema() {
//        ShellSqlServerSchemaTreeItem parent = this.parent();
//        return parent == null ? null : parent.schema();
//    }
//
//    @Override
//    protected void onAddQuery() {
//        ShellSqlServerEventUtil.queryAdd(this.parent());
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
