// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueryGroupTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.db2.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.db2.ShellDb2Client;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
//import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
//import cn.oyzh.fx.gui.tree.view.RichTreeView;
//
///**
// * Db2数据库树查询节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2QueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellDb2Client, ShellDb2QueriesTreeItem> {
//
//    /**
//     * 构造Db2数据库树查询节点
//     *
//     * @param query    查询对象
//     * @param treeView 树视图
//     */
//    public ShellDb2QueryTreeItem(ShellQuery query, RichTreeView treeView) {
//        super(treeView, query);
//        this.setValue(new ShellDBObjectTreeItemValue(this, this::queryName, QuerySVGGlyph::new));
//    }
//
//    /**
//     * 获取模式名称
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        return this.dbName();
//    }
//
//    /**
//     * 获取所属模式节点
//     *
//     * @return 模式节点
//     */
//    public ShellDb2SchemaTreeItem dbItem() {
//        return this.parent().parent();
//    }
//
//    @Override
//    protected void openQuery() {
//        ShellDBQueryEventUtil.queryOpen(this.value(), this.dbItem());
//    }
//
//    @Override
//    protected void onDeleted() {
//        ShellDb2EventUtil.queryDeleted(this);
//    }
//
//    @Override
//    protected void onRenamed(String oldName) {
//        ShellDb2EventUtil.queryRenamed(this, oldName);
//    }
//}
//
