// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.sqlite.function;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
// import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
// import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
// import cn.oyzh.fx.db.routine.DBFunction;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
//
// import java.util.List;
//
// /**
//  * SQLite函数类型节点
//  * <p>
//  * SQLite 不支持持久化函数，函数模型固定为 null，查询与新增由本类收窄。
//  *
//  * @author oyzh
//  * @since 2026-11-03
//  */
// public class ShellSqliteFunctionsTreeItem extends ShellDBFunctionsTreeItem<ShellSqliteClient> {
//
//     /**
//      * 构造函数类型节点
//      *
//      * @param treeView 树视图
//      */
//     public ShellSqliteFunctionsTreeItem(RichTreeView treeView) {
//         super(treeView);
//     }
//
//     @Override
//     protected List<DBFunction> selectItems() {
//         return this.client().selectFunctions(null, null);
//     }
//
//     @Override
//     protected ShellDBFunctionTreeItem<ShellSqliteClient> createItemNode(DBFunction item) {
//         return new ShellSqliteFunctionTreeItem(item, this.getTreeView());
//     }
//
//     /**
//      * 新增函数并刷新数量
//      * <p>
//      * SQLite 允许匿名函数，名称为空时直接忽略。
//      *
//      * @param function 函数对象
//      */
//     @Override
//     public void addFunction(DBFunction function) {
//         if (function == null || StringUtil.isBlank(function.getName())) {
//             return;
//         }
//         super.addFunction(function);
//         this.refreshCount();
//     }
// }
