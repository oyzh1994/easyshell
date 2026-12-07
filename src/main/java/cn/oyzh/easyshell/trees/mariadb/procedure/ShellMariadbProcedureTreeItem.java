// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.mariadb.procedure;
//
// import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
// import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
// import cn.oyzh.easyshell.mariadb.procedure.MariadbProcedure;
// import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
// import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.fx.plus.information.MessageBox;
//
// /**
//  * mariadb过程节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellDBProcedureTreeItem<ShellMariadbClient> extends ShellDBProcedureTreeItem<ShellDBObjectTreeItemValue, MariadbProcedure, ShellMariadbClient, ShellDBProcedureGroupTreeItem<ShellMariadbClient>> {
//
//     /**
//      * 构造过程节点
//      *
//      * @param procedure 过程对象
//      * @param treeView  树视图
//      */
//     public ShellDBProcedureTreeItem<ShellMariadbClient>(MariadbProcedure procedure, RichTreeView treeView) {
//         super(treeView, procedure);
//         this.setValue(new ShellDBObjectTreeItemValue(this, this::procedureName, ProcedureSVGGlyph::new));
//     }
//
//     // 旧实现：已由父类 ShellDBProcedureTreeItem 统一实现，原文注释保留待清理。
//     //    /**
//     //     * 获取过程名称
//     //     *
//     //     * @return 过程名称
//     //     */
//     //    public String procedureName() {
//     //        return this.objectName();
//     //    }
//
//     /**
//      * 获取所属数据库节点
//      *
//      * @return 数据库节点
//      */
//     @Override
//     public ShellMariadbDatabaseTreeItem dbItem() {
//         return this.parent().parent();
//     }
//
//     // 旧实现：已由父类 ShellDBProcedureTreeItem#open/#design 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    public void open() {
//     //        this.design();
//     //    }
//
//     // 旧实现：已由父类 ShellDBProcedureTreeItem#open/#design 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    public void design() {
//     //        ShellDBProcedureEventUtil.designProcedure(this.value(), this.dbItem());
//     //    }
//
//     // 旧实现：已由父类 ShellDBProcedureTreeItem#confirmDeleteMessage 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected String confirmDeleteMessage() {
//     //        return ShellI18nHelper.confirmDeleteProcedure(this.procedureName());
//     //    }
//
//     @Override
//     protected void dropObject() throws Exception {
//         this.dbItem().dropProcedure(this.value());
//     }
//
//     // 已由父类 ShellDBProcedureTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onDropped() {
// //        ShellMariadbEventUtil.dropProcedure(this);
// //    }
//
//     @Override
//     protected void renameObject(String oldName, String newName) {
//         this.dbItem().renameProcedure(oldName, newName);
//     }
//
//     // 已由父类 ShellDBProcedureTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onRenamed(String oldName, String newName) {
// //        ShellMariadbEventUtil.procedureRenamed(oldName, newName, this.dbItem());
// //    }
//
//     // 旧实现：已由父类 ShellDBProcedureTreeItem 统一实现，原文注释保留待清理。
//     //    @Override
//     //    public void cloneObject() {
//     //        StageManager.showMask(this.getWindow(), this::doCloneProcedure);
//     //    }
//
//     /**
//      * 执行克隆过程
//      */
//     @Override
//     protected void doCloneProcedure() {
//         try {
//             String cloneName = this.procedureName() + DBUtil.genCloneName();
//             this.dbItem().cloneProcedure(this.procedureName(), cloneName);
//             MariadbProcedure procedure = this.dbItem().selectProcedure(cloneName);
//             this.dbItem().getProcedureTypeChild().addProcedure(procedure);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
// //    @Override
//     // 已由父类 ShellDBProcedureTreeItem 的统一实现取代，原文注释保留待清理。
// //    public void showInfo() {
// //        ShellInfoViewFactory.procedureInfo(this::loadProcedureInfo);
// //    }
//
//     @Override
//     protected ShellInfoDefinition loadProcedureInfo() {
//         MariadbProcedure procedure = this.dbItem().selectProcedure(this.procedureName());
//         if (procedure == null) {
//             return null;
//         }
//         return ShellInfoDefinition.of(this.getDialect(), procedure.getName())
//                 .comment(procedure.getComment())
//                 .definition(procedure.getDefinition())
//                 .createDefinition(procedure.getCreateDefinition());
//     }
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
// }
//