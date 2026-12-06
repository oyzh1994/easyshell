// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueryGroupTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.dameng.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.dameng.ShellDamengClient;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
//import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
//import cn.oyzh.fx.gui.tree.view.RichTreeView;
//
///**
// * Dameng数据库树查询节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDamengQueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellDamengClient, ShellDamengQueriesTreeItem> {
//
//    /**
//     * 构造Dameng数据库树查询节点
//     *
//     * @param query    查询对象
//     * @param treeView 树视图
//     */
//    public ShellDamengQueryTreeItem(ShellQuery query, RichTreeView treeView) {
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
//    public ShellDamengSchemaTreeItem dbItem() {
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
//        ShellDBQueryEventUtil.queryDeleted(this);
//    }
//
//    @Override
//    protected void onRenamed(String oldName) {
//        ShellDamengEventUtil.queryRenamed(this, oldName);
//    }
//}
//
