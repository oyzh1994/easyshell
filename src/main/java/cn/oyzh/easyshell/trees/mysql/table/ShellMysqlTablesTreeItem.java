// 已停用：表/视图分组已由 trees/db/group/ShellDBTableGroupTreeItem 与 ShellDBViewGroupTreeItem 统一实现，
// 全方言共用同一份代码，具体表/视图节点类与模型类由所属作用域节点的工厂方法回答。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.mysql.table;
//
// import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
// import cn.oyzh.easyshell.mysql.ShellMysqlClient;
// import cn.oyzh.easyshell.mysql.object.MysqlTable;
// import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
// import cn.oyzh.fx.gui.svg.glyph.database.TableSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
//
// /**
//  * mysql表类型节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellDBTableGroupTreeItem<ShellMysqlClient> extends ShellDBTableGroupTreeItem<ShellDBObjectGroupTreeItemValue, MysqlTable, ShellMysqlClient, ShellMysqlDatabaseTreeItem> {
//
//     /**
//      * 构造表类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBTableGroupTreeItem<ShellMysqlClient>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::table, TableSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<MysqlTable> selectItems() {
//         return this.client().selectTablesSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBTableTreeItem<?, MysqlTable, ShellMysqlClient, ?> createItemNode(MysqlTable item) {
//         return new ShellMysqlTableTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBTableTreeItem<?, MysqlTable, ShellMysqlClient, ?> node, MysqlTable item) {
//         if (node instanceof ShellMysqlTableTreeItem tableItem) {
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
//     // 旧实现：已由父类 ShellDBTableGroupTreeItem#exportData 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void exportData() {
//     //        ShellMysqlViewFactory.exportData(this.client(), this.dbName(), null);
//     //    }
//
//     // 旧实现：已由父类 ShellDBTableGroupTreeItem#importData 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void importData() {
//     //        ShellMysqlViewFactory.importData(this.client(), this.dbName());
//     //    }
//
//     /**
//      * 新增表
//      */
//     @Override
//     protected void addTable() {
//         MysqlTable table = new MysqlTable();
//         table.setDbName(this.dbName());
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
//     // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
// //    /**
// //     * 获取mysql信息
// //     *
// //     * @return mysql信息
// //     */
// //    public ShellConnect info() {
// //        return this.parent().info();
// //    }
//
//     // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
// //    /**
// //     * 获取连接名称
// //     *
// //     * @return 连接名称
// //     */
// //    public String infoName() {
// //        return this.parent().infoName();
// //    }
//
//     // 旧实现：挂载节点与新增事件已由分组父类统一实现，原文注释保留待清理。
//     //    /**
//     //     * 新增表并刷新排序
//     //     *
//     //     * @param table 表对象
//     //     */
//     //    public void addTable(MysqlTable table) {
//     //        this.addItem(table);
//     //        ShellDBTableEventUtil.tableAdded(table, this.parent());
//     //    }
// }
//