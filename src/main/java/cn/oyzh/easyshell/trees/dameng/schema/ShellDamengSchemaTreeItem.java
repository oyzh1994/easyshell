package cn.oyzh.easyshell.trees.dameng.schema;
import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.fx.db.DBIndexs;
import cn.oyzh.fx.db.DBTriggers;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.fx.db.param.ShellRecordDeleteParam;
import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.check.DamengCheck;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.dameng.foreignKey.DamengForeignKey;
import cn.oyzh.easyshell.dameng.function.DamengAlertFunctionParam;
import cn.oyzh.easyshell.dameng.function.DamengCreateFunctionParam;
import cn.oyzh.easyshell.dameng.function.DamengFunction;
import cn.oyzh.easyshell.dameng.index.DamengIndex;
import cn.oyzh.easyshell.dameng.procedure.DamengAlertProcedureParam;
import cn.oyzh.easyshell.dameng.procedure.DamengCreateProcedureParam;
import cn.oyzh.easyshell.dameng.procedure.DamengProcedure;
import cn.oyzh.easyshell.dameng.record.DamengRecord;
import cn.oyzh.easyshell.dameng.record.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.dameng.schema.DamengSchema;
import cn.oyzh.easyshell.dameng.sequence.DamengAlertSequenceParam;
import cn.oyzh.easyshell.dameng.sequence.DamengCreateSequenceParam;
import cn.oyzh.easyshell.dameng.sequence.DamengSequence;
import cn.oyzh.easyshell.dameng.table.DamengTable;
import cn.oyzh.easyshell.dameng.trigger.DamengTrigger;
import cn.oyzh.easyshell.dameng.type.DamengTypeDefinition;
import cn.oyzh.easyshell.dameng.view.DamengAlertViewParam;
import cn.oyzh.easyshell.dameng.view.DamengCreateViewParam;
import cn.oyzh.easyshell.dameng.view.DamengView;
import cn.oyzh.fx.db.param.ShellColumnSelectParam;
import cn.oyzh.fx.db.param.ShellRecordSelectParam;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.event.dameng.ShellDamengEventUtil;
import cn.oyzh.easyshell.query.dameng.ShellDamengExecuteResult;
import cn.oyzh.easyshell.query.dameng.ShellDamengExplainResult;
import cn.oyzh.easyshell.trees.dameng.function.ShellDamengFunctionTreeItem;
import cn.oyzh.easyshell.trees.dameng.function.ShellDamengFunctionsTreeItem;
import cn.oyzh.easyshell.trees.dameng.procedure.ShellDamengProcedureTreeItem;
import cn.oyzh.easyshell.trees.dameng.procedure.ShellDamengProceduresTreeItem;
import cn.oyzh.easyshell.trees.dameng.query.ShellDamengQueriesTreeItem;
import cn.oyzh.easyshell.trees.dameng.root.ShellDamengRootTreeItem;
import cn.oyzh.easyshell.trees.dameng.sequence.ShellDamengSequencesTreeItem;
import cn.oyzh.easyshell.trees.dameng.table.ShellDamengTableTreeItem;
import cn.oyzh.easyshell.trees.dameng.table.ShellDamengTablesTreeItem;
import cn.oyzh.easyshell.trees.dameng.terminal.ShellDamengTerminalTreeItem;
import cn.oyzh.easyshell.trees.dameng.view.ShellDamengViewTreeItem;
import cn.oyzh.easyshell.trees.dameng.view.ShellDamengViewsTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.index.ShellIndexTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.trees.type.ShellTypesTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.dameng.ShellDamengViewFactory;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBTypeDefinition;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Dameng数据库树模式节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDamengSchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, DamengSchema, ShellDamengClient, ShellDamengRootTreeItem> implements ShellTypeTarget {

    /**
     * 构造Dameng数据库树模式节点
     *
     * @param schema   模式
     * @param treeView 树视图
     */
    public ShellDamengSchemaTreeItem(DamengSchema schema, RichTreeView treeView) {
        super(treeView, schema);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDamengTablesTreeItem(this.getTreeView()));
        items.add(new ShellDamengViewsTreeItem(this.getTreeView()));
        items.add(new ShellIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellTypesTreeItem(this.getTreeView(), this));
        items.add(new ShellDamengFunctionsTreeItem(this.getTreeView()));
        items.add(new ShellDamengProceduresTreeItem(this.getTreeView()));
        items.add(new ShellDamengSequencesTreeItem(this.getTreeView()));
        items.add(new ShellDamengQueriesTreeItem(this.getTreeView()));
        items.add(new ShellDamengTerminalTreeItem(this.getTreeView()));
        return items;
    }

