// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.postgresql.procedure;
//
// import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
// import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
// import cn.oyzh.easyshell.postgresql.procedure.PostgresqlProcedure;
// import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
// import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.fx.plus.information.MessageBox;
//
// /**
//  * Postgresql数据库树过程节点
//  *
//  * @author oyzh
//  * @since 2026-09-02
//  */
// public class ShellDBProcedureTreeItem<ShellPostgresqlClient> extends ShellDBProcedureTreeItem<ShellDBObjectTreeItemValue, PostgresqlProcedure, ShellPostgresqlClient, ShellDBProcedureGroupTreeItem<ShellPostgresqlClient>> {
//
//     /**
//      * 构造Postgresql数据库树过程节点
//      *
//      * @param procedure 过程
//      * @param treeView  树视图
//      */
//     public ShellDBProcedureTreeItem<ShellPostgresqlClient>(PostgresqlProcedure procedure, RichTreeView treeView) {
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
//     // 旧实现：把库名当模式名（分层方言错、Oracle/达梦直接 null），
//     // 模式名已由 ShellDBSchemaTreeItem#schema() 沿父链提供，原文注释保留待清理
// //    /**
// //     * 获取模式名称
// //     *
// //     * @return 模式名称
// //     */
// //    public String schema() {
// //        return this.dbName();
// //    }
//
//     // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
// //    /**
// //     * 获取连接信息
// //     *
// //     * @return 连接信息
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
//     /**
//      * 获取所属模式节点
//      *
//      * @return 模式节点
//      */
//     @Override
//     public ShellPostgresqlSchemaTreeItem dbItem() {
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
//     // 旧实现：已由父类 ShellDBProcedureTreeItem#dropObject 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void dropObject() throws Exception {
//     //        this.dbItem().dropProcedure(this.value());
//     //    }
//
//     // 已由父类 ShellDBProcedureTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onDropped() {
// //        ShellPostgresqlEventUtil.dropProcedure(this);
// //    }
//
//     // 旧实现：已由父类 ShellDBProcedureTreeItem#renameObject 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void renameObject(String oldName, String newName) {
//     //        this.dbItem().renameProcedure(oldName, newName);
//     //    }
//
//     // 已由父类 ShellDBProcedureTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onRenamed(String oldName, String newName) {
// //        ShellPostgresqlEventUtil.procedureRenamed(oldName, newName, this.dbItem());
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
//             String cloneProcedure = this.procedureName() + DBUtil.genCloneName();
//             this.dbItem().cloneProcedure(this.procedureName(), cloneProcedure);
//             PostgresqlProcedure procedure = this.dbItem().selectProcedure(cloneProcedure);
//             this.parent().addProcedure(procedure);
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
//         PostgresqlProcedure procedure = this.dbItem().selectProcedure(this.procedureName());
//         if (procedure == null) {
//             return null;
//         }
//         return ShellInfoDefinition.of(this.getDialect(), procedure.getName())
//                 .definition(procedure.getDefinition())
//                 .createDefinition(procedure.getCreateDefinition());
//     }
// }
//