package cn.oyzh.easyshell.trees.postgresql.procedure;

import cn.oyzh.easyshell.db.info.ShellDBDefinitionInfoData;
import cn.oyzh.easyshell.db.info.ShellDBInfoViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.postgresql.ShellPostgresqlEventUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.procedure.PostgresqlProcedure;
import cn.oyzh.easyshell.trees.db.DBObjectKind;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * Postgresql数据库树过程节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellPostgresqlProcedureTreeItem extends DBObjectTreeItem<DBObjectTreeItemValue, PostgresqlProcedure, ShellPostgresqlClient, ShellPostgresqlProceduresTreeItem> {

    /**
     * 构造Postgresql数据库树过程节点
     *
     * @param procedure 过程
     * @param treeView  树视图
     */
    public ShellPostgresqlProcedureTreeItem(PostgresqlProcedure procedure, RichTreeView treeView) {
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
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.dbName();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect info() {
        return this.parent().info();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.parent().infoName();
    }

    /**
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellPostgresqlSchemaTreeItem dbItem() {
        return this.parent().parent();
    }

    @Override
    public void open() {
        this.design();
    }

    @Override
    public void design() {
        ShellPostgresqlEventUtil.designProcedure(this.value(), this.dbItem());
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
        ShellPostgresqlEventUtil.dropProcedure(this);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameProcedure(oldName, newName);
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        ShellPostgresqlEventUtil.procedureRenamed(oldName, newName, this.dbItem());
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
            String cloneProcedure = this.procedureName() + DBUtil.genCloneName();
            this.dbItem().cloneProcedure(this.procedureName(), cloneProcedure);
            PostgresqlProcedure procedure = this.dbItem().selectProcedure(cloneProcedure);
            this.parent().addProcedure(procedure);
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
        PostgresqlProcedure procedure = this.dbItem().selectProcedure(this.procedureName());
        if (procedure == null) {
            return null;
        }
        return ShellDBDefinitionInfoData.of(DBDialect.POSTGRESQL, procedure.getName())
                .definition(procedure.getDefinition())
                .createDefinition(procedure.getCreateDefinition());
    }
}
