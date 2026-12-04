package cn.oyzh.easyshell.trees.sqlserver.schema;
import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.fx.db.DBIndexs;
import cn.oyzh.fx.db.DBTriggers;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.fx.db.param.ShellRecordDeleteParam;
import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.ShellColumnSelectParam;
import cn.oyzh.fx.db.param.ShellRecordSelectParam;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.event.sqlserver.ShellSqlServerEventUtil;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerExecuteResult;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerExplainResult;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.check.SqlServerCheck;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.foreignKey.SqlServerForeignKey;
import cn.oyzh.easyshell.sqlserver.function.SqlServerAlertFunctionParam;
import cn.oyzh.easyshell.sqlserver.function.SqlServerCreateFunctionParam;
import cn.oyzh.easyshell.sqlserver.function.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.index.SqlServerIndex;
import cn.oyzh.easyshell.sqlserver.procedure.SqlServerAlertProcedureParam;
import cn.oyzh.easyshell.sqlserver.procedure.SqlServerCreateProcedureParam;
import cn.oyzh.easyshell.sqlserver.procedure.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.record.SqlServerRecordPrimaryKey;
import cn.oyzh.easyshell.sqlserver.schema.SqlServerSchema;
import cn.oyzh.easyshell.sqlserver.sequence.SqlServerAlertSequenceParam;
import cn.oyzh.easyshell.sqlserver.sequence.SqlServerCreateSequenceParam;
import cn.oyzh.easyshell.sqlserver.sequence.SqlServerSequence;
import cn.oyzh.easyshell.sqlserver.table.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.trigger.SqlServerTrigger;
import cn.oyzh.easyshell.sqlserver.type.SqlServerTypeDefinition;
import cn.oyzh.easyshell.sqlserver.view.SqlServerAlertViewParam;
import cn.oyzh.easyshell.sqlserver.view.SqlServerCreateViewParam;
import cn.oyzh.easyshell.sqlserver.view.SqlServerView;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.index.ShellIndexTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.function.ShellSqlServerFunctionTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.function.ShellSqlServerFunctionsTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.procedure.ShellSqlServerProcedureTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.procedure.ShellSqlServerProceduresTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.query.ShellSqlServerQueriesTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.database.ShellSqlServerDatabaseTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.sequence.ShellSqlServerSequencesTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.table.ShellSqlServerTableTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.table.ShellSqlServerTablesTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.terminal.ShellSqlServerTerminalTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.view.ShellSqlServerViewTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.view.ShellSqlServerViewsTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.trees.type.ShellTypesTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerViewFactory;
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
 * SqlServer数据库树模式节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellSqlServerSchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, SqlServerSchema, ShellSqlServerClient, ShellSqlServerDatabaseTreeItem> implements ShellTypeTarget {

    /**
     * 构造SqlServer数据库树模式节点
     *
     * @param schema   模式
     * @param treeView 树视图
     */
    public ShellSqlServerSchemaTreeItem(SqlServerSchema schema, RichTreeView treeView) {
        super(treeView, schema);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellSqlServerTablesTreeItem(this.getTreeView()));
        items.add(new ShellSqlServerViewsTreeItem(this.getTreeView()));
        items.add(new ShellIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellTypesTreeItem(this.getTreeView(), this));
        items.add(new ShellSqlServerFunctionsTreeItem(this.getTreeView()));
        items.add(new ShellSqlServerProceduresTreeItem(this.getTreeView()));
        items.add(new ShellSqlServerSequencesTreeItem(this.getTreeView()));
        items.add(new ShellSqlServerQueriesTreeItem(this.getTreeView()));
        items.add(new ShellSqlServerTerminalTreeItem(this.getTreeView()));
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
        ShellSqlServerEventUtil.schemaDropped(this);
    }

    @Override
    protected void onClosed() {
        ShellSqlServerEventUtil.schemaClosed(this);
    }

    @Override
    public void editDB() {
        ShellSqlServerViewFactory.updateSchema(this.value(), this.parent());
    }

    @Override
    protected void dump() {
        ShellSqlServerViewFactory.dumpData(this.client(), SqlServerDataAdapter.scopeName(this.databaseName(), this.schema()), null, 1);
    }

    @Override
    protected void runSqlFile() {
        ShellSqlServerViewFactory.runSqlFile(this.client(), SqlServerDataAdapter.scopeName(this.databaseName(), this.schema()));
    }

    @Override
    protected void transportData() {
        ShellSqlServerViewFactory.transportData(this.info(), SqlServerDataAdapter.scopeName(this.databaseName(), this.schema()));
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
     * 获取所属数据库名称
     * <p>
     * 模式节点自身的作用域名称仍是模式名称（{@link #schema()}），
     * 所属数据库通过父节点获取，单独以本方法暴露，避免与作用域名混淆。
     *
     * @return 数据库名称
     */
    public String databaseName() {
        return this.parent() == null ? null : this.parent().dbName();
    }

    @Override
    public String scopeDatabase() {
        return this.databaseName();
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
    public ShellSqlServerTablesTreeItem getTableTypeChild() {
        return this.child(ShellSqlServerTablesTreeItem.class);
    }

    /**
     * 获取表节点列表
     *
     * @return 表节点列表
     */
    public List<ShellSqlServerTableTreeItem> getTableChild() {
        List<ShellSqlServerTableTreeItem> list = new ArrayList<>();
        ShellSqlServerTablesTreeItem typeChild = this.getTableTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellSqlServerTableTreeItem treeItem) {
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
    public ShellSqlServerViewsTreeItem getViewTypeChild() {
        return this.child(ShellSqlServerViewsTreeItem.class);
    }

    /**
     * 获取视图节点列表
     *
     * @return 视图节点列表
     */
    public List<ShellSqlServerViewTreeItem> getViewChild() {
        List<ShellSqlServerViewTreeItem> list = new ArrayList<>();
        ShellSqlServerViewsTreeItem typeChild = this.getViewTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellSqlServerViewTreeItem treeItem) {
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
    public ShellSqlServerFunctionsTreeItem getFunctionTypeChild() {
        return this.child(ShellSqlServerFunctionsTreeItem.class);
    }

    /**
     * 获取函数节点列表
     *
     * @return 函数节点列表
     */
    public List<ShellSqlServerFunctionTreeItem> getFunctionChild() {
        List<ShellSqlServerFunctionTreeItem> list = new ArrayList<>();
        ShellSqlServerFunctionsTreeItem typeChild = this.getFunctionTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellSqlServerFunctionTreeItem treeItem) {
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
    public ShellSqlServerProceduresTreeItem getProcedureTypeChild() {
        return this.child(ShellSqlServerProceduresTreeItem.class);
    }

    /**
     * 获取过程节点列表
     *
     * @return 过程节点列表
     */
    public List<ShellSqlServerProcedureTreeItem> getProcedureChild() {
        List<ShellSqlServerProcedureTreeItem> list = new ArrayList<>();
        ShellSqlServerProceduresTreeItem typeChild = this.getProcedureTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellSqlServerProcedureTreeItem treeItem) {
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
    public ShellSqlServerSequencesTreeItem getSequenceTypeChild() {
        return this.child(ShellSqlServerSequencesTreeItem.class);
    }

    /**
     * 获取查询类型子节点
     *
     * @return 查询类型子节点
     */
    public ShellSqlServerQueriesTreeItem getQueryTypeChild() {
        return this.child(ShellSqlServerQueriesTreeItem.class);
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
    public void createTable(SqlServerTable table, DBColumns<SqlServerColumn> columns, DBIndexs<SqlServerIndex> indexes, DBForeignKeys<SqlServerForeignKey> foreignKeys, DBTriggers<SqlServerTrigger> triggers, DBChecks<SqlServerCheck> checks) {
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
    public ShellTableCreateParam<SqlServerTable, SqlServerColumn, SqlServerCheck, SqlServerIndex, SqlServerTrigger, SqlServerForeignKey> createTableParam(SqlServerTable table, DBColumns<SqlServerColumn> columns, DBIndexs<SqlServerIndex> indexes, DBForeignKeys<SqlServerForeignKey> foreignKeys, DBTriggers<SqlServerTrigger> triggers, DBChecks<SqlServerCheck> checks) {
        table.setDbName(this.databaseName());
        ShellTableCreateParam<SqlServerTable, SqlServerColumn, SqlServerCheck, SqlServerIndex, SqlServerTrigger, SqlServerForeignKey> param = new ShellTableCreateParam<>(table);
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
    public void alterTable(SqlServerTable table, DBColumns<SqlServerColumn> columns, DBIndexs<SqlServerIndex> indexes, DBForeignKeys<SqlServerForeignKey> foreignKeys, DBTriggers<SqlServerTrigger> triggers, DBChecks<SqlServerCheck> checks) {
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
    public ShellTableAlertParam<SqlServerTable, SqlServerColumn, SqlServerCheck, SqlServerIndex, SqlServerTrigger, SqlServerForeignKey> alterTableParam(SqlServerTable table, DBColumns<SqlServerColumn> columns, DBIndexs<SqlServerIndex> indexes, DBForeignKeys<SqlServerForeignKey> foreignKeys, DBTriggers<SqlServerTrigger> triggers, DBChecks<SqlServerCheck> checks) {
        table.setDbName(this.databaseName());
        ShellTableAlertParam<SqlServerTable, SqlServerColumn, SqlServerCheck, SqlServerIndex, SqlServerTrigger, SqlServerForeignKey> param = new ShellTableAlertParam<>(table);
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
        return this.client().selectePrimaryKeys(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 判断是否存在自增列
     *
     * @param tableName 表名称
     * @return 是否存在
     */
    public boolean existAutoIncrement(String tableName) {
        return this.client().existAutoIncrement(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 重命名表
     *
     * @param oldTableName 表名称
     * @param newTableName 新表名称
     */
    public void renameTable(String oldTableName, String newTableName) {
        this.client().renameTable(this.databaseName(), this.schema(), oldTableName, newTableName);
    }

    /**
     * 重命名视图
     *
     * @param oldViewName 视图名称
     * @param newViewName 新视图名称
     */
    public void renameView(String oldViewName, String newViewName) {
        this.client().renameView(this.databaseName(), this.schema(), oldViewName, newViewName);
    }

    /**
     * 重命名函数
     *
     * @param oldFunctionName 函数名称
     * @param newFunctionName 新函数名称
     */
    public void renameFunction(String oldFunctionName, String newFunctionName) {
        this.client().renameFunction(this.databaseName(), this.schema(), oldFunctionName, newFunctionName);
    }

    /**
     * 重命名过程
     *
     * @param oldProcedureName 过程名称
     * @param newProcedureName 新过程名称
     */
    public void renameProcedure(String oldProcedureName, String newProcedureName) {
        this.client().renameProcedure(this.databaseName(), this.schema(), oldProcedureName, newProcedureName);
    }

    /**
     * 清空表
     *
     * @param tableName 表名称
     */
    public void clearTable(String tableName) {
        this.client().clearTable(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 截断表
     *
     * @param tableName 表名称
     */
    public void truncateTable(String tableName) {
        this.client().truncateTable(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 删除表
     *
     * @param tableName 表名称
     */
    public void dropTable(String tableName) {
        this.client().dropTable(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 执行sql
     *
     * @param sql sql语句
     * @return 执行结果
     */
    public DBQueryResults<ShellSqlServerExecuteResult> executeSql(String sql) {
        return this.client().executeSql(this.databaseName(), this.schema(), sql);
    }

    /**
     * 执行单条sql
     *
     * @param sql sql语句
     * @return 执行结果
     */
    public ShellSqlServerExecuteResult executeSingleSql(String sql) {
        return this.client().executeSingleSql(this.databaseName(), this.schema(), sql);
    }

    /**
     * 解析sql
     *
     * @param sql sql语句
     * @return 解析结果
     */
    public DBQueryResults<ShellSqlServerExplainResult> explainSql(String sql) {
        return this.client().explainSql(this.databaseName(), this.schema(), sql);
    }

    /**
     * 创建函数
     *
     * @param function 函数对象
     */
    public void createFunction(SqlServerFunction function) {
        SqlServerCreateFunctionParam param = new SqlServerCreateFunctionParam(this.databaseName(), this.schema());
        param.setFunction(function);
        param.setDbName(this.databaseName());
        param.setSchema(this.schema());
        this.client().createFunction(param);
    }

    /**
     * 修改函数
     *
     * @param function 函数对象
     */
    public void alertFunction(SqlServerFunction function) {
        SqlServerAlertFunctionParam param = new SqlServerAlertFunctionParam(this.databaseName(), this.schema());
        param.setFunction(function);
        param.setDbName(this.databaseName());
        param.setSchema(this.schema());
        this.client().alertFunction(param);
    }

    /**
     * 删除函数
     *
     * @param function 函数对象
     */
    public void dropFunction(SqlServerFunction function) {
        this.client().dropFunction(function);
    }

    /**
     * 查询函数
     *
     * @param functionName 函数名称
     * @return 函数对象
     */
    public SqlServerFunction selectFunction(String functionName) {
        return this.client().selectFunction(this.databaseName(), this.schema(), functionName);
    }

    /**
     * 查询过程
     *
     * @param procedureName 过程名称
     * @return 过程对象
     */
    public SqlServerProcedure selectProcedure(String procedureName) {
        return this.client().selectProcedure(this.databaseName(), this.schema(), procedureName);
    }

    /**
     * 创建过程
     *
     * @param procedure 过程对象
     */
    public void createProcedure(SqlServerProcedure procedure) {
        SqlServerCreateProcedureParam param = new SqlServerCreateProcedureParam(this.databaseName(), this.schema());
        param.setDbName(this.databaseName());
        param.setSchema(this.schema());
        param.setProcedure(procedure);
        this.client().createProcedure(param);
    }

    /**
     * 修改过程
     *
     * @param procedure 过程对象
     */
    public void alertProcedure(SqlServerProcedure procedure) {
        SqlServerAlertProcedureParam param = new SqlServerAlertProcedureParam(this.databaseName(), this.schema());
        param.setDbName(this.databaseName());
        param.setSchema(this.schema());
        param.setProcedure(procedure);
        this.client().alertProcedure(param);
    }

    /**
     * 删除过程
     *
     * @param procedure 过程对象
     */
    public void dropProcedure(SqlServerProcedure procedure) {
        this.client().dropProcedure(procedure);
    }

    /**
     * 查询视图
     *
     * @param viewName 视图名称
     * @return 视图对象
     */
    public SqlServerView selectView(String viewName) {
        return this.client().selectView(this.databaseName(), this.schema(), viewName);
    }

    /**
     * 查询表
     *
     * @param tableName 表名称
     * @return 表对象
     */
    public SqlServerTable selectTable(String tableName) {
        return this.client().selectTable(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 创建视图
     *
     * @param view 视图对象
     */
    public void createView(SqlServerView view) {
        SqlServerCreateViewParam param = new SqlServerCreateViewParam(view);
        param.setView(view);
        param.setDbName(this.databaseName());
        param.setSchema(this.schema());
        this.client().createView(param);
    }

    /**
     * 修改视图
     *
     * @param view 视图对象
     */
    public void alertView(SqlServerView view) {
        SqlServerAlertViewParam param = new SqlServerAlertViewParam(view);
        param.setView(view);
        param.setDbName(this.databaseName());
        param.setSchema(this.schema());
        this.client().alertView(param);
    }

    /**
     * 删除视图
     *
     * @param view 视图对象
     */
    public void dropView(SqlServerView view) {
        this.client().dropView(view);
    }

    /**
     * 视图是否存在
     *
     * @param viewName 视图名称
     * @return 是否存在
     */
    public boolean existView(String viewName) {
        return this.client().existView(this.databaseName(), this.schema(), viewName);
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
    public List<SqlServerCheck> checks(String tableName) {
        return this.client().selectChecks(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 获取表触发器列表
     *
     * @param tableName 表名称
     * @return 表触发器列表
     */
    public List<SqlServerTrigger> triggers(String tableName) {
        return this.client().selectTriggers(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 获取表列列表
     *
     * @param tableName 表名称
     * @return 表列列表
     */
    public List<SqlServerColumn> columns(String tableName) {
        ShellColumnSelectParam param = new ShellColumnSelectParam(this.databaseName(), this.schema(), tableName);
        param.setDbName(this.databaseName());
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
    public List<SqlServerIndex> indexes(String tableName) {
        return this.client().indexes(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 获取表外键列表
     *
     * @param tableName 表名称
     * @return 表外键列表
     */
    public List<SqlServerForeignKey> foreignKeys(String tableName) {
        return this.client().selectForeignKeys(this.databaseName(), this.schema(), tableName);
    }

    /**
     * 查询单条记录
     *
     * @param param 查询记录参数
     * @return 记录
     */
    public SqlServerRecord selectRecord(ShellRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> param) {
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
        this.client().cloneTable(this.databaseName(), this.schema(), tableName, newTableName, includeRecord);
    }

    /**
     * 克隆视图
     *
     * @param viewName    视图名称
     * @param newViewName 新视图名称
     */
    public void cloneView(String viewName, String newViewName) {
        this.client().cloneView(this.databaseName(), this.schema(), viewName, newViewName);
    }

    /**
     * 克隆函数
     *
     * @param functionName    函数名称
     * @param newFunctionName 新函数名称
     */
    public void cloneFunction(String functionName, String newFunctionName) {
        this.client().cloneFunction(this.databaseName(), this.schema(), functionName, newFunctionName);
    }

    /**
     * 克隆过程
     *
     * @param procedureName    过程名称
     * @param newProcedureName 新过程名称
     */
    public void cloneProcedure(String procedureName, String newProcedureName) {
        this.client().cloneProcedure(this.databaseName(), this.schema(), procedureName, newProcedureName);
    }

    /**
     * 克隆序列
     *
     * @param sequenceName    序列名称
     * @param newSequenceName 新序列名称
     */
    public void cloneSequence(String sequenceName, String newSequenceName) {
        this.client().cloneSequence(this.databaseName(), this.schema(), sequenceName, newSequenceName);
    }

    /**
     * 查询序列
     *
     * @param sequenceName 序列名称
     * @return 序列对象
     */
    public SqlServerSequence selectSequence(String sequenceName) {
        return this.client().selectSequence(this.databaseName(), this.schema(), sequenceName);
    }

    /**
     * 删除序列
     *
     * @param sequence 序列对象
     */
    public void dropSequence(SqlServerSequence sequence) {
        this.client().dropSequence(sequence);
    }

    /**
     * 重命名序列
     *
     * @param oldSequenceName 原序列名称
     * @param newSequenceName 新序列名称
     */
    public void renameSequence(String oldSequenceName, String newSequenceName) {
        this.client().renameSequence(this.databaseName(), this.schema(), oldSequenceName, newSequenceName);
    }

    /**
     * 创建序列
     *
     * @param sequence 序列对象
     */
    public void createSequence(SqlServerSequence sequence) {
        SqlServerCreateSequenceParam param = new SqlServerCreateSequenceParam(this.databaseName(), this.schema());
        param.setSequence(sequence);
        param.setDbName(this.databaseName());
        param.setSchema(this.schema());
        this.client().createSequence(param);
    }

    /**
     * 修改序列
     *
     * @param sequence 序列对象
     */
    public void alertSequence(SqlServerSequence sequence) {
        SqlServerAlertSequenceParam param = new SqlServerAlertSequenceParam(this.databaseName(), this.schema());
        param.setSequence(sequence);
        param.setDbName(this.databaseName());
        param.setSchema(this.schema());
        this.client().alertSequence(param);
    }

    @Override
    public DBIndex newIndex() {
        return new SqlServerIndex();
    }

    @Override
    public void dropIndex(String indexName, String tableName) {
        this.client().dropIndex(this.databaseName(), this.schema(), indexName, tableName);
    }

    @Override
    public DBTrigger newTrigger() {
        return new SqlServerTrigger();
    }

    @Override
    public DBTypeDefinition newType() {
        return new SqlServerTypeDefinition();
    }

    // ===== 类型能力 =====

    @Override
    public String typeScope() {
        return this.scopeName();
    }

    @Override
    public List<? extends DBTypeDefinition> selectTypes() {
        return this.client().selectTypes(this.databaseName(), this.typeScope());
    }

    @Override
    public String selectTypeDefinition(String typeName) {
        return this.client().selectTypeDefinition(this.databaseName(), this.typeScope(), typeName);
    }

    @Override
    public void executeTypeSql(List<String> sqlList) {
        this.client().executeTypeSql(this.databaseName(), this.typeScope(), sqlList);
    }

    @Override
    public boolean existType(String typeName) {
        return this.client().existType(this.databaseName(), this.typeScope(), typeName);
    }

    @Override
    public void dropType(String typeName, String objectType) {
        this.client().dropType(this.databaseName(), this.typeScope(), typeName, objectType);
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
