// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueriesTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.mariadb.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
//import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.db.value.ShellDBQueryTreeItemValue;
//import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
//import cn.oyzh.fx.plus.glyph.svg.gui.QuerySVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
//
///**
// * mariadb查询节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellMariadbQueryTreeItem extends ShellDBQueryTreeItem<ShellDBQueryTreeItemValue, ShellMariadbClient, ShellMariadbQueriesTreeItem> {
//
//    /**
//     * 构造查询节点
//     *
//     * @param query    查询对象
//     * @param treeView 树视图
//     */
//    public ShellMariadbQueryTreeItem(ShellQuery query, RichTreeView treeView) {
//        super(treeView, query);
//        this.setValue(new ShellDBQueryTreeItemValue(this));
//    }
//
//    @Override
//    protected void openQuery() {
//        ShellMariadbEventUtil.queryOpen(this.value(), this.dbItem());
//    }
//
//    @Override
//    protected void onDeleted() {
//        ShellMariadbEventUtil.queryDeleted(this);
//    }
//
//    @Override
//    protected void onRenamed(String oldName) {
//        ShellMariadbEventUtil.queryRenamed(this, oldName);
//    }
//
//    /**
//     * 获取所属数据库节点
//     *
//     * @return 数据库节点
//     */
//    public ShellMariadbDatabaseTreeItem dbItem() {
//        return this.parent().parent();
//    }
//}
//
