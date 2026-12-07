// 已停用：表/视图分组已由 trees/db/group/ShellDBTableGroupTreeItem 与 ShellDBViewGroupTreeItem 统一实现，
// 全方言共用同一份代码，具体表/视图节点类与模型类由所属作用域节点的工厂方法回答。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.sqlite.table;
//
// import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
// import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
// import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
// import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
//
// /**
//  * SQLite表类型节点
//  *
//  * @author oyzh
//  * @since 2026-11-03
//  */
// public class ShellDBTableGroupTreeItem<ShellSqliteClient> extends ShellDBTableGroupTreeItem<ShellDBObjectGroupTreeItemValue, SQLiteTable, ShellSqliteClient, ShellSqliteRootTreeItem> {
//
//     /**
//      * 构造表类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBTableGroupTreeItem<ShellSqliteClient>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::table, TableSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<SQLiteTable> selectItems() {
//         return this.client().<SQLiteTable>selectTables(null, null);
//     }
//
//     @Override
//     protected ShellDBTableTreeItem<?, SQLiteTable, ShellSqliteClient, ?> createItemNode(SQLiteTable item) {
//         return new ShellSqliteTableTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBTableTreeItem<?, SQLiteTable, ShellSqliteClient, ?> node, SQLiteTable item) {
//         if (node instanceof ShellSqliteTableTreeItem tableItem) {
//             tableItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBTableGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createAddMenuItem() {
//     //        return MenuItemHelper.addTable(() -> ShellDBTableEventUtil.designTable(null, this.parent()));
//     //    }
//
//     /**
//      * 新增表
//      */
//     @Override
//     protected void addTable() {
//         ShellDBTableEventUtil.designTable(null, this.parent());
//     }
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
//     //        items.add(MenuItemHelper.exportData(() -> ShellSqliteViewFactory.exportData(this.client(), null)));
//     //        items.add(MenuItemHelper.importData(() -> ShellSqliteViewFactory.importData(this.client());))));
//     //    }
//
//     // 旧实现：本地方言未区分作用域，直接以 null 交给页面兜底默认库；已对齐其它方言按库名传入，
//     // 由父类 ShellDBTableGroupTreeItem#exportData/importData 统一，原文注释保留待清理
//     //    @Override
//     //    protected void importData() {
//     //        ShellSqliteViewFactory.importData(this.client());
//     //    }
//     //
//     //    @Override
//     //    protected void exportData() {
//     //        ShellSqliteViewFactory.exportData(this.client(), null);
//     //    }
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
//     @Override
//     /**
//      * 新增表并刷新排序
//      *
//      * @param table 表对象
//      */
//     public void addTable(SQLiteTable table) {
//         if (table == null || StringUtil.isBlank(table.getName())) {
//             return;
//         }
//         for (var child : this.richChildren()) {
//             if (child instanceof ShellSqliteTableTreeItem item
//                     && StringUtil.equals(item.tableName(), table.getName())) {
//                 this.refreshCount();
//                 return;
//             }
//         }
//         this.addItem(table);
//         ShellDBTableEventUtil.tableAdded(table, this.parent());
//         this.expend();
//         this.refreshCount();
//     }
//
//     /**
//      * 刷新表数量
//      */
//     public void refreshCount() {
//         this.refresh();
//     }
// }
//