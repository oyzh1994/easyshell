package cn.oyzh.easyshell.trees.cratedb.schema;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.cratedb.ShellCrateDBQueryUtil;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.cratedb.object.CrateDBIndex;
import cn.oyzh.easyshell.cratedb.object.CrateDBSchema;
import cn.oyzh.easyshell.cratedb.object.CrateDBSequence;
import cn.oyzh.easyshell.cratedb.object.CrateDBTable;
import cn.oyzh.easyshell.cratedb.object.CrateDBTrigger;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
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
import cn.oyzh.easyshell.trees.cratedb.root.ShellCrateDBRootTreeItem;
import cn.oyzh.easyshell.trees.cratedb.table.ShellCrateDBTableTreeItem;
import cn.oyzh.easyshell.trees.cratedb.terminal.ShellCrateDBTerminalTreeItem;
import cn.oyzh.easyshell.trees.cratedb.view.ShellCrateDBViewTreeItem;
import cn.oyzh.easyshell.util.cratedb.ShellCrateDBViewFactory;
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
 * CrateDB 模式节点。
 * <p>
 * CrateDB 为单 catalog、多 schema（默认 {@code doc}），模式是对象分组、
 * 表/视图设计及数据工作流的实际作用域。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBSchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, CrateDBSchema, ShellCrateDBClient, ShellCrateDBRootTreeItem> {

    public ShellCrateDBSchemaTreeItem(CrateDBSchema value, RichTreeView treeView) {
        super(treeView, value);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellCrateDBClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellCrateDBClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        // CrateDB 不支持触发器与序列，不展示对应节点
        items.add(new ShellDBQueriesTreeItem<ShellCrateDBClient>(this.getTreeView()));
        items.add(new ShellCrateDBTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void editDB() {
        ShellCrateDBViewFactory.updateSchema(this.value(), this.parent());
    }

    /**
     * 设置模式名称。
     *
     * @param name 名称。
     */
    public void setSchemaName(String name) {
        this.value().setName(name);
        this.refresh();
    }

    @Override
    public DBTable selectTable(String tableName) {
        return this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellCrateDBClient, ?> newTableNode(DBTable table) {
        return new ShellCrateDBTableTreeItem(table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellCrateDBClient, ?> newViewNode(DBView view) {
        return new ShellCrateDBViewTreeItem((CrateDBView) view, this.getTreeView());
    }

    @Override
    public DBIndex newIndex() {
        return new CrateDBIndex();
    }

    @Override
    public DBTrigger newTrigger() {
        return new CrateDBTrigger();
    }

    @Override
    public DBView newView() {
        CrateDBView view = new CrateDBView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public DBSequence newSequence() {
        CrateDBSequence sequence = new CrateDBSequence();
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
        ShellCrateDBQueryUtil.bindCompletion(editor, this.client());
    }

    @Override
    public String createSequenceSql(DBSequenceCreateParam<?> param) {
        DBSequence sequence = (DBSequence) param.getSequence();
        if (sequence instanceof CrateDBSequence cratedbSequence && StringUtil.isBlank(sequence.getName())) {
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
    public ShellDBTablesTreeItem<ShellCrateDBClient> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    @Override
    public ShellDBViewsTreeItem<ShellCrateDBClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    @Override
    public ShellDBQueriesTreeItem<ShellCrateDBClient> getQueryTypeChild() {
        return this.child(ShellDBQueriesTreeItem.class);
    }

    @Override
    public ShellDBSequencesTreeItem<ShellCrateDBClient> getSequenceTypeChild() {
        return this.child(ShellDBSequencesTreeItem.class);
    }

    /**
     * 添加表。
     *
     * @param table 表。
     */
    public void addTable(CrateDBTable table) {
        ShellDBTablesTreeItem<ShellCrateDBClient> group = this.getTableTypeChild();
        if (group != null) {
            group.addTable(table);
        }
    }

    /**
     * 添加视图。
     *
     * @param view 视图。
     */
    public void addView(CrateDBView view) {
        ShellDBViewsTreeItem<ShellCrateDBClient> group = this.getViewTypeChild();
        if (group != null) {
            group.addView(view);
        }
    }

    /**
     * 执行 refreshTableCount 操作。
     */
    public void refreshTableCount() {
        ShellDBTablesTreeItem<ShellCrateDBClient> group = this.getTableTypeChild();
        if (group != null) {
            group.refreshCount();
        }
    }

    /**
     * 执行 refreshViewCount 操作。
     */
    public void refreshViewCount() {
        ShellDBViewsTreeItem<ShellCrateDBClient> group = this.getViewTypeChild();
        if (group != null) {
            group.refreshCount();
        }
    }

    /**
     * 执行 upsertQuery 操作。
     *
     * @param query 参数 query。
     */
    public void upsertQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellCrateDBClient> group = this.getQueryTypeChild();
        if (group != null) {
            group.upsertQuery(query);
        }
    }

    /**
     * 移除Query。
     *
     * @param query 参数 query。
     */
    public void removeQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellCrateDBClient> group = this.getQueryTypeChild();
        if (group != null) {
            group.removeQuery(query);
        }
    }
}