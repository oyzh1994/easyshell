// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueryGroupTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.dameng.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.dameng.ShellDamengClient;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.dameng.schema.ShellDamengSchemaTreeItem;
//import cn.oyzh.fx.gui.tree.view.RichTreeView;
//
///**
// * Dameng数据库树查询类型节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDamengQueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellDamengClient, ShellDamengSchemaTreeItem> {
//
//    /**
//     * 构造Dameng数据库树查询类型节点
//     *
//     * @param treeView 树视图
//     */
//    public ShellDamengQueriesTreeItem(RichTreeView treeView) {
//        super(treeView);
//    }
//
//    @Override
//    protected ShellDBQueryTreeItem<?, ShellDamengClient, ?> createQueryNode(ShellQuery query) {
//        return new ShellDamengQueryTreeItem(query, this.getTreeView());
//    }
//
//    @Override
//    protected void onAddQuery() {
//        ShellDamengEventUtil.queryAdd(this.parent());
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
