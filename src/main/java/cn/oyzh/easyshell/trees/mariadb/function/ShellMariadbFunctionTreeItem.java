// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.mariadb.function;
//
// import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
// import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
// import cn.oyzh.easyshell.mariadb.function.MariadbFunction;
// import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
// import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.fx.db.DBDialect;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.fx.plus.information.MessageBox;
//
// /**
//  * mariadb函数节点
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellDBFunctionTreeItem<ShellMariadbClient> extends ShellDBFunctionTreeItem<ShellDBObjectTreeItemValue, MariadbFunction, ShellMariadbClient, ShellDBFunctionGroupTreeItem<ShellMariadbClient>> {
//
//     /**
//      * 构造函数节点
//      *
//      * @param function 函数对象
//      * @param treeView 树视图
//      */
//     public ShellDBFunctionTreeItem<ShellMariadbClient>(MariadbFunction function, RichTreeView treeView) {
//         super(treeView, function);
//         this.setValue(new ShellDBObjectTreeItemValue(this, this::functionName, FunctionSVGGlyph::new));
//     }
//
//     // 旧实现：已由父类 ShellDBFunctionTreeItem 统一实现，原文注释保留待清理。
//     //    /**
//     //     * 获取函数名称
//     //     *
//     //     * @return 函数名称
//     //     */
//     //    public String functionName() {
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
//     // 旧实现：已由父类 ShellDBFunctionTreeItem#open/#design 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    public void open() {
//     //        this.design();
//     //    }
//
//     // 旧实现：已由父类 ShellDBFunctionTreeItem#open/#design 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    public void design() {
//     //        ShellDBFunctionEventUtil.designFunction(this.value(), this.dbItem());
//     //    }
//
//     @Override
//     protected String confirmDeleteMessage() {
//         return ShellI18nHelper.confirmDeleteFunction(this.functionName());
//     }
//
//     @Override
//     protected void dropObject() throws Exception {
//         this.dbItem().dropFunction(this.value());
//     }
//
//     // 已由父类 ShellDBFunctionTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onDropped() {
// //        ShellMariadbEventUtil.dropFunction(this);
// //    }
//
//     @Override
//     protected void renameObject(String oldName, String newName) {
//         this.dbItem().renameFunction(oldName, newName);
//     }
//
//     // 已由父类 ShellDBFunctionTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onRenamed(String oldName, String newName) {
// //        ShellMariadbEventUtil.functionRenamed(oldName, newName, this.dbItem());
// //    }
//
//     // 旧实现：已由父类 ShellDBFunctionTreeItem 统一实现，原文注释保留待清理。
//     //    @Override
//     //    public void cloneObject() {
//     //        StageManager.showMask(this.getWindow(), this::doCloneFunction);
//     //    }
//
//     /**
//      * 执行克隆函数
//      */
//     @Override
//     protected void doCloneFunction() {
//         try {
//             String cloneName = this.functionName() + DBUtil.genCloneName();
//             this.dbItem().cloneFunction(this.functionName(), cloneName);
//             MariadbFunction function = this.dbItem().selectFunction(cloneName);
//             this.dbItem().getFunctionTypeChild().addFunction(function);
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     // 已由父类 ShellDBFunctionTreeItem 的统一实现取代，原文注释保留待清理。
// //    public void showInfo() {
// //        ShellInfoViewFactory.functionInfo(this::loadFunctionInfo);
// //    }
//
//     @Override
//     protected ShellInfoDefinition loadFunctionInfo() {
//         MariadbFunction function = this.dbItem().selectFunction(this.functionName());
//         if (function == null) {
//             return null;
//         }
//         return ShellInfoDefinition.of(DBDialect.MARIADB, function.getName())
//                 .comment(function.getComment())
//                 .definition(function.getDefinition())
//                 .createDefinition(function.getCreateDefinition());
//     }
//
//     @Override
//     public void loadChild() {
//         try {
//             this.setLoaded(true);
//             this.setLoading(true);
//             MariadbFunction function = this.client().selectFunction(this.dbName(), null, this.functionName());
//             if (function != null) {
//                 this.value().copy(function);
//             }
//         } catch (Exception ex) {
//             this.setLoaded(false);
//             MessageBox.exception(ex, this.getWindow());
//         } finally {
//             this.setLoading(false);
//         }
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