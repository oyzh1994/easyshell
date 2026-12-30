package cn.oyzh.easyshell.trees.iris.schema;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import java.math.BigInteger;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTriggers;

import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisCheck;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisForeignKey;
import cn.oyzh.easyshell.iris.object.IrisFunction;
import cn.oyzh.easyshell.iris.object.IrisIndex;
import cn.oyzh.easyshell.iris.object.IrisProcedure;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.easyshell.iris.object.IrisSchema;
import cn.oyzh.easyshell.iris.object.IrisSequence;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.iris.object.IrisTrigger;
import cn.oyzh.easyshell.iris.object.IrisTypeDefinition;
import cn.oyzh.easyshell.iris.object.IrisView;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.iris.database.ShellIrisDatabaseTreeItem;
import cn.oyzh.easyshell.trees.iris.table.ShellIrisTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.iris.terminal.ShellIrisTerminalTreeItem;
import cn.oyzh.easyshell.trees.iris.view.ShellIrisViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.util.iris.ShellIrisViewFactory;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.type.DBType;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;

/**
 * Iris数据库树模式节点
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisSchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, IrisSchema, ShellIrisClient, ShellIrisDatabaseTreeItem> {

    /**
     * 构造Iris数据库树模式节点
     *
     * @param schema   模式
     * @param treeView 树视图
     */
    public ShellIrisSchemaTreeItem(IrisSchema schema, RichTreeView treeView) {
        super(treeView, schema);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellIrisClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellIrisClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionsTreeItem<ShellIrisClient>(this.getTreeView()));
        items.add(new ShellDBProceduresTreeItem<ShellIrisClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellIrisClient>(this.getTreeView()));
        items.add(new ShellIrisTerminalTreeItem(this.getTreeView()));
        return items;
    }

    @Override
    public void editDB() {
        ShellIrisViewFactory.updateSchema(this.value(), this.parent());
    }

    @Override
    public String dataScope() {
        return IrisDataAdapter.scopeName(this.dbName(), this.schema());
    }

    @Override
    public ShellDBTablesTreeItem<ShellIrisClient> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    @Override
    public List<ShellIrisTableTreeItem> getTableChild() {
        List<ShellIrisTableTreeItem> list = new ArrayList<>();
        ShellDBTablesTreeItem<ShellIrisClient> typeChild = this.getTableTypeChild();
        if (typeChild != null) {
            for (RichTreeItem<?> child : typeChild.richChildren()) {
                if (child instanceof ShellIrisTableTreeItem treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    @Override
    public ShellDBViewsTreeItem<ShellIrisClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    @Override
    public List<ShellIrisViewTreeItem> getViewChild() {
        List<ShellIrisViewTreeItem> list = new ArrayList<>();
        ShellDBViewsTreeItem<ShellIrisClient> typeChild = this.getViewTypeChild();
        if (typeChild != null) {
            for (RichTreeItem<?> child : typeChild.richChildren()) {
                if (child instanceof ShellIrisViewTreeItem treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    @Override
    public List<ShellDBIndexTreeItem> getIndexChild() {
        List<ShellDBIndexTreeItem> list = new ArrayList<>();
        ShellDBIndexesTreeItem typeChild = this.getIndexTypeChild();
        if (typeChild != null) {
            for (RichTreeItem<?> child : typeChild.richChildren()) {
                if (child instanceof ShellDBIndexTreeItem treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    @Override
    public ShellDBFunctionsTreeItem<ShellIrisClient> getFunctionTypeChild() {
        return this.child(ShellDBFunctionsTreeItem.class);
    }

    @Override
    public List<ShellDBFunctionTreeItem<?>> getFunctionChild() {
        List<ShellDBFunctionTreeItem<?>> list = new ArrayList<>();
        ShellDBFunctionsTreeItem<ShellIrisClient> typeChild = this.getFunctionTypeChild();
        if (typeChild != null) {
            for (RichTreeItem<?> child : typeChild.richChildren()) {
                if (child instanceof ShellDBFunctionTreeItem<?> treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    @Override
    public ShellDBProceduresTreeItem<ShellIrisClient> getProcedureTypeChild() {
        return this.child(ShellDBProceduresTreeItem.class);
    }

    @Override
    public List<ShellDBProcedureTreeItem<?>> getProcedureChild() {
        List<ShellDBProcedureTreeItem<?>> list = new ArrayList<>();
        ShellDBProceduresTreeItem<ShellIrisClient> typeChild = this.child(ShellDBProceduresTreeItem.class);
        if (typeChild != null) {
            for (RichTreeItem<?> child : typeChild.richChildren()) {
                if (child instanceof ShellDBProcedureTreeItem<?> treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    /**
     * 创建表
     *
     * @param table       表
     * @param columns     列
     * @param indexes     索引
     * @param foreignKeys 外键
     * @param triggers    触发器
     * @param checks      检查约束
     */
    public void createTable(IrisTable table, DBColumns<IrisColumn> columns, DBIndexs<IrisIndex> indexes, DBForeignKeys<IrisForeignKey> foreignKeys, DBTriggers<IrisTrigger> triggers, DBChecks<IrisCheck> checks) {
        this.client().createTable(this.createTableParam(table, columns, indexes, foreignKeys, triggers, checks));
    }

    /**
     * 构建创建表参数
     *
     * @param table       表
     * @param columns     列
     * @param indexes     索引
     * @param foreignKeys 外键
     * @param triggers    触发器
     * @param checks      检查约束
     * @return 创建表参数
     */
    public DBTableCreateParam<IrisTable> createTableParam(IrisTable table, DBColumns<IrisColumn> columns, DBIndexs<IrisIndex> indexes, DBForeignKeys<IrisForeignKey> foreignKeys, DBTriggers<IrisTrigger> triggers, DBChecks<IrisCheck> checks) {
        table.setDbName(this.dbName());
        DBTableCreateParam<IrisTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setChecks(checks);
        param.setColumns(columns);
        param.setIndexes(indexes);
        param.setTriggers(triggers);
        param.setForeignKeys(foreignKeys);
        return param;
    }

    /**
     * 修改表
     *
     * @param table       表
     * @param columns     列
     * @param indexes     索引
     * @param foreignKeys 外键
     * @param triggers    触发器
     * @param checks      检查约束
     */
    public void alterTable(IrisTable table, DBColumns<IrisColumn> columns, DBIndexs<IrisIndex> indexes, DBForeignKeys<IrisForeignKey> foreignKeys, DBTriggers<IrisTrigger> triggers, DBChecks<IrisCheck> checks) {
        this.client().alertTable(this.alterTableParam(table, columns, indexes, foreignKeys, triggers, checks));
    }

    /**
     * 构建修改表参数
     *
     * @param table       表
     * @param columns     列
     * @param indexes     索引
     * @param foreignKeys 外键
     * @param triggers    触发器
     * @param checks      检查约束
     * @return 修改表参数
     */
    public DBTableAlertParam<IrisTable> alterTableParam(IrisTable table, DBColumns<IrisColumn> columns, DBIndexs<IrisIndex> indexes, DBForeignKeys<IrisForeignKey> foreignKeys, DBTriggers<IrisTrigger> triggers, DBChecks<IrisCheck> checks) {
        table.setDbName(this.dbName());
        DBTableAlertParam<IrisTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setChecks(checks);
        param.setColumns(columns);
        param.setIndexes(indexes);
        param.setTriggers(triggers);
        param.setForeignKeys(foreignKeys);
        param.setPrimaryKeys(this.selectPrimaryKeys(table.getName()));
        param.setExistAutoIncrement(this.existAutoIncrement(table.getName()));
        param.setExistPrimaryKey(CollectionUtil.isNotEmpty(param.getPrimaryKeys()));
        return param;
    }

    @Override
    public IrisTable selectTable(String tableName) {
        return this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
    }

    /**
     * 查询单条记录
     *
     * @param param 查询记录参数
     * @return 记录
     */
    public IrisRecord selectRecord(DBRecordSelectParam<IrisColumn, IrisRecordPrimaryKey> param) {
        return this.client().selectRecord(param);
    }

    @Override
    public DBFunction newFunction() {
        IrisFunction function = new IrisFunction();
        function.setSchema(this.schema());
        return function;
    }

    @Override
    public DBProcedure newProcedure() {
        IrisProcedure procedure = new IrisProcedure();
        procedure.setSchema(this.schema());
        return procedure;
    }

    @Override
    public DBSequence newSequence() {
        IrisSequence sequence = new IrisSequence();
        sequence.setSchema(this.schema());
        return sequence;
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellIrisClient, ?> newTableNode(DBTable table) {
        return new ShellIrisTableTreeItem((IrisTable) table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellIrisClient, ?> newViewNode(DBView view) {
        return new ShellIrisViewTreeItem((IrisView) view, this.getTreeView());
    }

    @Override
    public DBTable newTable() {
        IrisTable table = new IrisTable();
        table.setDbName(this.dbName());
        table.setSchema(this.schema());
        return table;
    }

    @Override
    public DBView newView() {
        IrisView view = new IrisView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public DBIndex newIndex() {
        return new IrisIndex();
    }

    @Override
    public DBTrigger newTrigger() {
        return new IrisTrigger();
    }

    @Override
    public boolean supportsSequenceOrder() {
        return false;
    }

    @Override
    public void applySequenceDefaults(DBSequence sequence) {
        sequence.setMinVal(BigInteger.ONE);
        sequence.setCurrentVal(BigInteger.ONE);
        sequence.setIncrementBy(BigInteger.ONE);
    }

}
