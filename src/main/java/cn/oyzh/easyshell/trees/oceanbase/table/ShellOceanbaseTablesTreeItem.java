// 已停用：表/视图分组已由 trees/db/group/ShellDBTablesTreeItem 与 ShellDBViewsTreeItem 统一实现，
// 全方言共用同一份代码，具体表/视图节点类与模型类由所属作用域节点的工厂方法回答。
// 本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.oceanbase.table;
//
// import cn.oyzh.easyshell.event.db.table.ShellDBTableEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
// import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
// import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.TableSVGGlyph;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
//
// /**
//  * oceanbase表类型节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellDBTablesTreeItem<ShellOceanbaseClient> extends ShellDBTablesTreeItem<ShellDBObjectGroupTreeItemValue, OceanbaseTable, ShellOceanbaseClient, ShellOceanbaseDatabaseTreeItem> {
//
//     /**
//      * 构造表类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBTablesTreeItem<ShellOceanbaseClient>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::table, TableSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<OceanbaseTable> selectItems() {
//         return this.client().selectTablesSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBTableTreeItem<?, OceanbaseTable, ShellOceanbaseClient, ?> createItemNode(OceanbaseTable item) {
//         return new ShellOceanbaseTableTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBTableTreeItem<?, OceanbaseTable, ShellOceanbaseClient, ?> node, OceanbaseTable item) {
//         if (node instanceof ShellOceanbaseTableTreeItem tableItem) {
//             tableItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBTablesTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createAddMenuItem() {
//     //        return MenuItemHelper.addTable(this::addTable);
//     //    }
//
//     // 旧实现：已由父类 ShellDBTablesTreeItem#createReloadMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createReloadMenuItem() {
//     //        return MenuItemHelper.reloadData(this::reloadChild);
//     //    }
//
//     // 旧实现：已由父类 ShellDBTablesTreeItem#appendMenuItems 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void appendMenuItems(List<MenuItem> items) {
//     //        items.add(MenuItemHelper.exportData(this::exportData));
//     //        items.add(MenuItemHelper.importData(this::importData));
//     //    }
//
//     // 旧实现：已由父类 ShellDBTablesTreeItem#exportData 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void exportData() {
//     //        ShellOceanbaseViewFactory.exportData(this.client(), this.dbName(), null);
//     //    }
//
//     // 旧实现：已由父类 ShellDBTablesTreeItem#importData 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void importData() {
//     //        ShellOceanbaseViewFactory.importData(this.client(), this.dbName());
//     //    }
//
//     /**
//      * 新增表
//      */
//     @Override
//     protected void addTable() {
//         OceanbaseTable table = new OceanbaseTable();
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
// //     * 获取oceanbase信息
// //     *
// //     * @return oceanbase信息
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
//     //    public void addTable(OceanbaseTable table) {
//     //        this.addItem(table);
//     //        ShellDBTableEventUtil.tableAdded(table, this.parent());
//     //    }
// }
//
