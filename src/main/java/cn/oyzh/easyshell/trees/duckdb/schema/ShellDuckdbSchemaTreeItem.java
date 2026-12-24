package cn.oyzh.easyshell.trees.duckdb.schema;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.duckdb.ShellDuckdbQueryUtil;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.duckdb.object.DuckdbIndex;
import cn.oyzh.easyshell.duckdb.object.DuckdbSchema;
import cn.oyzh.easyshell.duckdb.object.DuckdbSequence;
import cn.oyzh.easyshell.duckdb.object.DuckdbTable;
import cn.oyzh.easyshell.duckdb.object.DuckdbTrigger;
import cn.oyzh.easyshell.duckdb.object.DuckdbView;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.duckdb.root.ShellDuckdbRootTreeItem;
import cn.oyzh.easyshell.trees.duckdb.table.ShellDuckdbTableTreeItem;
import cn.oyzh.easyshell.trees.duckdb.terminal.ShellDuckdbTerminalTreeItem;
import cn.oyzh.easyshell.trees.duckdb.view.ShellDuckdbViewTreeItem;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.scene.control.TreeItem;
import javafx.stage.Window;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/**
 * DuckDB 模式节点。
 * <p>
 * DuckDB 为单文件单 catalog、多 schema（内置 {@code main}），模式是对象分组、
 * 表/视图/序列设计及数据工作流的实际作用域。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellDuckdbSchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, DuckdbSchema, ShellDuckdbClient, ShellDuckdbRootTreeItem> {

    public ShellDuckdbSchemaTreeItem(DuckdbSchema value, RichTreeView treeView) {
        super(treeView, value);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellDuckdbClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellDuckdbClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        if (this.client().isSupportTriggerFeature()) {
            items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        }
        items.add(new ShellDBSequencesTreeItem<ShellDuckdbClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellDuckdbClient>(this.getTreeView()));
        items.add(new ShellDuckdbTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void editDB() {
        try {
            String newName = MessageBox.prompt("重命名模式", this.schema(), this.getWindow());
            if (StringUtil.isBlank(newName) || StringUtil.equalsIgnoreCase(newName.trim(), this.schema())) {
                return;
            }
            newName = newName.trim();
            DuckdbSchema schema = new DuckdbSchema(newName);
            schema.setDbName(this.dbName());
            schema.setOriginalName(this.schema());
            this.client().alterSchema(schema);
            this.setSchemaName(newName);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    public void setSchemaName(String name) {
        this.value().setName(name);
        this.refresh();
    }

    @Override
    public DBTable selectTable(String tableName) {
        return this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellDuckdbClient, ?> newTableNode(DBTable table) {
        return new ShellDuckdbTableTreeItem(table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellDuckdbClient, ?> newViewNode(DBView view) {
        return new ShellDuckdbViewTreeItem(view, this.getTreeView());
    }

    @Override
    public DBIndex newIndex() {
        return new DuckdbIndex();
    }

    @Override
    public DBTrigger newTrigger() {
        return new DuckdbTrigger();
    }

    @Override
    public DBView newView() {
        DuckdbView view = new DuckdbView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public DBSequence newSequence() {
        DuckdbSequence sequence = new DuckdbSequence();
        sequence.setSchema(this.schema());
        sequence.setDbName(this.dbName());
        return sequence;
    }

    @Override
    public boolean supportsSequenceOrder() {
        return false;
    }

    @Override
    public void applySequenceDefaults(DBSequence sequence) {
        sequence.setCurrentVal(BigInteger.ONE);
        sequence.setIncrementBy(BigInteger.ONE);
    }

    @Override
    public void bindViewCompletion(ShellQueryEditor editor) {
        ShellDuckdbQueryUtil.bindCompletion(editor, this.client());
    }

    @Override
    public String createSequenceSql(DBSequenceCreateParam<?> param) {
        DBSequence sequence = (DBSequence) param.getSequence();
        if (sequence instanceof DuckdbSequence duckdbSequence && StringUtil.isBlank(sequence.getName())) {
            sequence.setName(param.getSequenceName());
        }
        return this.client().showCreateSequence(sequence);
    }

    @Override
    public String alertSequenceSql(DBSequenceAlertParam<?> param) {
        DBSequence sequence = (DBSequence) param.getSequence();
        return this.client().showCreateSequence(sequence);
    }

    @Override
    public ShellDBTablesTreeItem<ShellDuckdbClient> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    @Override
    public ShellDBViewsTreeItem<ShellDuckdbClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    @Override
    public ShellDBQueriesTreeItem<ShellDuckdbClient> getQueryTypeChild() {
        return this.child(ShellDBQueriesTreeItem.class);
    }

    @Override
    public ShellDBSequencesTreeItem<ShellDuckdbClient> getSequenceTypeChild() {
        return this.child(ShellDBSequencesTreeItem.class);
    }

    public void addTable(DuckdbTable table) {
        ShellDBTablesTreeItem<ShellDuckdbClient> group = this.getTableTypeChild();
        if (group != null) {
            group.addTable(table);
        }
    }

    public void addView(DuckdbView view) {
        ShellDBViewsTreeItem<ShellDuckdbClient> group = this.getViewTypeChild();
        if (group != null) {
            group.addView(view);
        }
    }

    public void refreshTableCount() {
        ShellDBTablesTreeItem<ShellDuckdbClient> group = this.getTableTypeChild();
        if (group != null) {
            group.refreshCount();
        }
    }

    public void refreshViewCount() {
        ShellDBViewsTreeItem<ShellDuckdbClient> group = this.getViewTypeChild();
        if (group != null) {
            group.refreshCount();
        }
    }

    public void upsertQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellDuckdbClient> group = this.getQueryTypeChild();
        if (group != null) {
            group.upsertQuery(query);
        }
    }

    public void removeQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellDuckdbClient> group = this.getQueryTypeChild();
        if (group != null) {
            group.removeQuery(query);
        }
    }
}