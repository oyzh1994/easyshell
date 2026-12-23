// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueriesTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.sqlite.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
//import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.db.value.ShellDBQueryTreeItemValue;
//import cn.oyzh.fx.plus.glyph.svg.gui.QuerySVGGlyph;
//import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
//
///**
// * SQLite查询节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellSqliteQueryTreeItem extends ShellDBQueryTreeItem<ShellDBQueryTreeItemValue, ShellSqliteClient, ShellSqliteQueriesTreeItem> {
//
//    /**
//     * 构造查询节点
//     *
//     * @param query    查询对象
//     * @param treeView 树视图
//     */
//    public ShellSqliteQueryTreeItem(ShellQuery query, RichTreeView treeView) {
//        super(treeView, query);
//        super.setFilterable(true);
//        this.setValue(new ShellDBQueryTreeItemValue(this));
//    }
//
//    /**
//     * 刷新节点值
//     */
//    public void refreshValue() {
//        this.refresh();
//    }
//
//    @Override
//    protected void openQuery() {
//        ShellDBQueryEventUtil.queryOpen(this.value(), this.scopeItem());
//    }
//
//    @Override
//    protected void onDeleted() {
//        ShellSqliteEventUtil.queryDeleted(this.client(), this.value());
//    }
//
//    @Override
//    protected void onRenamed(String oldName) {
//        ShellSqliteEventUtil.queryRenamed(this.client(), this.value(), oldName);
//    }
//}
//
