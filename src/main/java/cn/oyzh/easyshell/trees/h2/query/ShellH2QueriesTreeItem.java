// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueryGroupTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.h2.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.h2.ShellH2Client;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
//import cn.oyzh.fx.gui.tree.view.RichTreeView;
//
//import java.util.ArrayList;
//import java.util.LinkedHashMap;
//import java.util.List;
//
///**
// * H2查询类型节点
// *
// * @author oyzh
// * @since 2026-11-03
// */
//public class ShellH2QueriesTreeItem extends ShellDBQueryGroupTreeItem<ShellH2Client, ShellH2SchemaTreeItem> {
//
//    /**
//     * 构造查询类型节点
//     *
//     * @param treeView 树视图
//     */
//    public ShellH2QueriesTreeItem(RichTreeView treeView) {
//        super(treeView);
//    }
//
//    @Override
//    protected ShellDBQueryTreeItem<?, ShellH2Client, ?> createQueryNode(ShellQuery query) {
//        return new ShellH2QueryTreeItem(query, this.getTreeView());
//    }
//
//    @Override
//    protected void onAddQuery() {
//        ShellQuery query = new ShellQuery();
//        query.setDbName(this.dbName());
//        ShellH2EventUtil.queryOpen(this.client(), query);
//    }
//
//    /**
//     * 加载查询列表
//     * <p>
//     * 兼容历史版本把查询存放在 main 库下的数据，首次加载时迁移到当前库并合并结果。
//     *
//     * @return 查询列表
//     */
//    @Override
//    protected List<ShellQuery> loadQueries() {
//        String iid = this.info().getId();
//        List<ShellQuery> queries = ShellQueryStore.INSTANCE.list(iid, this.dbName());
//        if (!StringUtil.equalsIgnoreCase(this.dbName(), this.client().schema())) {
//            return queries;
//        }
//        List<ShellQuery> legacy = ShellQueryStore.INSTANCE.list(iid, "main");
//        if (legacy == null || legacy.isEmpty()) {
//            return queries;
//        }
//        for (ShellQuery query : legacy) {
//            query.setDbName(this.dbName());
//            ShellQueryStore.INSTANCE.update(query);
//        }
//        List<ShellQuery> merged = new ArrayList<>();
//        if (queries != null) {
//            merged.addAll(queries);
//        }
//        merged.addAll(legacy);
//        return merged.stream()
//                .collect(java.util.stream.Collectors.toMap(
//                        ShellQuery::getUid, item -> item,
//                        (left, right) -> left, LinkedHashMap::new))
//                .values().stream().toList();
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
//            if (child instanceof ShellH2QueryTreeItem item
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
//            if (child instanceof ShellH2QueryTreeItem item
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
//     * 新增查询并刷新排序
//     *
//     * @param query 查询对象
//     */
//    @Override
//    public void addQuery(ShellQuery query) {
//        if (StringUtil.isBlank(query.getDbName())) {
//            query.setDbName(this.dbName());
//        }
//        super.addQuery(query);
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
