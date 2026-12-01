package cn.oyzh.easyshell.trees.h2.sequence;

import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.sequence.H2Sequence;
import cn.oyzh.easyshell.trees.db.DBObjectKind;
import cn.oyzh.easyshell.trees.db.DBObjectCapability;
import cn.oyzh.easyshell.trees.db.DBObjectTreeItem;
import cn.oyzh.easyshell.trees.db.value.DBObjectTreeItemValue;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.svg.glyph.database.SequenceSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * H2 序列节点。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellH2SequenceTreeItem extends DBObjectTreeItem<DBObjectTreeItemValue, H2Sequence, ShellH2Client, ShellH2SequencesTreeItem> {

    /**
     * 构造序列节点
     *
     * @param sequence 序列
     * @param treeView 树视图
     */
    public ShellH2SequenceTreeItem(H2Sequence sequence, RichTreeView treeView) {
        super(treeView, sequence);
        super.setFilterable(true);
        this.setValue(new DBObjectTreeItemValue(this, this::sequenceName, SequenceSVGGlyph::new));
    }

    @Override
    protected DBObjectKind kind() {
        return DBObjectKind.SEQUENCE;
    }

    @Override
    public boolean supports(DBObjectCapability capability) {
        return capability != DBObjectCapability.INFO;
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
     * 获取所属模式节点
     *
     * @return 模式节点
     */
    public ShellH2SchemaTreeItem schemaItem() {
        return this.scopeItem();
    }

    @Override
    public void open() {
        this.design();
    }

    @Override
    public void design() {
        this.schemaItem().parent().tabPane().openSequenceDesign(this.value(), this.parent());
    }

    @Override
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteSequence(this.sequenceName());
    }

    @Override
    protected void dropObject() {
        this.client().dropSequence(this.dbName(), this.sequenceName());
    }

    @Override
    protected void onDropped() {
        this.schemaItem().parent().tabPane().closeSequenceDesignTabs(this.dbName(), this.sequenceName());
    }

    @Override
    protected void renameObject(String oldName, String newName) {
        H2Sequence sequence = this.client().renameSequence(this.dbName(), oldName, newName);
        this.schemaItem().parent().tabPane().closeSequenceDesignTabs(this.dbName(), oldName);
        this.value().setName(sequence.getName());
    }

    @Override
    protected void onRenamed(String oldName, String newName) {
        this.parent().reloadChild();
    }

    @Override
    public void cloneObject(boolean includeRecord) {
        StageManager.showMask(this.getWindow(), () -> {
            try {
                String cloneName = this.sequenceName() + DBUtil.genCloneName();
                this.client().cloneSequence(this.dbName(), this.sequenceName(), cloneName);
                this.parent().reloadChild();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }
}
