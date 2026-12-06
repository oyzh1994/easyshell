package cn.oyzh.easyshell.trees.h2.function;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureEventUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.routine.H2Routine;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectGroupTreeItemValue;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.List;

/**
 * H2 函数/过程分组节点。
 * <p>
 * H2 的函数与过程共用同一例程模型，分组类型决定查询与新增行为。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellH2RoutinesTreeItem extends ShellDBFunctionGroupTreeItem<ShellDBObjectGroupTreeItemValue, H2Routine, ShellH2Client, ShellH2SchemaTreeItem> {

    /**
     * 例程分组类型
     */
    private final H2RoutineKind kind;

    /**
     * 构造例程分组节点
     *
     * @param treeView 树视图
     * @param kind     例程分组类型
     */
    protected ShellH2RoutinesTreeItem(RichTreeView treeView, H2RoutineKind kind) {
        super(treeView);
        this.kind = kind;
        this.setValue(this.kind == H2RoutineKind.FUNCTION
                ? new ShellDBObjectGroupTreeItemValue(this, I18nHelper::function, FunctionSVGGlyph::new, this::getObjectSize)
                : new ShellDBObjectGroupTreeItemValue(this, I18nHelper::procedure, ProcedureSVGGlyph::new, this::getObjectSize));
    }

    /**
     * 获取例程分组类型
     *
     * @return 例程分组类型
     */
    public H2RoutineKind kind() {
        return this.kind;
    }

    // 旧实现取的是库名（H2 单库多模式，库里没有同名模式），改由父链解析模式名，原文注释保留待清理
//    /**
//     * 获取模式名称
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        return this.dbName();
//    }

    @Override
    protected List<H2Routine> selectItems() {
        return this.kind == H2RoutineKind.FUNCTION
        ? this.client().selectFunctions(null, this.schema())
        : this.client().selectProcedures(null, this.schema());
    }

    @Override
    protected ShellDBFunctionTreeItem<?, H2Routine, ShellH2Client, ?> createItemNode(H2Routine item) {
        return new ShellH2RoutineTreeItem(item, this.getTreeView());
    }

    @Override
    protected void updateItemValue(ShellDBFunctionTreeItem<?, H2Routine, ShellH2Client, ?> node, H2Routine item) {
        if (node instanceof ShellH2RoutineTreeItem routineItem) {
            routineItem.value().copy(item);
        }
    }

    @Override
    protected MenuItem createAddMenuItem() {
        return this.kind == H2RoutineKind.FUNCTION
                ? MenuItemHelper.addFunction(this::addFunction)
                : MenuItemHelper.addProcedure(this::addProcedure);
    }

    /**
     * 新增函数
     */
    @Override
    protected void addFunction() {
        H2Routine function = new H2Routine();
        function.setSchema(this.schema());
        function.setType("FUNCTION");
        // 旧实现：直接调用 tabPane 打开设计页，已统一改为发布 db 层设计事件，原文注释保留待清理
//        this.parent().parent().tabPane().openRoutineDesign(function, this);
        ShellDBFunctionEventUtil.designFunction(function, this.parent());
    }

    /**
     * 新增过程
     */
    protected void addProcedure() {
        H2Routine procedure = new H2Routine();
        procedure.setSchema(this.schema());
        procedure.setType("PROCEDURE");
        // 旧实现：直接调用 tabPane 打开设计页，已统一改为发布 db 层设计事件，原文注释保留待清理
//        this.parent().parent().tabPane().openRoutineDesign(procedure, this);
        ShellDBFunctionEventUtil.designFunction(procedure, this.parent());
    }

    /**
     * 获取例程数量
     *
     * @return 例程数量
     */
    public Integer getRoutineSize() {
        return this.getObjectSize();
    }

    /**
     * 添加函数节点
     * <p>
     * H2 函数与过程共用同一分组模型，故需按分组类型过滤，
     * 这是与其它方言分组节点唯一的差异。
     *
     * @param function 函数
     */
    @Override
    public void addFunction(H2Routine function) {
        if (this.kind == H2RoutineKind.FUNCTION) {
            super.addFunction(function);
        }
    }

    /**
     * 添加过程节点
     *
     * @param procedure 过程
     */
    public void addProcedure(H2Routine procedure) {
        if (this.kind == H2RoutineKind.PROCEDURE) {
            this.addItem(procedure);
            ShellDBProcedureEventUtil.procedureAdded(procedure, this.parent());
        }
    }
}
