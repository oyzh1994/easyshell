// 已停用：函数/过程节点与分组已由 trees/db/object 与 trees/db/group 下的公共实现统一，
// 方言直接使用公共实现，本文件整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.trees.h2.function;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
// import cn.oyzh.easyshell.db.info.ShellInfoViewFactory;
// import cn.oyzh.easyshell.h2.ShellH2Client;
// import cn.oyzh.easyshell.h2.generator.routine.H2RoutineSqlGenerator;
// import cn.oyzh.easyshell.h2.object.H2Routine;
// import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
// import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
// import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.fx.db.param.DBRenameParam;
// import cn.oyzh.fx.db.routine.DBFunction;
// import cn.oyzh.fx.db.util.DBUtil;
// import cn.oyzh.fx.plus.menu.gui.MenuItemHelper;
// import cn.oyzh.fx.plus.view.tree.gui.RichTreeView;
// import cn.oyzh.fx.plus.information.MessageBox;
// import javafx.scene.control.MenuItem;
//
// import java.util.ArrayList;
// import java.util.List;
//
// /**
//  * H2 函数/过程节点。
//  *
//  * @author oyzh
//  * @since 2026-11-29
//  */
// public class ShellH2RoutineTreeItem extends ShellDBFunctionTreeItem<ShellH2Client> {
//
//     /**
//      * 构造例程节点
//      *
//      * @param value    例程
//      * @param treeView 树视图
//      */
//     public ShellH2RoutineTreeItem(DBFunction value, RichTreeView treeView) {
//         super(value, treeView);
//         super.setFilterable(true);
//         this.setValue(new ShellH2RoutineTreeItemValue(this));
//     }
//
//     /**
//      * 获取例程名称
//      *
//      * @return 例程名称
//      */
//     public String routineName() {
//         return this.objectName();
//     }
//
//     /**
//      * 是否为存储过程
//      *
//      * @return 结果
//      */
//     public boolean isProcedure() {
//         ShellDBFunctionsTreeItem<?> group = this.parent();
//         return group instanceof ShellH2RoutinesTreeItem routineGroup
//                 && routineGroup.kind() == H2RoutineKind.PROCEDURE;
//     }
//
//     /**
//      * 获取所属模式节点
//      *
//      * @return 模式节点
//      */
//     public ShellH2SchemaTreeItem schemaItem() {
//         return this.scopeItem();
//     }
//
//     /**
//      * H2 的函数与过程共用节点，但信息页和 DDL 可按实际类型重建，
//      * 因此与其余方言一样展示信息菜单。
//      */
//     @Override
//     protected boolean infoSupported() {
//         return true;
//     }
//
//     /**
//      * 查看函数或过程信息
//      * <p>
//      * 共用节点不能沿用父类写死的函数信息页，按分组类型切换到对应的信息窗口。
//      */
//     @Override
//     public void showInfo() {
//         if (this.isProcedure()) {
//             ShellInfoViewFactory.procedureInfo(this::loadFunctionInfo);
//         } else {
//             ShellInfoViewFactory.functionInfo(this::loadFunctionInfo);
//         }
//     }
//
//     /**
//      * 获取函数或过程右键菜单
//      * <p>
//      * H2 的函数与过程虽共用节点类，右键菜单必须按分组类型给出正确的设计/重命名/
//      * 删除/克隆文案，并补上与其它方言一致的信息入口。
//      *
//      * @return 菜单列表
//      */
//     @Override
//     public List<MenuItem> getMenuItems() {
//         List<MenuItem> items = new ArrayList<>();
//         if (this.isProcedure()) {
//             items.add(MenuItemHelper.designProcedure(this::design));
//             items.add(MenuItemHelper.renameProcedure(this::rename));
//             items.add(MenuItemHelper.deleteProcedure(this::delete));
//             items.add(MenuItemHelper.separator());
//             items.add(MenuItemHelper.cloneProcedure(this::cloneObject));
//             items.add(MenuItemHelper.procedureInfo(this::showInfo));
//         } else {
//             items.add(MenuItemHelper.designFunction(this::design));
//             items.add(MenuItemHelper.renameFunction(this::rename));
//             items.add(MenuItemHelper.deleteFunction(this::delete));
//             items.add(MenuItemHelper.separator());
//             items.add(MenuItemHelper.cloneFunction(this::cloneObject));
//             items.add(MenuItemHelper.functionInfo(this::showInfo));
//         }
//         this.appendMenuItems(items);
//         return items;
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
//     //        this.schemaItem().parent().tabPane().openRoutineDesign(this.value(), this.parent());
//     //    }
//
//     @Override
//     protected String confirmDeleteMessage() {
//         return this.isProcedure()
//                 ? ShellI18nHelper.confirmDeleteProcedure(this.routineName())
//                 : ShellI18nHelper.confirmDeleteFunction(this.routineName());
//     }
//
//     // 旧实现：已由父类 ShellDBFunctionTreeItem#dropObject 统一为模板方法，原文注释保留待清理
//     //    @Override
//     //    protected void dropObject() throws Exception {
//     //        this.client().dropFunction(this.value());
//     //    }
//
//     // 已由父类 ShellDBFunctionTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onDropped() {
// //        this.schemaItem().parent().tabPane().closeFunctionDesignTabs(this.schema(), this.routineName());
// //    }
//
//     // 旧实现：直接关闭设计页且包含无效的名称回写，已由父类 ShellDBFunctionTreeItem 的统一实现取代（关闭设计页改由重命名事件处理），原文注释保留待清理。
// //    @Override
// //    protected void renameObject(String oldName, String newName) {
// //        this.client().renameFunction(this.dbName(), this.schema(), oldName, newName);
// //        H2Routine routine = this.value();
// //        this.schemaItem().parent().tabPane().closeFunctionDesignTabs(this.schema(), oldName);
// //        this.value().setName(routine.getName());
// //    }
//
//     // 已由父类 ShellDBFunctionTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
// //    protected void onRenamed(String oldName, String newName) {
// //        this.parent().reloadChild();
// //    }
//
//     // 旧实现：「遮罩 → 执行」整段写在子类里（其余方言只实现 doCloneFunction），
//     // 遮罩已由父类 ShellDBFunctionTreeItem#cloneObject 统一提供，原文注释保留待清理。
// //    @Override
// //    public void cloneObject() {
// //        StageManager.showMask(this.getWindow(), () -> {
// //            try {
// //                String cloneName = this.routineName() + DBUtil.genCloneName();
// //                this.client().cloneFunction(this.dbName(), this.schema(), this.routineName(), cloneName);
// //                this.parent().reloadChild();
// //            } catch (Exception ex) {
// //                MessageBox.exception(ex, this.getWindow());
// //            }
// //        });
// //    }
//
//     /**
//      * 执行克隆例程
//      * <p>
//      * H2 例程与函数/过程共用同一模型，克隆后由分组整体重载，
//      * 不像其它方言那样单独查询新对象再回插节点。
//      */
//     @Override
//     protected void doCloneFunction() {
//         try {
//             String cloneName = this.routineName() + DBUtil.genCloneName();
//             this.client().cloneFunction(new DBRenameParam(this.dbName(), this.schema(), this.routineName(), cloneName));
//             this.parent().reloadChild();
//         } catch (Exception ex) {
//             MessageBox.exception(ex, this.getWindow());
//         }
//     }
//
//     /**
//      * 加载函数或过程信息
//      * <p>
//      * 通过 DBClient 契约回读例程，定义直接取自元数据，DDL 由 H2 的 ALIAS 生成器重建；
//      * 函数与过程共用同一模型，因此信息数据可共用同一加载逻辑。
//      *
//      * @return 函数或过程信息
//      */
//     @Override
//     protected ShellInfoDefinition loadFunctionInfo() {
//         String name = this.routineName();
//         if (StringUtil.isBlank(name)) {
//             return null;
//         }
//         H2Routine routine = this.client().selectRoutine(this.dbName(), this.schema(), name);
//         if (routine == null) {
//             return null;
//         }
//         String ddl = H2RoutineSqlGenerator.create(routine) + ";";
//         return ShellInfoDefinition.of(this.getDialect(), routine.getName())
//                 .definition(routine.getDefinition())
//                 .createDefinition(ddl);
//     }
//
// }
