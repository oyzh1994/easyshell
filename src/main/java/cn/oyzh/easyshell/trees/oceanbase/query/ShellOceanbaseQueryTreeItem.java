// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueriesTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.oceanbase.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
//import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.db.value.ShellDBQueryTreeItemValue;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.fx.plus.glyph.svg.gui.QuerySVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
//
///**
// * oceanbase查询节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellOceanbaseQueryTreeItem extends ShellDBQueryTreeItem<ShellDBQueryTreeItemValue, ShellOceanbaseClient, ShellOceanbaseQueriesTreeItem> {
//
//    /**
//     * 构造查询节点
//     *
//     * @param query    查询对象
//     * @param treeView 树视图
//     */
//    public ShellOceanbaseQueryTreeItem(ShellQuery query, RichTreeView treeView) {
//        super(treeView, query);
//        this.setValue(new ShellDBQueryTreeItemValue(this));
//    }
//
//    @Override
//    protected void openQuery() {
//        ShellOceanbaseEventUtil.queryOpen(this.value(), this.dbItem());
//    }
//
//    @Override
//    protected void onDeleted() {
//        ShellOceanbaseEventUtil.queryDeleted(this);
//    }
//
//    @Override
//    protected void onRenamed(String oldName) {
//        ShellOceanbaseEventUtil.queryRenamed(this, oldName);
//    }
//
//    /**
//     * 获取所属数据库节点
//     *
//     * @return 数据库节点
//     */
//    public ShellOceanbaseDatabaseTreeItem dbItem() {
//        return this.parent().parent();
//    }
//}
//
