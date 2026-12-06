// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueryGroupTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.mysql.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.mysql.ShellMysqlClient;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
//import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
//import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
//import cn.oyzh.fx.gui.tree.view.RichTreeView;
//
///**
// * mysql查询节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellMysqlQueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellMysqlClient, ShellMysqlQueriesTreeItem> {
//
//    /**
//     * 构造查询节点
//     *
//     * @param query    查询对象
//     * @param treeView 树视图
//     */
//    public ShellMysqlQueryTreeItem(ShellQuery query, RichTreeView treeView) {
//        super(treeView, query);
//        this.setValue(new ShellDBObjectTreeItemValue(this, this::queryName, QuerySVGGlyph::new));
//    }
//
//    @Override
//    protected void openQuery() {
//        ShellMysqlEventUtil.queryOpen(this.value(), this.dbItem());
//    }
//
//    @Override
//    protected void onDeleted() {
//        ShellMysqlEventUtil.queryDeleted(this);
//    }
//
//    @Override
//    protected void onRenamed(String oldName) {
//        ShellMysqlEventUtil.queryRenamed(this, oldName);
//    }
//
//    /**
//     * 获取所属数据库节点
//     *
//     * @return 数据库节点
//     */
//    public ShellMysqlDatabaseTreeItem dbItem() {
//        return this.parent().parent();
//    }
//}
//