//    @Override
//    protected String confirmDeleteMessage() {
//        return ShellI18nHelper.confirmDeleteSchema(this.schema());
//    }

    @Override
    protected boolean dropScope() {
        return this.parent().dropSchema(this.schema());
    }

    @Override
    protected void onDropped() {
        ShellDamengEventUtil.schemaDropped(this);
    }

    @Override
    protected void onClosed() {
        ShellDamengEventUtil.schemaClosed(this);
    }

    @Override
    public void editDB() {
        ShellDamengViewFactory.updateSchema(this.value(), this.parent());
    }

    @Override
    protected void dump() {
        ShellDamengViewFactory.dumpData(this.client(), this.schema(), null, 1);
    }

    @Override
    protected void runSqlFile() {
        ShellDamengViewFactory.runSqlFile(this.client(), this.schema());
    }

    @Override
    protected void transportData() {
        ShellDamengViewFactory.transportData(this.info(), this.schema());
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
     * 获取用户名
     *
     * @return 用户名
     */
    public String userName() {
        return this.info().getUser();
    }

    /**
     * 获取表类型子节点
     *
     * @return 表类型子节点
     */
    public ShellDamengTablesTreeItem getTableTypeChild() {
        return this.child(ShellDamengTablesTreeItem.class);
    }

    /**
     * 获取表节点列表
     *
     * @return 表节点列表
     */
    public List<ShellDamengTableTreeItem> getTableChild() {
        List<ShellDamengTableTreeItem> list = new ArrayList<>();
        ShellDamengTablesTreeItem typeChild = this.getTableTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDamengTableTreeItem treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    /**
     * 获取视图类型子节点
     *
     * @return 视图类型子节点
     */
    public ShellDamengViewsTreeItem getViewTypeChild() {
        return this.child(ShellDamengViewsTreeItem.class);
    }

    /**
     * 获取视图节点列表
     *
     * @return 视图节点列表
     */
    public List<ShellDamengViewTreeItem> getViewChild() {
        List<ShellDamengViewTreeItem> list = new ArrayList<>();
        ShellDamengViewsTreeItem typeChild = this.getViewTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDamengViewTreeItem treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    /**
     * 获取索引节点列表
     *
     * @return 索引节点列表
     */
    public List<ShellIndexTreeItem> getIndexChild() {
        List<ShellIndexTreeItem> list = new ArrayList<>();
        ShellIndexesTreeItem typeChild = this.getIndexTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellIndexTreeItem treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    /**
     * 获取函数类型子节点
     *
     * @return 函数类型子节点
     */
    public ShellDamengFunctionsTreeItem getFunctionTypeChild() {
        return this.child(ShellDamengFunctionsTreeItem.class);
    }

    /**
     * 获取函数节点列表
     *
     * @return 函数节点列表
     */
    public List<ShellDamengFunctionTreeItem> getFunctionChild() {
        List<ShellDamengFunctionTreeItem> list = new ArrayList<>();
        ShellDamengFunctionsTreeItem typeChild = this.getFunctionTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDamengFunctionTreeItem treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    /**
     * 获取过程类型子节点
     *
     * @return 过程类型子节点
     */
    public ShellDamengProceduresTreeItem getProcedureTypeChild() {
        return this.child(ShellDamengProceduresTreeItem.class);
    }

    /**
     * 获取过程节点列表
     *
     * @return 过程节点列表
     */
    public List<ShellDamengProcedureTreeItem> getProcedureChild() {
        List<ShellDamengProcedureTreeItem> list = new ArrayList<>();
        ShellDamengProceduresTreeItem typeChild = this.getProcedureTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDamengProcedureTreeItem treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    /**
     * 获取序列类型子节点
     *
     * @return 序列类型子节点
     */
    public ShellDamengSequencesTreeItem getSequenceTypeChild() {
        return this.child(ShellDamengSequencesTreeItem.class);
    }

    /**
     * 获取查询类型子节点
     *
     * @return 查询类型子节点
     */
    public ShellDamengQueriesTreeItem getQueryTypeChild() {
        return this.child(ShellDamengQueriesTreeItem.class);
    }

    // ===== 表操作 =====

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
    public void createTable(DamengTable table, DBColumns<DamengColumn> columns, DBIndexs<DamengIndex> indexes, DBForeignKeys<DamengForeignKey> foreignKeys, DBTriggers<DamengTrigger> triggers, DBChecks<DamengCheck> checks) {
        this.client().createTable(this.createTableParam(table, columns, indexes, foreignKeys, triggers, checks));
    }

    /**
     * 创建表
     *
     * @param param 创建表参数
     */
    public void createTable(ShellTableCreateParam<?, ?, ?, ?, ?, ?> param) {
        this.client().createTable(param);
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
    public ShellTableCreateParam<DamengTable, DamengColumn, DamengCheck, DamengIndex, DamengTrigger, DamengForeignKey> createTableParam(DamengTable table, DBColumns<DamengColumn> columns, DBIndexs<DamengIndex> indexes, DBForeignKeys<DamengForeignKey> foreignKeys, DBTriggers<DamengTrigger> triggers, DBChecks<DamengCheck> checks) {
        ShellTableCreateParam<DamengTable, DamengColumn, DamengCheck, DamengIndex, DamengTrigger, DamengForeignKey> param = new ShellTableCreateParam<>(table);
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
    public void alterTable(DamengTable table, DBColumns<DamengColumn> columns, DBIndexs<DamengIndex> indexes, DBForeignKeys<DamengForeignKey> foreignKeys, DBTriggers<DamengTrigger> triggers, DBChecks<DamengCheck> checks) {
        this.client().alertTable(this.alterTableParam(table, columns, indexes, foreignKeys, triggers, checks));
    }

    /**
     * 修改表
     *
     * @param param 修改表参数
     */
    public void alterTable(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        this.client().alertTable(param);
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
    public ShellTableAlertParam<DamengTable, DamengColumn, DamengCheck, DamengIndex, DamengTrigger, DamengForeignKey> alterTableParam(DamengTable table, DBColumns<DamengColumn> columns, DBIndexs<DamengIndex> indexes, DBForeignKeys<DamengForeignKey> foreignKeys, DBTriggers<DamengTrigger> triggers, DBChecks<DamengCheck> checks) {
        ShellTableAlertParam<DamengTable, DamengColumn, DamengCheck, DamengIndex, DamengTrigger, DamengForeignKey> param = new ShellTableAlertParam<>(table);
        param.setTable(table);
        param.setChecks(checks);
        param.setColumns(columns);
        param.setIndexes(indexes);
        param.setTriggers(triggers);
        param.setForeignKeys(foreignKeys);
        param.setPrimaryKeys(this.selectePrimaryKeys(table.getName()));
        param.setExistAutoIncrement(this.existAutoIncrement(table.getName()));
        return param;
    }

    /**
     * 查询主键列
     *
     * @param tableName 表名称
     * @return 主键列
     */
    public List<String> selectePrimaryKeys(String tableName) {
        return this.client().selectePrimaryKeys(this.schema(), tableName);
    }

    /**
     * 判断是否存在自增列
     *
     * @param tableName 表名称
     * @return 是否存在
     */
    public boolean existAutoIncrement(String tableName) {
        return this.client().existAutoIncrement(this.schema(), tableName);
    }

    /**
     * 重命名表
     *
     * @param oldTableName 表名称
     * @param newTableName 新表名称
     */
    public void renameTable(String oldTableName, String newTableName) {
        this.client().renameTable(this.scopeDatabase(), this.schema(), oldTableName, newTableName);
    }

    /**
     * 重命名视图
     *
     * @param oldViewName 视图名称
     * @param newViewName 新视图名称
     */
    public void renameView(String oldViewName, String newViewName) {
        this.client().renameView(this.schema(), oldViewName, newViewName);
    }

    /**
     * 重命名函数
     *
     * @param oldFunctionName 函数名称
     * @param newFunctionName 新函数名称
     */
    public void renameFunction(String oldFunctionName, String newFunctionName) {
        this.client().renameFunction(this.schema(), oldFunctionName, newFunctionName);
    }

    /**
     * 重命名过程
     *
     * @param oldProcedureName 过程名称
     * @param newProcedureName 新过程名称
     */
    public void renameProcedure(String oldProcedureName, String newProcedureName) {
        this.client().renameProcedure(this.schema(), oldProcedureName, newProcedureName);
    }

    /**
     * 清空表
     *
     * @param tableName 表名称
     */
    public void clearTable(String tableName) {
        this.client().clearTable(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 截断表
     *
     * @param tableName 表名称
     */
    public void truncateTable(String tableName) {
        this.client().truncateTable(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 删除表
     *
     * @param tableName 表名称
     */
    public void dropTable(String tableName) {
        this.client().dropTable(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 执行sql
     *
     * @param sql sql语句
     * @return 执行结果
     */
    public DBQueryResults<ShellDamengExecuteResult> executeSql(String sql) {
        return (DBQueryResults<ShellDamengExecuteResult>) this.client().executeSql(null, this.schema(), sql);
    }

    /**
     * 执行单条sql
     *
     * @param sql sql语句
     * @return 执行结果
     */
    public ShellDamengExecuteResult executeSingleSql(String sql) {
        return this.client().executeSingleSql(this.schema(), sql);
    }

    /**
     * 解析sql
     *
     * @param sql sql语句
     * @return 解析结果
     */
    public DBQueryResults<ShellDamengExplainResult> explainSql(String sql) {
        return this.client().explainSql(this.schema(), sql);
    }

    /**
     * 创建函数
     *
     * @param function 函数对象
     */
    public void createFunction(DamengFunction function) {
        DamengCreateFunctionParam param = new DamengCreateFunctionParam(null, this.schema());
        param.setFunction(function);
        param.setSchema(this.schema());
        this.client().createFunction(param);
    }

    /**
     * 修改函数
     *
     * @param function 函数对象
     */
    public void alertFunction(DamengFunction function) {
        DamengAlertFunctionParam param = new DamengAlertFunctionParam(null, this.schema());
        param.setFunction(function);
        param.setSchema(this.schema());
        this.client().alertFunction(param);
    }

    /**
     * 删除函数
     *
     * @param function 函数对象
     */
    public void dropFunction(DamengFunction function) {
        this.client().dropFunction(function);
    }

    /**
     * 查询函数
     *
     * @param functionName 函数名称
     * @return 函数对象
     */
    public DamengFunction selectFunction(String functionName) {
        return this.client().selectFunction(this.scopeDatabase(), this.schema(), functionName);
    }

    /**
     * 查询过程
     *
     * @param procedureName 过程名称
     * @return 过程对象
     */
    public DamengProcedure selectProcedure(String procedureName) {
        return this.client().selectProcedure(this.scopeDatabase(), this.schema(), procedureName);
    }

    /**
     * 创建过程
     *
     * @param procedure 过程对象
     */
    public void createProcedure(DamengProcedure procedure) {
        DamengCreateProcedureParam param = new DamengCreateProcedureParam(null, this.schema());
        param.setSchema(this.schema());
        param.setProcedure(procedure);
        this.client().createProcedure(param);
    }

    /**
     * 修改过程
     *
     * @param procedure 过程对象
     */
    public void alertProcedure(DamengProcedure procedure) {
        DamengAlertProcedureParam param = new DamengAlertProcedureParam(null, this.schema());
        param.setSchema(this.schema());
        param.setProcedure(procedure);
        this.client().alertProcedure(param);
    }

    /**
     * 删除过程
     *
     * @param procedure 过程对象
     */
    public void dropProcedure(DamengProcedure procedure) {
        this.client().dropProcedure(procedure);
    }

    /**
     * 查询视图
     *
     * @param viewName 视图名称
     * @return 视图对象
     */
    public DamengView selectView(String viewName) {
        return this.client().selectView(this.scopeDatabase(), this.schema(), viewName);
    }

    /**
     * 查询表
     *
     * @param tableName 表名称
     * @return 表对象
     */
    public DamengTable selectTable(String tableName) {
        return this.client().selectTable(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 创建视图
     *
     * @param view 视图对象
     */
    public void createView(DamengView view) {
        DamengCreateViewParam param = new DamengCreateViewParam(view);
        param.setView(view);
        param.setSchema(this.schema());
        this.client().createView(param);
    }

    /**
     * 修改视图
     *
     * @param view 视图对象
     */
    public void alertView(DamengView view) {
        DamengAlertViewParam param = new DamengAlertViewParam(view);
        param.setView(view);
        param.setSchema(this.schema());
        this.client().alertView(param);
    }

    /**
     * 删除视图
     *
     * @param view 视图对象
     */
    public void dropView(DamengView view) {
        this.client().dropView(view);
    }

    /**
     * 视图是否存在
     *
     * @param viewName 视图名称
     * @return 是否存在
     */
    public boolean existView(String viewName) {
        return this.client().existView(this.schema(), null, viewName);
    }

    /**
     * 是否支持检查约束特性
     *
     * @return 是否支持
     */
    public boolean isSupportCheckFeature() {
        return this.client().isSupportCheckFeature();
    }

    /**
     * 删除记录
     *
     * @param param 删除记录参数
     * @return 受影响行数
     */
    public long deleteRecord(ShellRecordDeleteParam<?> param) {
        return this.client().deleteRecord(param);
    }

    /**
     * 获取表检查约束列表
     *
     * @param tableName 表名称
     * @return 表检查约束列表
     */
    public List<DamengCheck> checks(String tableName) {
        return this.client().selectChecks(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 获取表触发器列表
     *
     * @param tableName 表名称
     * @return 表触发器列表
     */
    public List<DamengTrigger> triggers(String tableName) {
        return this.client().selectTriggers(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 获取表列列表
     *
     * @param tableName 表名称
     * @return 表列列表
     */
    public List<DamengColumn> columns(String tableName) {
        ShellColumnSelectParam param = new ShellColumnSelectParam(null, this.schema(), tableName);
        param.setSchema(this.schema());
        param.setTableName(tableName);
        return this.client().selectColumns(param);
    }

    /**
     * 获取表索引列表
     *
     * @param tableName 表名称
     * @return 表索引列表
     */
    public List<DamengIndex> indexes(String tableName) {
        return this.client().selectIndexes(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 获取表外键列表
     *
     * @param tableName 表名称
     * @return 表外键列表
     */
    public List<DamengForeignKey> foreignKeys(String tableName) {
        return this.client().selectForeignKeys(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 查询单条记录
     *
     * @param param 查询记录参数
     * @return 记录
     */
    public DamengRecord selectRecord(ShellRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> param) {
        return this.client().selectRecord(param);
    }

    /**
     * 克隆表
     *
     * @param tableName     表名称
     * @param newTableName  新表名称
     * @param includeRecord 是否包含数据
     */
    public void cloneTable(String tableName, String newTableName, boolean includeRecord) {
        this.client().cloneTable(this.schema(), tableName, newTableName, includeRecord);
    }

    /**
     * 克隆视图
     *
     * @param viewName    视图名称
     * @param newViewName 新视图名称
     */
    public void cloneView(String viewName, String newViewName) {
        this.client().cloneView(this.schema(), viewName, newViewName);
    }

    /**
     * 克隆函数
     *
     * @param functionName    函数名称
     * @param newFunctionName 新函数名称
     */
    public void cloneFunction(String functionName, String newFunctionName) {
        this.client().cloneFunction(this.schema(), functionName, newFunctionName);
    }

    /**
     * 克隆过程
     *
     * @param procedureName    过程名称
     * @param newProcedureName 新过程名称
     */
    public void cloneProcedure(String procedureName, String newProcedureName) {
        this.client().cloneProcedure(this.schema(), procedureName, newProcedureName);
    }

    /**
     * 克隆序列
     *
     * @param sequenceName    序列名称
     * @param newSequenceName 新序列名称
     */
    public void cloneSequence(String sequenceName, String newSequenceName) {
        this.client().cloneSequence(this.scopeDatabase(), this.schema(), sequenceName, newSequenceName);
    }

    /**
     * 查询序列
     *
     * @param sequenceName 序列名称
     * @return 序列对象
     */
    public DamengSequence selectSequence(String sequenceName) {
        return this.client().selectSequence(this.schema(), sequenceName);
    }

    /**
     * 删除序列
     *
     * @param sequence 序列对象
     */
    public void dropSequence(DamengSequence sequence) {
        this.client().dropSequence(sequence);
    }

    /**
     * 重命名序列
     *
     * @param oldSequenceName 原序列名称
     * @param newSequenceName 新序列名称
     */
    public void renameSequence(String oldSequenceName, String newSequenceName) {
        this.client().renameSequence(this.schema(), oldSequenceName, newSequenceName);
    }

    /**
     * 创建序列
     *
     * @param sequence 序列对象
     */
    public void createSequence(DamengSequence sequence) {
        DamengCreateSequenceParam param = new DamengCreateSequenceParam(null, this.schema());
        param.setSequence(sequence);
        param.setSchema(this.schema());
        this.client().createSequence(param);
    }

    /**
     * 修改序列
     *
     * @param sequence 序列对象
     */
    public void alertSequence(DamengSequence sequence) {
        DamengAlertSequenceParam param = new DamengAlertSequenceParam(null, this.schema());
        param.setSequence(sequence);
        param.setSchema(this.schema());
        this.client().alertSequence(param);
    }

    @Override
    public DBIndex newIndex() {
        return new DamengIndex();
    }

    @Override
    public void dropIndex(String indexName, String tableName) {
        this.client().dropIndex(null, this.schema(), indexName);
    }

    @Override
    public DBTrigger newTrigger() {
        return new DamengTrigger();
    }

    @Override
    public DBTypeDefinition newType() {
        return new DamengTypeDefinition();
    }

    // ===== 类型能力 =====

    @Override
    public String typeScope() {
        return this.scopeName();
    }

    @Override
    public List<? extends DBTypeDefinition> selectTypes() {
        return this.client().selectTypes(this.scopeDatabase(), this.typeScope());
    }

    @Override
    public String selectTypeDefinition(String typeName) {
        return this.client().selectTypeDefinition(this.scopeDatabase(), this.typeScope(), typeName);
    }

    @Override
    public void executeTypeSql(List<String> sqlList) {
        this.client().executeTypeSql(this.scopeDatabase(), this.typeScope(), sqlList);
    }

    @Override
    public boolean existType(String typeName) {
        return this.client().existType(this.scopeDatabase(), this.typeScope(), typeName);
    }

    @Override
    public void dropType(String typeName, String objectType) {
        this.client().dropType(this.scopeDatabase(), this.typeScope(), typeName, objectType);
    }

    @Override
    public void reloadTypes() {
        ShellTypesTreeItem typeChild = this.getTypeListChild();
        if (typeChild == null) {
            return;
        }
        if (typeChild.isLoaded()) {
            typeChild.reloadChild();
        } else {
            typeChild.refresh();
        }
    }

    /**
     * 获取类型（自定义类型）子节点
     *
     * @return 类型子节点
     */
    public ShellTypesTreeItem getTypeListChild() {
        return this.child(ShellTypesTreeItem.class);
    }
}
