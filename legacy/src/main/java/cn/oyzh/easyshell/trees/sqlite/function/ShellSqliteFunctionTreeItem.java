// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.sqlite.function;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
// import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
// import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
// import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionCreateSqlGenerator;
// import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
// import cn.oyzh.fx.db.routine.DBFunction;
// import cn.oyzh.fx.plus.menu.gui.MenuItemHelper;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
// import javafx.scene.control.MenuItem;
//
// import java.util.ArrayList;
// import java.util.List;
//
// /**
//  * SQLite函数节点
//  * <p>
//  * SQLite 不支持持久化函数，节点只提供设计与信息查看，不提供重命名、删除、克隆。
//  *
//  * @author oyzh
//  * @since 2026-11-03
//  */
// public class ShellSqliteFunctionTreeItem extends ShellDBFunctionTreeItem<ShellSqliteClient> {
//
//     /**
//      * 构造函数节点
//      *
//      * @param value    函数对象
//      * @param treeView 树视图
//      */
//     public ShellSqliteFunctionTreeItem(DBFunction value, RichTreeView treeView) {
//         super(value, treeView);
//     }
//
//     @Override
//     protected void doCloneFunction() {
//         // SQLite 不支持持久化函数，无克隆入口
//     }
//
//     @Override
//     public List<MenuItem> getMenuItems() {
//         List<MenuItem> items = new ArrayList<>();
//         items.add(MenuItemHelper.designFunction(this::design));
//         items.add(MenuItemHelper.functionInfo(this::showInfo));
//         return items;
//     }
//
//     @Override
//     protected ShellInfoDefinition loadFunctionInfo() {
//         SQLiteFunction function = this.client().selectFunction(this.client().functionParam(null, null, this.functionName()));
//         if (function == null) {
//             return null;
//         }
//         ShellInfoDefinition data = ShellInfoDefinition.of(this.getDialect(), function.getName())
//                 .definition(StringUtil.blankToDefault(function.getExpression(), function.getDefinition()));
//         if (!SQLiteFunction.KIND_BUILTIN.equals(function.getKind())) {
//             data.createDefinition(SQLiteFunctionCreateSqlGenerator.createFunction(function));
//         }
//         return data;
//     }
//
//     @Override
//     protected void dropObject() {
//         // SQLite 不支持持久化函数，无删除入口
//     }
//
//     @Override
//     protected void renameObject(String oldName, String newName) {
//         // SQLite 不支持持久化函数，无重命名入口
//     }
// }
