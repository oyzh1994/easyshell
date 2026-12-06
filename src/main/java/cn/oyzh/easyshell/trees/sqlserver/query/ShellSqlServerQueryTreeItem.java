// 已停用：查询分组与查询节点已由 trees/db/query 下的 ShellDBQueryGroupTreeItem / ShellDBQueryTreeItem 统一实现，方言直接使用公共实现
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.trees.sqlserver.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
//import cn.oyzh.easyshell.trees.db.query.ShellDBQueryTreeItem;
//import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
//import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
//import cn.oyzh.fx.gui.svg.glyph.QuerySVGGlyph;
//import cn.oyzh.fx.gui.tree.view.RichTreeView;
//
///**
// * SqlServer数据库树查询节点
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellSqlServerQueryTreeItem extends ShellDBQueryTreeItem<ShellDBObjectTreeItemValue, ShellSqlServerClient, ShellSqlServerQueriesTreeItem> {
//
//    /**
//     * 构造SqlServer数据库树查询节点
//     *
//     * @param query    查询对象
//     * @param treeView 树视图
//     */
//    public ShellSqlServerQueryTreeItem(ShellQuery query, RichTreeView treeView) {
//        super(treeView, query);
//        this.setValue(new ShellDBObjectTreeItemValue(this, this::queryName, QuerySVGGlyph::new));
//    }
//
//    /**
//     * 获取模式名称
//     * <p>
//     * 优先取查询对象保存的模式名称，历史数据回退到所在节点的作用域名称。
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        String schema = this.value().getSchema();
//        return schema == null ? this.dbName() : schema;
//    }
//
//    /**
//     * 获取数据库名称
//     *
//     * @return 数据库名称
//     */
//    public String database() {
//        return this.value().getDbName();
//    }
//
//    /**
//     * 获取所属模式节点
//     *
//     * @return 模式节点
//     */
//    public ShellSqlServerSchemaTreeItem dbItem() {
//        return this.parent().parent();
//    }
//
//    @Override
//    protected void openQuery() {
//        ShellSqlServerEventUtil.queryOpen(this.value(), this.dbItem());
//    }
//
//    @Override
//    protected void onDeleted() {
//        ShellSqlServerEventUtil.queryDeleted(this);
//    }
//
//    @Override
//    protected void onRenamed(String oldName) {
//        ShellSqlServerEventUtil.queryRenamed(this, oldName);
//    }
//}
//
