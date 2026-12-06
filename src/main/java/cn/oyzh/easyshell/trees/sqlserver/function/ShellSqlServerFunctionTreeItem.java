// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.sqlserver.function;
//
// import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
// import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
// import cn.oyzh.easyshell.sqlserver.function.SqlServerFunction;
// import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
// import cn.oyzh.easyshell.trees.sqlserver.schema.ShellSqlServerSchemaTreeItem;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.fx.db.DBDialect;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
// import cn.oyzh.fx.gui.tree.view.RichTreeView;
// import cn.oyzh.fx.plus.information.MessageBox;
//
// /**
//  * SqlServer数据库树函数节点
//  *
//  * @author oyzh
//  * @since 2026-09-02
//  */
// public class ShellDBFunctionTreeItem<ShellSqlServerClient> extends ShellDBFunctionTreeItem<ShellDBObjectTreeItemValue, SqlServerFunction, ShellSqlServerClient, ShellDBFunctionGroupTreeItem<ShellSqlServerClient>> {
//
//     /**
//      * 构造SqlServer数据库树函数节点
//      *
//      * @param function 函数
//      * @param treeView 树视图
//      */
//     public ShellDBFunctionTreeItem<ShellSqlServerClient>(SqlServerFunction function, RichTreeView treeView) {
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
//     // 旧实现：显式找最近作用域节点再问库名，与基类沿父链解析等价，原文注释保留待清理
// //    /**
// //     * 获取所属数据库名称
// //     *
// //     * @return 数据库名称
// //     */
// //    public String dbName() {
// //        ShellSqlServerSchemaTreeItem item = this.scopeItem();
// //        return item == null ? null : item.dbName();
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
//     public ShellSqlServerSchemaTreeItem dbItem() {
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
//     // 旧实现：已由父类 ShellDBFunctionTreeItem#dropObject 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void dropObject() throws Exception {
//     //        this.dbItem().dropFunction(this.value());
//     //    }
//
//     // 已由父类 ShellDBFunctionTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onDropped() {
// //        ShellSqlServerEventUtil.dropFunction(this);
// //    }
//
//     // 旧实现：已由父类 ShellDBFunctionTreeItem#renameObject 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void renameObject(String oldName, String newName) {
//     //        this.dbItem().renameFunction(oldName, newName);
//     //    }
//
//     // 已由父类 ShellDBFunctionTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onRenamed(String oldName, String newName) {
// //        ShellSqlServerEventUtil.functionRenamed(oldName, newName, this.dbItem());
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
//             String cloneFunction = this.functionName() + DBUtil.genCloneName();
//             this.dbItem().cloneFunction(this.functionName(), cloneFunction);
//             SqlServerFunction function = this.dbItem().selectFunction(cloneFunction);
//             this.parent().addFunction(function);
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
//         SqlServerFunction function = this.dbItem().selectFunction(this.functionName());
//         if (function == null) {
//             return null;
//         }
//         return ShellInfoDefinition.of(DBDialect.SQLSERVER, function.getName())
//                 .definition(function.getDefinition())
//                 .createDefinition(function.getCreateDefinition());
//     }
//
//     @Override
//     public void loadChild() {
//         try {
//             this.setLoaded(true);
//             this.setLoading(true);
//             SqlServerFunction function = this.client().selectFunction(this.dbName(), this.schema(), this.functionName());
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
// }
//