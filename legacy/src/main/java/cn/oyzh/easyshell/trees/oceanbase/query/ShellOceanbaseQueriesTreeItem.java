// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueriesTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.oceanbase.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
//import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
//import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
//
///**
// * oceanbase查询类型节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellOceanbaseQueriesTreeItem extends ShellDBQueriesTreeItem<ShellOceanbaseClient, ShellOceanbaseDatabaseTreeItem> {
//
//    /**
//     * 构造查询类型节点
//     *
//     * @param treeView 树视图
//     */
//    public ShellOceanbaseQueriesTreeItem(RichTreeView treeView) {
//        super(treeView);
//    }
//
//    @Override
//    protected ShellDBQueryTreeItem<?, ShellOceanbaseClient, ?> createQueryNode(ShellQuery query) {
//        return new ShellOceanbaseQueryTreeItem(query, this.getTreeView());
//    }
//
//    @Override
//    protected void onAddQuery() {
//        ShellOceanbaseEventUtil.queryAdd(this.parent());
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
