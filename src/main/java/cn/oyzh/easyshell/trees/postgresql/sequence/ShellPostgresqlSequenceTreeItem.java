package cn.oyzh.easyshell.trees.postgresql.sequence;

import cn.oyzh.easyshell.db.info.ShellDBInfoViewFactory;
import cn.oyzh.easyshell.db.info.ShellDBSequenceInfoData;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.postgresql.ShellPostgresqlEventUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.sequence.PostgresqlSequence;
import cn.oyzh.easyshell.trees.db.DBObjectKind;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.postgresql.schema.ShellPostgresqlSchemaTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.SequenceSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * Postgresql数据库树序列节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellPostgresqlSequenceTreeItem extends DBObjectTreeItem<DBObjectTreeItemValue, PostgresqlSequence, ShellPostgresqlClient, ShellPostgresqlSequencesTreeItem> {

    /**
     * 构造Postgresql数据库树序列节点
     *
     * @param sequence 序列
     * @param treeView 树视图
     */
    public ShellPostgresqlSequenceTreeItem(PostgresqlSequence sequence, RichTreeView treeView) {
        super(treeView, sequence);
        this.setValue(new DBObjectTreeItemValue(this, this::sequenceName, SequenceSVGGlyph::new));
    }

    @Override
    protected DBObjectKind kind() {
        return DBObjectKind.SEQUENCE;
    }

    /**
     * 获取序列名称
     *
     * @return 序列名称
     */
    public String sequenceName() {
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
        ShellPostgresqlEventUtil.designSequence(this.value(), this.dbItem());
    }

    @Override
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteSequence(this.sequenceName());
    }

    @Override
    protected void dropObject() {
        this.dbItem().dropSequence(this.value());
    }

    @Override
    protected void onDropped() {
        ShellPostgresqlEventUtil.dropSequence(this);
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        this.dbItem().renameSequence(oldName, newName);
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        ShellPostgresqlEventUtil.sequenceRenamed(oldName, newName, this.dbItem());
    }

    @Override
    public void cloneObject(boolean includeRecord) {
        StageManager.showMask(this.getWindow(), this::doCloneSequence);
    }

    /**
     * 执行克隆序列
     */
    private void doCloneSequence() {
        try {
            String cloneSequence = this.sequenceName() + DBUtil.genCloneName();
            this.dbItem().cloneSequence(this.sequenceName(), cloneSequence);
            PostgresqlSequence sequence = this.dbItem().selectSequence(cloneSequence);
            this.parent().addSequence(sequence);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查看序列信息
     */
    @Override
    public void showInfo() {
        ShellDBInfoViewFactory.sequenceInfo(this::loadSequenceInfo);
    }

    /**
     * 加载序列信息
     *
     * @return 序列信息
     */
    private ShellDBSequenceInfoData loadSequenceInfo() {
        PostgresqlSequence sequence = this.dbItem().selectSequence(this.sequenceName());
        if (sequence == null) {
            return null;
        }
        ShellDBSequenceInfoData data = ShellDBSequenceInfoData.of(DBDialect.POSTGRESQL, sequence.getName())
                .createDefinition(sequence.getCreateDefinition());
        if (sequence.getMinVal() != null) { data.minVal(sequence.getMinVal() + ""); }
        if (sequence.getMaxVal() != null) { data.maxVal(sequence.getMaxVal() + ""); }
        if (sequence.getCurrentVal() != null) { data.currentVal(sequence.getCurrentVal() + ""); }
        if (sequence.getIncrementBy() != null) { data.incrementBy(sequence.getIncrementBy() + ""); }
        data.order(sequence.isOrder() ? "Y" : "N")
                .cycle(sequence.isCycle() ? "Y" : "N");
        return data;
    }
}
