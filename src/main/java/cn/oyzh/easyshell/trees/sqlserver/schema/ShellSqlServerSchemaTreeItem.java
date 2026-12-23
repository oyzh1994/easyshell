package cn.oyzh.easyshell.trees.sqlserver.schema;
import cn.oyzh.easyshell.sqlserver.generator.sequence.SqlServerSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.sqlserver.generator.sequence.SqlServerSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import java.math.BigInteger;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTriggers;

import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
//import cn.oyzh.easyshell.event.sqlserver.ShellSqlServerEventUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerCheck;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerForeignKey;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.object.SqlServerIndex;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecord;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordPrimaryKey;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSchema;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTrigger;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTypeDefinition;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.database.ShellSqlServerDatabaseTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.table.ShellSqlServerTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.terminal.ShellSqlServerTerminalTreeItem;
import cn.oyzh.easyshell.trees.sqlserver.view.ShellSqlServerViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerViewFactory;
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
 * SqlServer数据库树模式节点
 *
 * @author oyzh
 * @since 2026-09-02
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
        items.add(new ShellDBTablesTreeItem<ShellSqlServerClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellSqlServerClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTypesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionsTreeItem<ShellSqlServerClient>(this.getTreeView()));
        items.add(new ShellDBProceduresTreeItem<ShellSqlServerClient>(this.getTreeView()));
        items.add(new ShellDBSequencesTreeItem<ShellSqlServerClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellSqlServerClient>(this.getTreeView()));
        items.add(new ShellSqlServerTerminalTreeItem(this.getTreeView()));
        return items;
    }

//    @Override
//    protected String confirmDeleteMessage() {
//        return ShellI18nHelper.confirmDeleteSchema(this.schema());
//    }

    // 旧实现：只是 parent().dropSchema(...) 的一层转发，已由 ShellDBTreeItem#dropScope()
    // 的模板方法统一（按维度删模式或删库），原文注释保留待清理
//    @Override
//    protected boolean dropScope() {
//        return this.parent().dropSchema(this.schema());
//    }

    // 旧实现：与基类默认实现完全一致（只发模式事件），已由 ShellDBSchemaTreeItem#onClosed()/onDropped() 提供，原文注释保留待清理
//    @Override
//    protected void onDropped() {
//        ShellSqlServerEventUtil.schemaDropped(this);
//    }

//    @Override
//    protected void onClosed() {
//        ShellSqlServerEventUtil.schemaClosed(this);
//    }

    @Override
    public void editDB() {
        ShellSqlServerViewFactory.updateSchema(this.value(), this.parent());
    }

//    @Override
//    protected void dump() {
//        ShellSqlServerViewFactory.dumpData(this.client(), SqlServerDataAdapter.scopeName(this.dbName(), this.schema()), null, 1);
//    }

    /**
     * 数据操作使用的作用域名称
     * <p>
     * 本方言的库与模式分层，数据页面按「库.模式」定位对象，因此覆写基类默认的纯模式名称。
     *
     * @return 作用域名称
     */
    @Override
    public String dataScope() {
        return SqlServerDataAdapter.scopeName(this.dbName(), this.schema());
    }

    // 旧实现：与基类默认实现完全一致（只按作用域转发到数据页面），已由 ShellDBSchemaTreeItem#runSqlFile()/transportData() 提供，原文注释保留待清理
//    @Override
//    protected void runSqlFile() {
//        ShellSqlServerViewFactory.runSqlFile(this.client(), SqlServerDataAdapter.scopeName(this.dbName(), this.schema()));
//    }

//    @Override
//    protected void transportData() {
//        ShellSqlServerViewFactory.transportData(this.connect(), SqlServerDataAdapter.scopeName(this.dbName(), this.schema()));
//    }

    // 旧实现：模式名改由 ShellDBSchemaTreeItem#schema() 统一自报，原文注释保留待清理
