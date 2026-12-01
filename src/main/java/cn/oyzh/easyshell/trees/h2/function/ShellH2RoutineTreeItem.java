package cn.oyzh.easyshell.trees.h2.function;

import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.routine.H2Routine;
import cn.oyzh.easyshell.trees.db.DBObjectKind;
import cn.oyzh.easyshell.trees.db.DBObjectCapability;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * H2 函数/过程节点。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellH2RoutineTreeItem extends DBObjectTreeItem<DBObjectTreeItemValue, H2Routine, ShellH2Client, ShellH2RoutinesTreeItem> {

    /**
     * 构造例程节点
     *
     * @param value    例程
     * @param treeView 树视图
     */
    public ShellH2RoutineTreeItem(H2Routine value, RichTreeView treeView) {
        super(treeView, value);
        super.setFilterable(true);
        this.setValue(new DBObjectTreeItemValue(this, this::routineName,
                () -> this.kind() == DBObjectKind.PROCEDURE ? new ProcedureSVGGlyph() : new FunctionSVGGlyph()));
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
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellH2SchemaTreeItem schemaItem() {
        return this.scopeItem();
    }

    @Override
    protected DBObjectKind kind() {
        ShellH2RoutinesTreeItem group = this.parent();
        return group != null && group.kind() == H2RoutineKind.PROCEDURE
                ? DBObjectKind.PROCEDURE
                : DBObjectKind.FUNCTION;
    }

    @Override
    public boolean supports(DBObjectCapability capability) {
        return capability != DBObjectCapability.INFO;
    }

    @Override
    public void open() {
        this.design();
    }

    @Override
    public void design() {
        this.schemaItem().parent().tabPane().openRoutineDesign(this.value(), this.parent());
    }

    @Override
    protected String confirmDeleteMessage() {
        return this.kind() == DBObjectKind.PROCEDURE
                ? ShellI18nHelper.confirmDeleteProcedure(this.routineName())
                : ShellI18nHelper.confirmDeleteFunction(this.routineName());
    }

    @Override
    protected void dropObject() {
        this.client().dropFunction(this.dbName(), this.routineName());
    }

    @Override
    protected void onDropped() {
        this.schemaItem().parent().tabPane().closeFunctionDesignTabs(this.dbName(), this.routineName());
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        H2Routine routine = this.client().renameFunction(this.dbName(), oldName, newName);
        this.schemaItem().parent().tabPane().closeFunctionDesignTabs(this.dbName(), oldName);
        this.value().setName(routine.getName());
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        this.parent().reloadChild();
    }

    @Override
    public void cloneObject(boolean includeRecord) {
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String cloneName = this.routineName() + DBUtil.genCloneName();
                this.client().cloneFunction(this.dbName(), this.routineName(), cloneName);
                this.parent().reloadChild();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }
}
