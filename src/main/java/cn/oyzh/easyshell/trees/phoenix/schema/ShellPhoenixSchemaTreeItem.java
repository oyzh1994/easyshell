package cn.oyzh.easyshell.trees.phoenix.schema;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixQueryUtil;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.phoenix.object.PhoenixIndex;
import cn.oyzh.easyshell.phoenix.object.PhoenixSchema;
import cn.oyzh.easyshell.phoenix.object.PhoenixSequence;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.easyshell.phoenix.object.PhoenixTrigger;
import cn.oyzh.easyshell.phoenix.object.PhoenixView;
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
import cn.oyzh.easyshell.trees.phoenix.root.ShellPhoenixRootTreeItem;
import cn.oyzh.easyshell.trees.phoenix.table.ShellPhoenixTableTreeItem;
import cn.oyzh.easyshell.trees.phoenix.terminal.ShellPhoenixTerminalTreeItem;
import cn.oyzh.easyshell.trees.phoenix.view.ShellPhoenixViewTreeItem;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixViewFactory;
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
 * Phoenix 模式节点。
 * <p>
 * Phoenix 为单 catalog、多 schema（默认模式没有名字，界面以 {@code DEFAULT} 表示），模式是对象分组、
 * 表/视图设计及数据工作流的实际作用域。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellPhoenixSchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, PhoenixSchema, ShellPhoenixClient, ShellPhoenixRootTreeItem> {

    public ShellPhoenixSchemaTreeItem(PhoenixSchema value, RichTreeView treeView) {
        super(treeView, value);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellPhoenixClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellPhoenixClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        // Phoenix 支持序列（CREATE SEQUENCE / DROP SEQUENCE），不支持触发器
        items.add(new ShellDBSequencesTreeItem<ShellPhoenixClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellPhoenixClient>(this.getTreeView()));
        items.add(new ShellPhoenixTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void editDB() {
        ShellPhoenixViewFactory.updateSchema(this.value(), this.parent());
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
    public ShellDBTableTreeItem<?, ?, ShellPhoenixClient, ?> newTableNode(DBTable table) {
        return new ShellPhoenixTableTreeItem(table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellPhoenixClient, ?> newViewNode(DBView view) {
        return new ShellPhoenixViewTreeItem((PhoenixView) view, this.getTreeView());
    }

    @Override
    public DBIndex newIndex() {
        return new PhoenixIndex();
    }

    @Override
    public DBTrigger newTrigger() {
        return new PhoenixTrigger();
    }

    @Override
    public DBView newView() {
        PhoenixView view = new PhoenixView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public DBSequence newSequence() {
        PhoenixSequence sequence = new PhoenixSequence();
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
        ShellPhoenixQueryUtil.bindCompletion(editor, this.client());
    }

    @Override
    public String createSequenceSql(DBSequenceCreateParam<?> param) {
        DBSequence sequence = (DBSequence) param.getSequence();
        if (sequence instanceof PhoenixSequence phoenixSequence && StringUtil.isBlank(sequence.getName())) {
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
    public ShellDBTablesTreeItem<ShellPhoenixClient> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    @Override
    public ShellDBViewsTreeItem<ShellPhoenixClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    @Override
    public ShellDBQueriesTreeItem<ShellPhoenixClient> getQueryTypeChild() {
        return this.child(ShellDBQueriesTreeItem.class);
    }

    @Override
    public ShellDBSequencesTreeItem<ShellPhoenixClient> getSequenceTypeChild() {
        return this.child(ShellDBSequencesTreeItem.class);
    }

    /**
     * 添加表。
     *
     * @param table 表。
     */
    public void addTable(PhoenixTable table) {
        ShellDBTablesTreeItem<ShellPhoenixClient> group = this.getTableTypeChild();
        if (group != null) {
            group.addTable(table);
        }
    }

    /**
     * 添加视图。
     *
     * @param view 视图。
     */
    public void addView(PhoenixView view) {
        ShellDBViewsTreeItem<ShellPhoenixClient> group = this.getViewTypeChild();
        if (group != null) {
            group.addView(view);
        }
    }

    /**
     * 执行 refreshTableCount 操作。
     */
    public void refreshTableCount() {
        ShellDBTablesTreeItem<ShellPhoenixClient> group = this.getTableTypeChild();
        if (group != null) {
            group.refreshCount();
        }
    }

    /**
     * 执行 refreshViewCount 操作。
     */
    public void refreshViewCount() {
        ShellDBViewsTreeItem<ShellPhoenixClient> group = this.getViewTypeChild();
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
        ShellDBQueriesTreeItem<ShellPhoenixClient> group = this.getQueryTypeChild();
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
        ShellDBQueriesTreeItem<ShellPhoenixClient> group = this.getQueryTypeChild();
        if (group != null) {
            group.removeQuery(query);
        }
    }
}
