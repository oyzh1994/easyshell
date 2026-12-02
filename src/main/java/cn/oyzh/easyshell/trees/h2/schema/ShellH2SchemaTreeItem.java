package cn.oyzh.easyshell.trees.h2.schema;

import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.index.H2Index;
import cn.oyzh.easyshell.h2.schema.H2Schema;
import cn.oyzh.easyshell.h2.trigger.H2Trigger;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.h2.function.ShellH2FunctionsTreeItem;
import cn.oyzh.easyshell.trees.h2.procedure.ShellH2ProceduresTreeItem;
import cn.oyzh.easyshell.trees.h2.query.ShellH2QueriesTreeItem;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.h2.sequence.ShellH2SequencesTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TablesTreeItem;
import cn.oyzh.easyshell.trees.h2.terminal.ShellH2TerminalTreeItem;
import cn.oyzh.easyshell.trees.h2.view.ShellH2ViewsTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.h2.ShellH2ViewFactory;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * H2 模式节点。
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellH2SchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, H2Schema, ShellH2Client, ShellH2RootTreeItem> {

    /**
     * 构造模式节点
     *
     * @param value    模式
     * @param treeView 树视图
     */
    public ShellH2SchemaTreeItem(H2Schema value, RichTreeView treeView) {
        super(treeView, value);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.scopeName();
    }

    /**
     * 更新模式节点名称
     *
     * @param name 新模式名称
     */
    public void setSchemaName(String name) {
        this.value().setName(name);
        this.refresh();
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellH2TablesTreeItem(this.getTreeView()));
        items.add(new ShellH2ViewsTreeItem(this.getTreeView()));
        items.add(new ShellIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellH2FunctionsTreeItem(this.getTreeView()));
        items.add(new ShellH2ProceduresTreeItem(this.getTreeView()));
        items.add(new ShellH2SequencesTreeItem(this.getTreeView()));
        items.add(new ShellH2QueriesTreeItem(this.getTreeView()));
        items.add(new ShellH2TerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    protected String confirmDeleteMessage() {
        return ShellI18nHelper.confirmDeleteSchema(this.schema());
    }

    @Override
    protected boolean dropScope() {
        this.parent().dropSchema(this.schema());
        return true;
    }

    @Override
    protected void onDropped() {
        this.closeDB();
    }

    @Override
    protected void onClosed() {
        this.parent().tabPane().closeSchemaTabs(this.schema());
    }

    /**
     * 编辑模式名称
     */
    @Override
    public void editDB() {
        ShellH2ViewFactory.updateSchema(this.value(), this.parent());
    }

    @Override
    protected void dump() {
        ShellH2ViewFactory.dumpData(this.client(), this.schema(), null, 1, 0);
    }

    @Override
    protected void runSqlFile() {
        ShellH2ViewFactory.runSqlFile(this.client(), this.schema());
    }

    @Override
    protected void transportData() {
        ShellH2ViewFactory.transportData(this.info(), this.schema());
    }

    @Override
    public DBIndex newIndex() {
        return new H2Index();
    }

    @Override
    public void dropIndex(String indexName, String tableName) {
        this.client().dropIndex(this.schema(), indexName, tableName);
    }

    @Override
    public DBTrigger newTrigger() {
        return new H2Trigger();
    }
}
