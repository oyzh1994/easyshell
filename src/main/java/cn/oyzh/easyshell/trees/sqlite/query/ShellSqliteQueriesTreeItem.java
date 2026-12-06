// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueryGroupTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.sqlite.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
//import cn.oyzh.fx.gui.tree.view.RichTreeView;
//
//import java.util.ArrayList;
//
///**
// * SQLite查询类型节点
// *
// * @author oyzh
// * @since 2026-11-03
// */
//public class ShellSqliteQueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellSqliteClient, ShellSqliteRootTreeItem> {
//
//    /**
//     * 构造查询类型节点
//     *
//     * @param treeView 树视图
//     */
//    public ShellSqliteQueriesTreeItem(RichTreeView treeView) {
//        super(treeView);
//    }
//
//    @Override
//    protected ShellDBQueryTreeItem<?, ShellSqliteClient, ?> createQueryNode(ShellQuery query) {
//        return new ShellSqliteQueryTreeItem(query, this.getTreeView());
//    }
//
//    @Override
//    protected void onAddQuery() {
//        ShellSqliteEventUtil.queryOpen(this.client(), null);
//    }
//
//    /**
//     * 新增或更新查询子节点
//     *
//     * @param query 查询对象
//     */
//    @Override
//    public void upsertQuery(ShellQuery query) {
//        if (query == null) {
//            return;
//        }
//        for (var child : this.unfilteredChildren()) {
//            if (child instanceof ShellSqliteQueryTreeItem item
//                    && StringUtil.equals(item.value().getUid(), query.getUid())) {
//                // 树节点可能和已打开标签页持有不同的查询实例，需要整体同步，避免重新打开时读到旧内容
//                ShellQuery value = item.value();
//                value.setName(query.getName());
//                value.setContent(query.getContent());
//                value.setIid(query.getIid());
//                value.setDbName(query.getDbName());
//                value.setDbIndex(query.getDbIndex());
//                item.refreshValue();
//                this.doSort();
//                this.clearQuerySize();
//                this.refresh();
//                return;
//            }
//        }
//        this.addQuery(query);
//        this.expend();
//    }
//
//    /**
//     * 删除查询子节点
//     *
//     * @param query 查询对象
//     */
//    @Override
//    public void removeQuery(ShellQuery query) {
//        if (query == null) {
//            return;
//        }
//        for (var child : new ArrayList<>(this.unfilteredChildren())) {
//            if (child instanceof ShellSqliteQueryTreeItem item
//                    && StringUtil.equals(item.value().getUid(), query.getUid())) {
//                this.removeChild(item);
//                break;
//            }
//        }
//        this.doFilter();
//        this.clearQuerySize();
//        this.refresh();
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
