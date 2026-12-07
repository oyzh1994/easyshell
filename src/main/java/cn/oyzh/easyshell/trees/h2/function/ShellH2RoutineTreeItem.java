package cn.oyzh.easyshell.trees.h2.function;

import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.db.param.DBRenameParam;

/**
 * H2 函数/过程节点。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellH2RoutineTreeItem extends ShellDBFunctionTreeItem<ShellH2Client> {

    /**
     * 构造例程节点
     *
     * @param value    例程
     * @param treeView 树视图
     */
    public ShellH2RoutineTreeItem(DBFunction value, RichTreeView treeView) {
        super(value, treeView);
        super.setFilterable(true);
        this.setValue(new ShellDBObjectTreeItemValue(this, this::routineName,
                () -> this.isProcedure() ? new ProcedureSVGGlyph() : new FunctionSVGGlyph()));
    }

    /**
     * 获取例程名称
     *
     * @return 例程名称
     */
    public String routineName() {
        return this.objectName();
    }

    /**
     * 是否为存储过程
     *
     * @return 结果
     */
    private boolean isProcedure() {
        ShellDBFunctionGroupTreeItem<?> group = this.parent();
        return group instanceof ShellH2RoutinesTreeItem routineGroup
                && routineGroup.kind() == H2RoutineKind.PROCEDURE;
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellH2SchemaTreeItem schemaItem() {
        return this.scopeItem();
    }

    @Override
    protected boolean infoSupported() {
        return false;
    }

    // 旧实现：已由父类 ShellDBFunctionTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void open() {
    //        this.design();
    //    }

    // 旧实现：已由父类 ShellDBFunctionTreeItem#open/#design 统一为模板方法，原文注释保留待清理
    //    @Override
    //    public void design() {
    //        this.schemaItem().parent().tabPane().openRoutineDesign(this.value(), this.parent());
    //    }

    @Override
    protected String confirmDeleteMessage() {
        return this.isProcedure()
                ? ShellI18nHelper.confirmDeleteProcedure(this.routineName())
                : ShellI18nHelper.confirmDeleteFunction(this.routineName());
    }

    // 旧实现：已由父类 ShellDBFunctionTreeItem#dropObject 统一为模板方法，原文注释保留待清理
    //    @Override
    //    protected void dropObject() throws Exception {
    //        this.client().dropFunction(this.value());
    //    }

    // 已由父类 ShellDBFunctionTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onDropped() {
//        this.schemaItem().parent().tabPane().closeFunctionDesignTabs(this.schema(), this.routineName());
//    }

    // 旧实现：直接关闭设计页且包含无效的名称回写，已由父类 ShellDBFunctionTreeItem 的统一实现取代（关闭设计页改由重命名事件处理），原文注释保留待清理。
//    @Override
//    protected void renameObject(String oldName, String newName) {
//        this.client().renameFunction(this.dbName(), this.schema(), oldName, newName);
//        H2Routine routine = this.value();
//        this.schemaItem().parent().tabPane().closeFunctionDesignTabs(this.schema(), oldName);
//        this.value().setName(routine.getName());
//    }

    // 已由父类 ShellDBFunctionTreeItem 的统一实现取代（含统一事件发布），原文注释保留待清理。
//    protected void onRenamed(String oldName, String newName) {
//        this.parent().reloadChild();
//    }

    // 旧实现：「遮罩 → 执行」整段写在子类里（其余方言只实现 doCloneFunction），
    // 遮罩已由父类 ShellDBFunctionTreeItem#cloneObject 统一提供，原文注释保留待清理。
//    @Override
//    public void cloneObject() {
//        StageManager.showMask(this.getWindow(), () -> {
//            try {
//                String cloneName = this.routineName() + DBUtil.genCloneName();
//                this.client().cloneFunction(this.dbName(), this.schema(), this.routineName(), cloneName);
//                this.parent().reloadChild();
//            } catch (Exception ex) {
//                MessageBox.exception(ex, this.getWindow());
//            }
//        });
//    }

    /**
     * 执行克隆例程
     * <p>
     * H2 例程与函数/过程共用同一模型，克隆后由分组整体重载，
     * 不像其它方言那样单独查询新对象再回插节点。
     */
    @Override
    protected void doCloneFunction() {
        try {
            String cloneName = this.routineName() + DBUtil.genCloneName();
            this.client().cloneFunction(new DBRenameParam(this.dbName(), this.schema(), this.routineName(), cloneName));
            this.parent().reloadChild();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 加载函数信息
     * <p>
     * H2 例程节点不支持信息页（{@link #infoSupported()} 返回 false），故返回 null。
     *
     * @return 函数信息
     */
    @Override
    protected ShellInfoDefinition loadFunctionInfo() {
        return null;
    }

}
