package cn.oyzh.easyshell.trees.mariadb.procedure;

import cn.oyzh.easyshell.db.info.ShellDBDefinitionInfoData;
import cn.oyzh.easyshell.db.info.ShellDBInfoViewFactory;
import cn.oyzh.easyshell.event.mariadb.ShellMariadbEventUtil;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mariadb.procedure.MariadbProcedure;
import cn.oyzh.easyshell.trees.db.DBObjectKind;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * mariadb过程节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbProcedureTreeItem extends DBObjectTreeItem<DBObjectTreeItemValue, MariadbProcedure, ShellMariadbClient, ShellMariadbProceduresTreeItem> {

    /**
     * 构造过程节点
     *
     * @param procedure 过程对象
     * @param treeView  树视图
     */
    public ShellMariadbProcedureTreeItem(MariadbProcedure procedure, RichTreeView treeView) {
        super(treeView, procedure);
        this.setValue(new DBObjectTreeItemValue(this, this::procedureName, ProcedureSVGGlyph::new));
    }

    @Override
    protected DBObjectKind kind() {
        return DBObjectKind.PROCEDURE;
    }

    /**
     * 获取过程名称
     *
     * @return 过程名称
     */
    public String procedureName() {
        return this.objectName();
    }

    /**
     * 获取所属数据库节点
     *
     * @return 数据库节点
     */
    public ShellMariadbDatabaseTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    public void open() {
        this.design();
    }

    @Override
    public void design() {
        ShellMariadbEventUtil.designProcedure(this.value(), this.dbItem());
    }

    @Override
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteProcedure(this.procedureName());
    }

    @Override
    protected void dropObject() {
        this.dbItem().dropProcedure(this.value());
    }

    @Override
    protected void onDropped() {
        ShellMariadbEventUtil.dropProcedure(this);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameProcedure(oldName, newName);
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        ShellMariadbEventUtil.procedureRenamed(oldName, newName, this.dbItem());
    }

    @Override
    public void cloneObject(boolean includeRecord) {
        StageManager.showMask(this.getWindow(), this::doCloneProcedure);
    }

    /**
     * 执行克隆过程
     */
    private void doCloneProcedure() {
        try {
            String cloneName = this.procedureName() + DBUtil.genCloneName();
            this.dbItem().cloneProcedure(this.procedureName(), cloneName);
            MariadbProcedure procedure = this.dbItem().selectProcedure(cloneName);
            this.dbItem().getProcedureTypeChild().addProcedure(procedure);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查看过程信息
     */
    @Override
    public void showInfo() {
        ShellDBInfoViewFactory.procedureInfo(this::loadProcedureInfo);
    }

    /**
     * 加载过程信息
     *
     * @return 过程信息
     */
    private ShellDBDefinitionInfoData loadProcedureInfo() {
        MariadbProcedure procedure = this.dbItem().selectProcedure(this.procedureName());
        if (procedure == null) {
            return null;
        }
        return ShellDBDefinitionInfoData.of(DBDialect.MARIADB, procedure.getName())
                .comment(procedure.getComment())
                .definition(procedure.getDefinition())
                .createDefinition(procedure.getCreateDefinition());
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.parent().infoName();
    }
}
