// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.mysql.procedure;
//
// import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureEventUtil;
// import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
// import cn.oyzh.easyshell.mysql.ShellMysqlClient;
// import cn.oyzh.easyshell.mysql.procedure.MysqlProcedure;
// import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
// import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
// import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
//
// import java.util.List;
//
// /**
//  * mysql过程类型节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellDBProcedureGroupTreeItem<ShellMysqlClient> extends ShellDBProcedureGroupTreeItem<ShellDBObjectGroupTreeItemValue, MysqlProcedure, ShellMysqlClient, ShellMysqlDatabaseTreeItem> {
//
//     /**
//      * 构造过程类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellDBProcedureGroupTreeItem<ShellMysqlClient>(RichTreeView treeView) {
//         super(treeView);
//         this.setValue(new ShellDBObjectGroupTreeItemValue(this, I18nHelper::procedure, ProcedureSVGGlyph::new, this::getObjectSize));
//     }
//
//     @Override
//     protected List<MysqlProcedure> selectItems() {
//         return this.client().selectProceduresSimple(this.dbName(), this.schema());
//     }
//
//     @Override
//     protected ShellDBProcedureTreeItem<?, MysqlProcedure, ShellMysqlClient, ?> createItemNode(MysqlProcedure item) {
//         return new ShellDBProcedureTreeItem<ShellMysqlClient>(item, this.getTreeView());
//     }
//
//     @Override
//     protected void updateItemValue(ShellDBProcedureTreeItem<?, MysqlProcedure, ShellMysqlClient, ?> node, MysqlProcedure item) {
//         if (node instanceof ShellDBProcedureTreeItem<ShellMysqlClient> procedureItem) {
//             procedureItem.value().copy(item);
//         }
//     }
//
//     // 旧实现：已由父类 ShellDBProcedureGroupTreeItem#createAddMenuItem 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected MenuItem createAddMenuItem() {
//     //        return MenuItemHelper.addProcedure(this::add);
//     //    }
//
//
//     // 旧方法名 add()：已更名为 addProcedure() 以覆写父类模板接口，原文注释保留待清理
//     /**
//      * 新增过程
//      */
//     @Override
//     protected void addProcedure() {
//         MysqlProcedure procedure = new MysqlProcedure();
//         procedure.setDbName(this.dbName());
//         ShellDBProcedureEventUtil.designProcedure(procedure, this.parent());
//     }
//
//     /**
//      * 获取过程数量
//      *
//      * @return 过程数量
//      */
//     public Integer getProcedureSize() {
//         return this.getObjectSize();
//     }
//
//     // 旧实现：挂载节点与新增事件已由分组父类统一实现，原文注释保留待清理。
//     //    /**
//     //     * 新增过程
//     //     *
//     //     * @param procedure 过程对象
//     //     */
//     //    public void addProcedure(MysqlProcedure procedure) {
//     //        this.addItem(procedure);
//     //        ShellDBProcedureEventUtil.procedureAdded(procedure, this.parent());
//     //    }
// }
//