//    /**
//     * 获取模式名称
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        return this.scopeName();
//    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取用户名
    //     *
    //     * @return 用户名
    //     */
    //    public String userName() {
    //        return this.connect().getUser();
    //    }

    /**
     * 获取表类型子节点
     *
     * @return 表类型子节点
     */
    @Override
    public ShellDBTablesTreeItem<ShellSqlServerClient> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    /**
     * 获取表节点列表
     *
     * @return 表节点列表
     */
    @Override
    public List<ShellSqlServerTableTreeItem> getTableChild() {
        List<ShellSqlServerTableTreeItem> list = new ArrayList<>();
        ShellDBTablesTreeItem<ShellSqlServerClient> typeChild = this.getTableTypeChild();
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
    @Override
    public ShellDBViewsTreeItem<ShellSqlServerClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    /**
     * 获取视图节点列表
     *
     * @return 视图节点列表
     */
    @Override
    public List<ShellSqlServerViewTreeItem> getViewChild() {
        List<ShellSqlServerViewTreeItem> list = new ArrayList<>();
        ShellDBViewsTreeItem<ShellSqlServerClient> typeChild = this.getViewTypeChild();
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
    @Override
    public List<ShellDBIndexTreeItem> getIndexChild() {
        List<ShellDBIndexTreeItem> list = new ArrayList<>();
        ShellDBIndexesTreeItem typeChild = this.getIndexTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDBIndexTreeItem treeItem) {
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
    @Override
    public ShellDBFunctionsTreeItem<ShellSqlServerClient> getFunctionTypeChild() {
        return this.child(ShellDBFunctionsTreeItem.class);
    }

    /**
     * 获取函数节点列表
     *
     * @return 函数节点列表
     */
    @Override
    public List<ShellDBFunctionTreeItem<?>> getFunctionChild() {
        List<ShellDBFunctionTreeItem<?>> list = new ArrayList<>();
        ShellDBFunctionsTreeItem<ShellSqlServerClient> typeChild = this.getFunctionTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDBFunctionTreeItem<?> treeItem) {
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
    @Override
    public ShellDBProceduresTreeItem<ShellSqlServerClient> getProcedureTypeChild() {
        return this.child(ShellDBProceduresTreeItem.class);
    }

    /**
     * 获取过程节点列表
     *
     * @return 过程节点列表
     */
    @Override
    public List<ShellDBProcedureTreeItem<?>> getProcedureChild() {
        List<ShellDBProcedureTreeItem<?>> list = new ArrayList<>();
        ShellDBProceduresTreeItem<ShellSqlServerClient> typeChild = this.child(ShellDBProceduresTreeItem.class);
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDBProcedureTreeItem<?> treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    // 旧实现：序列分组已由 ShellDBSchemaTreeItem#getSequenceTypeChild 统一提供，原文注释保留待清理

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

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建表
    //     *
    //     * @param param 创建表参数
    //     */
    //    public void createTable(DBTableCreateParam<?> param) {
    //        this.client().createTable(param);
    //    }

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
    public DBTableCreateParam<SqlServerTable> createTableParam(SqlServerTable table, DBColumns<SqlServerColumn> columns, DBIndexs<SqlServerIndex> indexes, DBForeignKeys<SqlServerForeignKey> foreignKeys, DBTriggers<SqlServerTrigger> triggers, DBChecks<SqlServerCheck> checks) {
        table.setDbName(this.dbName());
        DBTableCreateParam<SqlServerTable> param = new DBTableCreateParam<>(table);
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

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改表
    //     *
    //     * @param param 修改表参数
    //     */
    //    public void alterTable(DBTableAlertParam<?> param) {
    //        this.client().alertTable(param);
    //    }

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
    public DBTableAlertParam<SqlServerTable> alterTableParam(SqlServerTable table, DBColumns<SqlServerColumn> columns, DBIndexs<SqlServerIndex> indexes, DBForeignKeys<SqlServerForeignKey> foreignKeys, DBTriggers<SqlServerTrigger> triggers, DBChecks<SqlServerCheck> checks) {
        table.setDbName(this.dbName());
        DBTableAlertParam<SqlServerTable> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setChecks(checks);
        param.setColumns(columns);
        param.setIndexes(indexes);
        param.setTriggers(triggers);
        param.setForeignKeys(foreignKeys);
        param.setPrimaryKeys(this.selectPrimaryKeys(table.getName()));
        param.setExistAutoIncrement(this.existAutoIncrement(table.getName()));
        // 是否已存在主键，改列类型时生成器据此决定是否先删主键
        param.setExistPrimaryKey(CollectionUtil.isNotEmpty(param.getPrimaryKeys()));
        return param;
    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public List<String> selectPrimaryKeys(String tableName) {
    //        return this.client().selectPrimaryKeys(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 判断是否存在自增列
    //     *
    //     * @param tableName 表名称
    //     * @return 是否存在
    //     */
    //    public boolean existAutoIncrement(String tableName) {
    //        return this.client().existAutoIncrement(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 重命名表
    //     *
    //     * @param oldTableName 表名称
    //     * @param newTableName 新表名称
    //     */
    //    public void renameTable(String oldTableName, String newTableName) {
    //        this.client().renameTable(this.dbName(), this.schema(), oldTableName, newTableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 重命名视图
    //     *
    //     * @param oldViewName 视图名称
    //     * @param newViewName 新视图名称
    //     */
    //    public void renameView(String oldViewName, String newViewName) {
    //        this.client().renameView(this.dbName(), this.schema(), oldViewName, newViewName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 重命名函数
    //     *
    //     * @param oldFunctionName 函数名称
    //     * @param newFunctionName 新函数名称
    //     */
    //    public void renameFunction(String oldFunctionName, String newFunctionName) {
    //        this.client().renameFunction(this.dbName(), this.schema(), oldFunctionName, newFunctionName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 重命名过程
    //     *
    //     * @param oldProcedureName 过程名称
    //     * @param newProcedureName 新过程名称
    //     */
    //    public void renameProcedure(String oldProcedureName, String newProcedureName) {
    //        this.client().renameProcedure(this.dbName(), this.schema(), oldProcedureName, newProcedureName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 清空表
    //     *
    //     * @param tableName 表名称
    //     */
    //    public void clearTable(String tableName) {
    //        this.client().clearTable(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 截断表
    //     *
    //     * @param tableName 表名称
    //     */
    //    public void truncateTable(String tableName) {
    //        this.client().truncateTable(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除表
    //     *
    //     * @param tableName 表名称
    //     */
    //    public void dropTable(String tableName) {
    //        this.client().dropTable(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 执行sql
    //     *
    //     * @param sql sql语句
    //     * @return 执行结果
    //     */
    //    public DBQueryResults<ShellSqlServerExecuteResult> executeSql(String sql) {
    //        return this.client().executeSql(this.dbName(), this.schema(), sql);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 执行单条sql
    //     *
    //     * @param sql sql语句
    //     * @return 执行结果
    //     */
    //    public ShellSqlServerExecuteResult executeSingleSql(String sql) {
    //        return this.client().executeSingleSql(this.dbName(), this.schema(), sql);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 解析sql
    //     *
    //     * @param sql sql语句
    //     * @return 解析结果
    //     */
    //    public DBQueryResults<ShellSqlServerExplainResult> explainSql(String sql) {
    //        return this.client().explainSql(this.dbName(), this.schema(), sql);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void createFunction(SqlServerFunction function) {
    //        DBFunctionCreateParam<SqlServerFunction> param = new DBFunctionCreateParam<>(this.dbName(), this.schema());
    //        param.setFunction(function);
    //        param.setDbName(this.dbName());
    //        param.setSchema(this.schema());
    //        this.client().createFunction(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void alertFunction(SqlServerFunction function) {
    //        DBFunctionAlertParam<SqlServerFunction> param = new DBFunctionAlertParam<>(this.dbName(), this.schema());
    //        param.setFunction(function);
    //        param.setDbName(this.dbName());
    //        param.setSchema(this.schema());
    //        this.client().alertFunction(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void dropFunction(SqlServerFunction function) throws Exception {
    //        this.client().dropFunction(function);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public SqlServerFunction selectFunction(String functionName) {
    //        return this.client().selectFunction(this.dbName(), this.schema(), functionName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public SqlServerProcedure selectProcedure(String procedureName) {
    //        return this.client().selectProcedure(this.dbName(), this.schema(), procedureName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建过程
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void createProcedure(SqlServerProcedure procedure) {
    //        DBProcedureCreateParam<SqlServerProcedure> param = new DBProcedureCreateParam<>(this.dbName(), this.schema());
    //        param.setDbName(this.dbName());
    //        param.setSchema(this.schema());
    //        param.setProcedure(procedure);
    //        this.client().createProcedure(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改过程
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void alertProcedure(SqlServerProcedure procedure) {
    //        DBProcedureAlertParam<SqlServerProcedure> param = new DBProcedureAlertParam<>(this.dbName(), this.schema());
    //        param.setDbName(this.dbName());
    //        param.setSchema(this.schema());
    //        param.setProcedure(procedure);
    //        this.client().alertProcedure(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除过程
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void dropProcedure(SqlServerProcedure procedure) throws Exception {
    //        this.client().dropProcedure(procedure);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public SqlServerView selectView(String viewName) {
    //        return this.client().selectView(this.dbName(), this.schema(), viewName);
    //    }

    @Override
    public SqlServerTable selectTable(String tableName) {
        return this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建视图
    //     *
    //     * @param view 视图对象
    //     */
    //    public void createView(SqlServerView view) {
    //        DBViewCreateParam<SqlServerView> param = new DBViewCreateParam<>(view);
    //        param.setView(view);
    //        param.setDbName(this.dbName());
    //        param.setSchema(this.schema());
    //        this.client().createView(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改视图
    //     *
    //     * @param view 视图对象
    //     */
    //    public void alertView(SqlServerView view) {
    //        DBViewAlertParam<SqlServerView> param = new DBViewAlertParam<>(view);
    //        param.setView(view);
    //        param.setDbName(this.dbName());
    //        param.setSchema(this.schema());
    //        this.client().alertView(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除视图
    //     *
    //     * @param view 视图对象
    //     */
    //    public void dropView(SqlServerView view) {
    //        this.client().dropView(view);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 视图是否存在
    //     *
    //     * @param viewName 视图名称
    //     * @return 是否存在
    //     */
    //    public boolean existView(String viewName) {
    //        return this.client().existView(this.dbName(), this.schema(), viewName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 是否支持检查约束特性
    //     *
    //     * @return 是否支持
    //     */
    //    public boolean isSupportCheckFeature() {
    //        return this.client().isSupportCheckFeature();
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除记录
    //     *
    //     * @param param 删除记录参数
    //     * @return 受影响行数
    //     */
    //    public long deleteRecord(DBRecordDeleteParam<?> param) {
    //        return this.client().deleteRecord(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表检查约束列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表检查约束列表
    //     */
    //    public List<SqlServerCheck> checks(String tableName) {
    //        return this.client().selectChecks(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表触发器列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表触发器列表
    //     */
    //    public List<SqlServerTrigger> triggers(String tableName) {
    //        return this.client().selectTriggers(DBTriggerSelectParam.of(this.dbName(), this.schema(), tableName));
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表列列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表列列表
    //     */
    //    public List<SqlServerColumn> columns(String tableName) {
    //        DBColumnSelectParam param = new DBColumnSelectParam(this.dbName(), this.schema(), tableName);
    //        param.setDbName(this.dbName());
    //        param.setSchema(this.schema());
    //        param.setTableName(tableName);
    //        return this.client().selectColumns(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表索引列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表索引列表
    //     */
    //    public List<SqlServerIndex> indexes(String tableName) {
    //        return this.client().selectIndexes(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表外键列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表外键列表
    //     */
    //    public List<SqlServerForeignKey> foreignKeys(String tableName) {
    //        return this.client().selectForeignKeys(this.dbName(), this.schema(), tableName);
    //    }

    /**
     * 查询单条记录
     *
     * @param param 查询记录参数
     * @return 记录
     */
    public SqlServerRecord selectRecord(DBRecordSelectParam<SqlServerColumn, SqlServerRecordPrimaryKey> param) {
        return this.client().selectRecord(param);
    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 克隆表
    //     *
    //     * @param tableName     表名称
    //     * @param newTableName  新表名称
    //     * @param includeRecord 是否包含数据
    //     */
    //    public void cloneTable(String tableName, String newTableName, boolean includeRecord) {
    //        this.client().cloneTable(this.dbName(), this.schema(), tableName, newTableName, includeRecord);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 克隆视图
    //     *
    //     * @param viewName    视图名称
    //     * @param newViewName 新视图名称
    //     */
    //    public void cloneView(String viewName, String newViewName) {
    //        this.client().cloneView(this.dbName(), this.schema(), viewName, newViewName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 克隆函数
    //     *
    //     * @param functionName    函数名称
    //     * @param newFunctionName 新函数名称
    //     */
    //    public void cloneFunction(String functionName, String newFunctionName) {
    //        this.client().cloneFunction(this.dbName(), this.schema(), functionName, newFunctionName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 克隆过程
    //     *
    //     * @param procedureName    过程名称
    //     * @param newProcedureName 新过程名称
    //     */
    //    public void cloneProcedure(String procedureName, String newProcedureName) {
    //        this.client().cloneProcedure(this.dbName(), this.schema(), procedureName, newProcedureName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 克隆序列
    //     *
    //     * @param sequenceName    序列名称
    //     * @param newSequenceName 新序列名称
    //     */
    //    public void cloneSequence(String sequenceName, String newSequenceName) {
    //        this.client().cloneSequence(this.dbName(), this.schema(), sequenceName, newSequenceName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public SqlServerSequence selectSequence(String sequenceName) {
    //        return this.client().selectSequence(new DBSequenceSelectParam(this.dbName(), this.schema(), sequenceName));
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除序列
    //     *
    //     * @param sequence 序列对象
    //     */
    //    public void dropSequence(SqlServerSequence sequence) throws SQLException {
    //        this.client().dropSequence(sequence);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 重命名序列
    //     *
    //     * @param oldSequenceName 原序列名称
    //     * @param newSequenceName 新序列名称
    //     */
    //    public void renameSequence(String oldSequenceName, String newSequenceName) {
    //        this.client().renameSequence(this.dbName(), this.schema(), oldSequenceName, newSequenceName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建序列
    //     *
    //     * @param sequence 序列对象
    //     */
    //    public void createSequence(SqlServerSequence sequence) {
    //        DBSequenceCreateParam<SqlServerSequence> param = new DBSequenceCreateParam<>(this.dbName(), this.schema());
    //        param.setSequence(sequence);
    //        param.setDbName(this.dbName());
    //        param.setSchema(this.schema());
    //        this.client().createSequence(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改序列
    //     *
    //     * @param sequence 序列对象
    //     */
    //    public void alertSequence(SqlServerSequence sequence) {
    //        DBSequenceAlertParam<SqlServerSequence> param = new DBSequenceAlertParam<>(this.dbName(), this.schema());
    //        param.setSequence(sequence);
    //        param.setDbName(this.dbName());
    //        param.setSchema(this.schema());
    //        this.client().alertSequence(param);
    //    }

    /**
     * 创建方言的函数模型
     *
     * @return 函数模型
     */
    @Override
    public DBFunction newFunction() {
        SqlServerFunction function = new SqlServerFunction();
        function.setSchema(this.schema());
        return function;
    }

    /**
     * 创建方言的过程模型
     *
     * @return 过程模型
     */
    @Override
    public DBProcedure newProcedure() {
        SqlServerProcedure procedure = new SqlServerProcedure();
        procedure.setSchema(this.schema());
        return procedure;
    }

    /**
     * 创建方言的序列模型
     *
     * @return 序列模型
     */
    @Override
    public DBSequence newSequence() {
        SqlServerSequence sequence = new SqlServerSequence();
        sequence.setSchema(this.schema());
        return sequence;
    }

    /**
     * 创建表节点
     *
     * @param table 表对象
     * @return 表节点
     */
    @Override
    public ShellDBTableTreeItem<?, ?, ShellSqlServerClient, ?> newTableNode(DBTable table) {
        return new ShellSqlServerTableTreeItem((SqlServerTable) table, this.getTreeView());
    }

    /**
     * 创建视图节点
     *
     * @param view 视图对象
     * @return 视图节点
     */
    @Override
    public ShellDBViewTreeItem<?, ?, ShellSqlServerClient, ?> newViewNode(DBView view) {
        return new ShellSqlServerViewTreeItem((SqlServerView) view, this.getTreeView());
    }

    /**
     * 创建方言的表模型
     *
     * @return 表模型
     */
    @Override
    public DBTable newTable() {
        SqlServerTable table = new SqlServerTable();
        table.setDbName(this.dbName());
        table.setSchema(this.schema());
        return table;
    }

    /**
     * 创建方言的视图模型
     *
     * @return 视图模型
     */
    @Override
    public DBView newView() {
        SqlServerView view = new SqlServerView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public DBIndex newIndex() {
        return new SqlServerIndex();
    }

    @Override
    public DBTrigger newTrigger() {
        return new SqlServerTrigger();
    }

    @Override
    public DBType newType() {
        return new SqlServerTypeDefinition();
    }

    // ===== 类型能力 =====

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public String typeScope() {
    //        return this.scopeName();
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public List<? extends DBTypeDefinition> selectTypes() {
    //        return this.client().selectTypes(new DBTypeSelectParam(this.dbName(), this.typeScope()));
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public String showCreateType(String typeName) {
    //        return this.client().showCreateType(this.dbName(), this.typeScope(), typeName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public void executeTypeSql(List<String> sqlList) {
    //        this.client().executeTypeSql(this.dbName(), this.typeScope(), sqlList);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public boolean existType(String typeName) {
    //        return this.client().existType(this.dbName(), this.typeScope(), typeName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public void dropType(String typeName, String objectType) {
    //        this.client().dropType(this.dbName(), this.typeScope(), typeName, objectType);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public void reloadTypes() {
    //        ShellDBTypesTreeItem typeChild = this.getTypeListChild();
    //        if (typeChild == null) {
    //            return;
    //        }
    //        if (typeChild.isLoaded()) {
    //            typeChild.reloadChild();
    //        } else {
    //            typeChild.refresh();
    //        }
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取类型（自定义类型）子节点
    //     *
    //     * @return 类型子节点
    //     */
    //    public ShellDBTypesTreeItem getTypeListChild() {
    //        return this.child(ShellDBTypesTreeItem.class);
    //    }

    // ===== 序列设计页（公共 Controller / FXML）方言差异 =====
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

    @Override
    public String createSequenceSql(DBSequenceCreateParam<?> param) {
        return DBSequenceCreateSqlGenerator.generateSqlSingle(param, SqlServerSequenceCreateSqlGenerator.class);
    }

    @Override
    public String alertSequenceSql(DBSequenceAlertParam<?> param) {
        return DBSequenceAlertSqlGenerator.generateSqlSingle(param, SqlServerSequenceAlertSqlGenerator.class);
    }

}
