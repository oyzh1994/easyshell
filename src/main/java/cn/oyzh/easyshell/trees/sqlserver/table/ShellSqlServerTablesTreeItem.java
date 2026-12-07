// 已停用：表/视图分组已由 trees/db/group/ShellDBTableGroupTreeItem 与 ShellDBViewGroupTreeItem 统一实现，
// 全方言共用同一份代码，具体表/视图节点类与模型类由所属作用域节点的工厂方法回答。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.sqlserver.table;
//
// import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
// import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
// import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
// import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
// import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
//
// /**
//  * SqlServer数据库树表类型节点
//  *
//  * @author oyzh
//  * @since 2026-09-02
//  */
// public class ShellDBTableGroupTreeItem<ShellSqlServerClient> extends ShellDBTableGroupTreeItem<ShellDBObjectGroupTreeItemValue, SqlServerTable, ShellSqlServerClient, ShellSqlServerSchemaTreeItem> {
//
//     /**
//      * 构造SqlServer数据库树表类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBTableGroupTreeItem<ShellSqlServerClient>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::table, TableSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<SqlServerTable> selectItems() {
//         // 父节点为模式节点：dbName() 取所属库名，schema() 取模式名
//         return this.client().selectTablesSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBTableTreeItem<?, SqlServerTable, ShellSqlServerClient, ?> createItemNode(SqlServerTable item) {
//         return new ShellSqlServerTableTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBTableTreeItem<?, SqlServerTable, ShellSqlServerClient, ?> node, SqlServerTable item) {
//         if (node instanceof ShellSqlServerTableTreeItem tableItem) {
//             tableItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBTableGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createAddMenuItem() {
//     //        return MenuItemHelper.addTable(this::addTable);
//     //    }
//
//     // 旧实现：已由父类 ShellDBTableGroupTreeItem#createReloadMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createReloadMenuItem() {
//     //        return MenuItemHelper.reloadData(this::reloadChild);
//     //    }
//
//     // 旧实现：已由父类 ShellDBTableGroupTreeItem#appendMenuItems 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void appendMenuItems(List<MenuItem> items) {
//     //        items.add(MenuItemHelper.exportData(this::exportData));
//     //        items.add(MenuItemHelper.importData(this::importData));
//     //    }
//
//     // 旧实现：作用域由「库名 + 模式名」组合，但取参沿用了父链的库名（两个参数都是库名）；
//     // 已由父类 ShellDBTableGroupTreeItem 取所属模式节点的 dataScope()（其实现即「库.模式」），
//     // 原文注释保留待清理
//     //    @Override
//     //    protected void exportData() {
//     //        ShellSqlServerViewFactory.exportData(this.client(), SqlServerDataAdapter.scopeName(this.parent().dbName(), this.dbName()), null);
//     //    }
//     //
//     //    @Override
//     //    protected void importData() {
//     //        ShellSqlServerViewFactory.importData(this.client(), SqlServerDataAdapter.scopeName(this.parent().dbName(), this.dbName()));
//     //    }
//
//     /**
//      * 新增表
//      */
//     @Override
//     protected void addTable() {
//         SqlServerTable table = new SqlServerTable();
//         // 旧实现重复设置库名（父链库名与自身解析结果一致），与 Postgresql 对齐只保留一次，原文注释待清理
//         // table.setDbName(this.parent().dbName());
//         table.setDbName(this.dbName());
//         table.setSchema(this.schema());
//         ShellDBTableEventUtil.designTable(table, this.parent());
//     }
//
//     /**
//      * 获取表数量
//      *
//      * @return 表数量
//      */
//     public Integer getTableSize() {
//         return this.getObjectSize();
//     }
//
//     // 旧实现：挂载节点与新增事件已由分组父类统一实现，原文注释保留待清理。
//     //    /**
//     //     * 新增表并刷新排序
//     //     *
//     //     * @param table 表对象
//     //     */
//     //    public void addTable(SqlServerTable table) {
//     //        this.addItem(table);
//     //        ShellDBTableEventUtil.tableAdded(table, this.parent());
//     //    }
// }
//