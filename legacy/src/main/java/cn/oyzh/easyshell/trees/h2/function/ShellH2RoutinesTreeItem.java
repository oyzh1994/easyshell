// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.h2.function;
//
// import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
// import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureEventUtil;
// import cn.oyzh.easyshell.h2.ShellH2Client;
// import cn.oyzh.easyshell.h2.object.H2Routine;
// import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
// import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
// import cn.oyzh.easyshell.trees.db.value.ShellDBFunctionsTreeItemValue;
// import cn.oyzh.fx.db.routine.DBFunction;
// import cn.oyzh.fx.plus.menu.gui.MenuItemHelper;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.FunctionSVGGlyph;
// import cn.oyzh.fx.plus.database.glyph.svg.gui.ProcedureSVGGlyph;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.scene.control.MenuItem;
//
// import java.util.ArrayList;
// import java.util.List;
//
// /**
//  * H2 函数/过程分组节点。
//  * <p>
//  * H2 的函数与过程共用同一例程模型，分组类型决定查询、新增与菜单行为，
//  * 这是与其它方言分组节点唯一的差异。
//  *
//  * @author oyzh
//  * @since 2026-11-29
//  */
// public class ShellH2RoutinesTreeItem extends ShellDBFunctionsTreeItem<ShellH2Client> {
//
//     /**
//      * 例程分组类型
//      */
//     private final H2RoutineKind kind;
//
//     /**
//      * 构造例程分组节点
//      *
//      * @param treeView 树视图
//      * @param kind     例程分组类型
//      */
//     protected ShellH2RoutinesTreeItem(RichTreeView treeView, H2RoutineKind kind) {
//         super(treeView);
//         this.kind = kind;
//         this.setValue(new ShellH2RoutinesTreeItemValue(this));
//     }
//
//     /**
//      * 获取例程分组类型
//      *
//      * @return 例程分组类型
//      */
//     public H2RoutineKind kind() {
//         return this.kind;
//     }
//
//     @Override
//     protected List<DBFunction> selectItems() {
//         if (this.kind == H2RoutineKind.FUNCTION) {
//             return this.client().selectFunctions(null, this.schema());
//         }
//         // H2 例程同时实现函数与过程契约，过程列表可直接按函数节点承载
//         return new ArrayList<>(this.client().<H2Routine>selectProcedures(null, this.schema()));
//     }
//
//     @Override
//     protected ShellDBFunctionTreeItem<ShellH2Client> createItemNode(DBFunction item) {
//         return new ShellH2RoutineTreeItem(item, this.getTreeView());
//     }
//
//     @Override
//     protected MenuItem createAddMenuItem() {
//         return this.kind == H2RoutineKind.FUNCTION
//                 ? MenuItemHelper.addFunction(this::addFunction)
//                 : MenuItemHelper.addProcedure(this::addProcedure);
//     }
//
//     /**
//      * 新增函数
//      */
//     @Override
//     protected void addFunction() {
//         H2Routine function = new H2Routine();
//         function.setSchema(this.schema());
//         function.setType("FUNCTION");
//         ShellDBFunctionEventUtil.designFunction(function, this.parent());
//     }
//
//     /**
//      * 新增过程
//      * <p>
//      * H2 的过程设计页仍由函数设计事件承载（同一例程模型），因此这里直接发布函数设计事件。
//      */
//     protected void addProcedure() {
//         H2Routine procedure = new H2Routine();
//         procedure.setSchema(this.schema());
//         procedure.setType("PROCEDURE");
//         ShellDBFunctionEventUtil.designFunction(procedure, this.parent());
//     }
//
//     /**
//      * 获取例程数量
//      *
//      * @return 例程数量
//      */
//     public Integer getRoutineSize() {
//         return this.getObjectSize();
//     }
//
//     /**
//      * 添加函数节点
//      * <p>
//      * H2 函数与过程共用同一分组模型，故需按分组类型过滤。
//      *
//      * @param function 函数
//      */
//     @Override
//     public void addFunction(DBFunction function) {
//         if (this.kind == H2RoutineKind.FUNCTION) {
//             super.addFunction(function);
//         }
//     }
//
//     /**
//      * 添加过程节点
//      *
//      * @param procedure 过程
//      */
//     public void addProcedure(H2Routine procedure) {
//         if (this.kind == H2RoutineKind.PROCEDURE) {
//             this.addItem(procedure);
//             ShellDBProcedureEventUtil.procedureAdded(procedure, this.parent());
//         }
//     }
// }
