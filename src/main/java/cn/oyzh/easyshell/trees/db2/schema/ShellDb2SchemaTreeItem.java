package cn.oyzh.easyshell.trees.db2.schema;

import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.check.Db2Check;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.foreignKey.Db2ForeignKey;
import cn.oyzh.easyshell.db2.function.Db2AlertFunctionParam;
import cn.oyzh.easyshell.db2.function.Db2CreateFunctionParam;
import cn.oyzh.easyshell.db2.function.Db2Function;
import cn.oyzh.easyshell.db2.index.Db2Index;
import cn.oyzh.easyshell.db2.procedure.Db2AlertProcedureParam;
import cn.oyzh.easyshell.db2.procedure.Db2CreateProcedureParam;
import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.db2.record.Db2RecordPrimaryKey;
import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.db2.sequence.Db2AlertSequenceParam;
import cn.oyzh.easyshell.db2.sequence.Db2CreateSequenceParam;
import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
import cn.oyzh.easyshell.db2.table.Db2Table;
import cn.oyzh.easyshell.db2.trigger.Db2Trigger;
import cn.oyzh.easyshell.db2.type.Db2TypeDefinition;
import cn.oyzh.easyshell.db2.view.Db2AlertViewParam;
import cn.oyzh.easyshell.db2.view.Db2CreateViewParam;
import cn.oyzh.easyshell.db2.view.Db2View;
import cn.oyzh.easyshell.event.db2.ShellDb2EventUtil;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.easyshell.query.db2.ShellDb2ExplainResult;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.db2.database.ShellDb2DatabaseTreeItem;
import cn.oyzh.easyshell.trees.db2.function.ShellDb2FunctionTreeItem;
import cn.oyzh.easyshell.trees.db2.function.ShellDb2FunctionsTreeItem;
import cn.oyzh.easyshell.trees.db2.procedure.ShellDb2ProcedureTreeItem;
import cn.oyzh.easyshell.trees.db2.procedure.ShellDb2ProceduresTreeItem;
import cn.oyzh.easyshell.trees.db2.query.ShellDb2QueriesTreeItem;
import cn.oyzh.easyshell.trees.db2.sequence.ShellDb2SequencesTreeItem;
import cn.oyzh.easyshell.trees.db2.table.ShellDb2TableTreeItem;
import cn.oyzh.easyshell.trees.db2.table.ShellDb2TablesTreeItem;
import cn.oyzh.easyshell.trees.db2.terminal.ShellDb2TerminalTreeItem;
import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewTreeItem;
import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewsTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.trees.type.ShellTypesTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.db2.ShellDb2ViewFactory;
import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBIndexs;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBTriggers;
import cn.oyzh.fx.db.DBTypeDefinition;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.ShellColumnSelectParam;
import cn.oyzh.fx.db.param.ShellRecordDeleteParam;
import cn.oyzh.fx.db.param.ShellRecordSelectParam;
import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.fx.db.param.ShellTableCreateParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Db2数据库树模式节点
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2SchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, Db2Schema, ShellDb2Client, ShellDb2DatabaseTreeItem> implements ShellTypeTarget {

    /**
     * 构造Db2数据库树模式节点
     *
     * @param schema   模式
     * @param treeView 树视图
     */
    public ShellDb2SchemaTreeItem(Db2Schema schema, RichTreeView treeView) {
        super(treeView, schema);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDb2TablesTreeItem(this.getTreeView()));
        items.add(new ShellDb2ViewsTreeItem(this.getTreeView()));
        items.add(new ShellIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellTypesTreeItem(this.getTreeView(), this));
        items.add(new ShellDb2FunctionsTreeItem(this.getTreeView()));
        items.add(new ShellDb2ProceduresTreeItem(this.getTreeView()));
        items.add(new ShellDb2SequencesTreeItem(this.getTreeView()));
        items.add(new ShellDb2QueriesTreeItem(this.getTreeView()));
        items.add(new ShellDb2TerminalTreeItem(this.getTreeView()));
        return items;
    }
//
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
        ShellDb2EventUtil.schemaDropped(this);
    }

    @Override
    protected void onClosed() {
        ShellDb2EventUtil.schemaClosed(this);
    }

    @Override
    public void editDB() {
        ShellDb2ViewFactory.updateSchema(this.value(), this.parent());
    }

    @Override
    protected void dump() {
        ShellDb2ViewFactory.dumpData(this.client(), this.schema(), null, 1);
    }

    @Override
    protected void runSqlFile() {
        ShellDb2ViewFactory.runSqlFile(this.client(), this.schema());
    }

    @Override
    protected void transportData() {
        ShellDb2ViewFactory.transportData(this.info(), this.schema());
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
     * 获取模式所属的库名称
     * <p>
     * DB2 的 JDBC 连接在建立时即绑定到具体库，无法在连接内切换库，
     * 因此该值仅用于标识树上所属的库节点，不参与客户端调用。
     *
     * @return 库名称
     */
    public String databaseName() {
        ShellDb2DatabaseTreeItem parent = this.parent();
        return parent == null ? null : parent.dbName();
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
    public ShellDb2TablesTreeItem getTableTypeChild() {
        return this.child(ShellDb2TablesTreeItem.class);
    }

    /**
     * 获取表节点列表
     *
     * @return 表节点列表
     */
    public List<ShellDb2TableTreeItem> getTableChild() {
        List<ShellDb2TableTreeItem> list = new ArrayList<>();
        ShellDb2TablesTreeItem typeChild = this.getTableTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDb2TableTreeItem treeItem) {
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
    public ShellDb2ViewsTreeItem getViewTypeChild() {
        return this.child(ShellDb2ViewsTreeItem.class);
    }

    /**
     * 获取视图节点列表
     *
     * @return 视图节点列表
     */
    public List<ShellDb2ViewTreeItem> getViewChild() {
        List<ShellDb2ViewTreeItem> list = new ArrayList<>();
        ShellDb2ViewsTreeItem typeChild = this.getViewTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDb2ViewTreeItem treeItem) {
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
    public ShellDb2FunctionsTreeItem getFunctionTypeChild() {
        return this.child(ShellDb2FunctionsTreeItem.class);
    }

    /**
     * 获取函数节点列表
     *
     * @return 函数节点列表
     */
    public List<ShellDb2FunctionTreeItem> getFunctionChild() {
        List<ShellDb2FunctionTreeItem> list = new ArrayList<>();
        ShellDb2FunctionsTreeItem typeChild = this.getFunctionTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDb2FunctionTreeItem treeItem) {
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
    public ShellDb2ProceduresTreeItem getProcedureTypeChild() {
        return this.child(ShellDb2ProceduresTreeItem.class);
    }

    /**
     * 获取过程节点列表
     *
     * @return 过程节点列表
     */
    public List<ShellDb2ProcedureTreeItem> getProcedureChild() {
        List<ShellDb2ProcedureTreeItem> list = new ArrayList<>();
        ShellDb2ProceduresTreeItem typeChild = this.getProcedureTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellDb2ProcedureTreeItem treeItem) {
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
    public ShellDb2SequencesTreeItem getSequenceTypeChild() {
        return this.child(ShellDb2SequencesTreeItem.class);
    }

    /**
     * 获取查询类型子节点
     *
     * @return 查询类型子节点
     */
    public ShellDb2QueriesTreeItem getQueryTypeChild() {
        return this.child(ShellDb2QueriesTreeItem.class);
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
    public void createTable(Db2Table table, DBColumns<Db2Column> columns, DBIndexs<Db2Index> indexes, DBForeignKeys<Db2ForeignKey> foreignKeys, DBTriggers<Db2Trigger> triggers, DBChecks<Db2Check> checks) {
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
    public ShellTableCreateParam<Db2Table, Db2Column, Db2Check, Db2Index, Db2Trigger, Db2ForeignKey> createTableParam(Db2Table table, DBColumns<Db2Column> columns, DBIndexs<Db2Index> indexes, DBForeignKeys<Db2ForeignKey> foreignKeys, DBTriggers<Db2Trigger> triggers, DBChecks<Db2Check> checks) {
        ShellTableCreateParam<Db2Table, Db2Column, Db2Check, Db2Index, Db2Trigger, Db2ForeignKey> param = new ShellTableCreateParam<>(table);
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
    public void alterTable(Db2Table table, DBColumns<Db2Column> columns, DBIndexs<Db2Index> indexes, DBForeignKeys<Db2ForeignKey> foreignKeys, DBTriggers<Db2Trigger> triggers, DBChecks<Db2Check> checks) {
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
    public ShellTableAlertParam<Db2Table, Db2Column, Db2Check, Db2Index, Db2Trigger, Db2ForeignKey> alterTableParam(Db2Table table, DBColumns<Db2Column> columns, DBIndexs<Db2Index> indexes, DBForeignKeys<Db2ForeignKey> foreignKeys, DBTriggers<Db2Trigger> triggers, DBChecks<Db2Check> checks) {
        ShellTableAlertParam<Db2Table, Db2Column, Db2Check, Db2Index, Db2Trigger, Db2ForeignKey> param = new ShellTableAlertParam<>(table);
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
        return this.client().selectPrimaryKeys(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 判断是否存在自增列
     *
     * @param tableName 表名称
     * @return 是否存在
     */
    public boolean existAutoIncrement(String tableName) {
        return this.client().existAutoIncrement(this.scopeDatabase(), this.schema(), tableName);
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
    public DBQueryResults<ShellDb2ExecuteResult> executeSql(String sql) {
        return this.client().executeSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 执行单条sql
     *
     * @param sql sql语句
     * @return 执行结果
     */
    public ShellDb2ExecuteResult executeSingleSql(String sql) {
        return this.client().executeSingleSql(this.schema(), sql);
    }

    /**
     * 解析sql
     *
     * @param sql sql语句
     * @return 解析结果
     */
    public DBQueryResults<ShellDb2ExplainResult> explainSql(String sql) {
        return this.client().explainSql(this.dbName(), this.schema(), sql);
    }

    /**
     * 创建函数
     *
     * @param function 函数对象
     */
    public void createFunction(Db2Function function) {
        Db2CreateFunctionParam param = new Db2CreateFunctionParam(null, this.schema());
        param.setFunction(function);
        param.setSchema(this.schema());
        this.client().createFunction(param);
    }

    /**
     * 修改函数
     *
     * @param function 函数对象
     */
    public void alertFunction(Db2Function function) {
        Db2AlertFunctionParam param = new Db2AlertFunctionParam(null, this.schema());
        param.setFunction(function);
        param.setSchema(this.schema());
        this.client().alertFunction(param);
    }

    /**
     * 删除函数
     *
     * @param function 函数对象
     */
    public void dropFunction(Db2Function function) {
        this.client().dropFunction(function);
    }

    /**
     * 查询函数
     *
     * @param functionName 函数名称
     * @return 函数对象
     */
    public Db2Function selectFunction(String functionName) {
        return this.client().selectFunction(this.scopeDatabase(), this.schema(), functionName);
    }

    /**
     * 查询过程
     *
     * @param procedureName 过程名称
     * @return 过程对象
     */
    public Db2Procedure selectProcedure(String procedureName) {
        return this.client().selectProcedure(this.scopeDatabase(), this.schema(), procedureName);
    }

    /**
     * 创建过程
     *
     * @param procedure 过程对象
     */
    public void createProcedure(Db2Procedure procedure) {
        Db2CreateProcedureParam param = new Db2CreateProcedureParam(null, this.schema());
        param.setSchema(this.schema());
        param.setProcedure(procedure);
        this.client().createProcedure(param);
    }

    /**
     * 修改过程
     *
     * @param procedure 过程对象
     */
    public void alertProcedure(Db2Procedure procedure) {
        Db2AlertProcedureParam param = new Db2AlertProcedureParam(null, this.schema());
        param.setSchema(this.schema());
        param.setProcedure(procedure);
        this.client().alertProcedure(param);
    }

    /**
     * 删除过程
     *
     * @param procedure 过程对象
     */
    public void dropProcedure(Db2Procedure procedure) {
        this.client().dropProcedure(procedure);
    }

    /**
     * 查询视图
     *
     * @param viewName 视图名称
     * @return 视图对象
     */
    public Db2View selectView(String viewName) {
        return this.client().selectView(this.scopeDatabase(), this.schema(), viewName);
    }

    /**
     * 查询表
     *
     * @param tableName 表名称
     * @return 表对象
     */
    public Db2Table selectTable(String tableName) {
        return this.client().selectTable(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 创建视图
     *
     * @param view 视图对象
     */
    public void createView(Db2View view) {
        Db2CreateViewParam param = new Db2CreateViewParam(view);
        param.setView(view);
        param.setSchema(this.schema());
        this.client().createView(param);
    }

    /**
     * 修改视图
     *
     * @param view 视图对象
     */
    public void alertView(Db2View view) {
        Db2AlertViewParam param = new Db2AlertViewParam(view);
        param.setView(view);
        param.setSchema(this.schema());
        this.client().alertView(param);
    }

    /**
     * 删除视图
     *
     * @param view 视图对象
     */
    public void dropView(Db2View view) {
        this.client().dropView(view);
    }

    /**
     * 视图是否存在
     *
     * @param viewName 视图名称
     * @return 是否存在
     */
    public boolean existView(String viewName) {
        return this.client().existView(null, this.schema(), viewName);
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
    public List<Db2Check> checks(String tableName) {
        return this.client().selectChecks(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 获取表触发器列表
     *
     * @param tableName 表名称
     * @return 表触发器列表
     */
    public List<Db2Trigger> triggers(String tableName) {
        return this.client().selectTriggers(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 获取表列列表
     *
     * @param tableName 表名称
     * @return 表列列表
     */
    public List<Db2Column> columns(String tableName) {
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
    public List<Db2Index> indexes(String tableName) {
        return this.client().selectIndexes(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 获取表外键列表
     *
     * @param tableName 表名称
     * @return 表外键列表
     */
    public List<Db2ForeignKey> foreignKeys(String tableName) {
        return this.client().selectForeignKeys(this.scopeDatabase(), this.schema(), tableName);
    }

    /**
     * 查询单条记录
     *
     * @param param 查询记录参数
     * @return 记录
     */
    public Db2Record selectRecord(ShellRecordSelectParam<Db2Column, Db2RecordPrimaryKey> param) {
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
        this.client().cloneTable(this.scopeDatabase(), this.schema(), tableName, newTableName, includeRecord);
    }

    /**
     * 克隆视图
     *
     * @param viewName    视图名称
     * @param newViewName 新视图名称
     */
    public void cloneView(String viewName, String newViewName) {
        this.client().cloneView(this.scopeDatabase(), this.schema(), viewName, newViewName);
    }

    /**
     * 克隆函数
     *
     * @param functionName    函数名称
     * @param newFunctionName 新函数名称
     */
    public void cloneFunction(String functionName, String newFunctionName) {
        this.client().cloneFunction(this.scopeDatabase(), this.schema(), functionName, newFunctionName);
    }

    /**
     * 克隆过程
     *
     * @param procedureName    过程名称
     * @param newProcedureName 新过程名称
     */
    public void cloneProcedure(String procedureName, String newProcedureName) {
        this.client().cloneProcedure(this.scopeDatabase(), this.schema(), procedureName, newProcedureName);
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
    public Db2Sequence selectSequence(String sequenceName) {
        return this.client().selectSequence(this.schema(), sequenceName);
    }

    /**
     * 删除序列
     *
     * @param sequence 序列对象
     */
    public void dropSequence(Db2Sequence sequence) {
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
    public void createSequence(Db2Sequence sequence) {
        Db2CreateSequenceParam param = new Db2CreateSequenceParam(null, this.schema());
        param.setSequence(sequence);
        param.setSchema(this.schema());
        this.client().createSequence(param);
    }

    /**
     * 修改序列
     *
     * @param sequence 序列对象
     */
    public void alertSequence(Db2Sequence sequence) {
        Db2AlertSequenceParam param = new Db2AlertSequenceParam(null, this.schema());
        param.setSequence(sequence);
        param.setSchema(this.schema());
        this.client().alertSequence(param);
    }

    @Override
    public DBIndex newIndex() {
        Db2Index index = new Db2Index();
        index.setSchema(this.schema());
        return index;
    }

    @Override
    public void dropIndex(String indexName, String tableName) {
        Db2Index index = new Db2Index();
        index.setSchema(this.schema());
        index.setName(indexName);
        this.client().dropIndex(index);
    }

    @Override
    public DBTrigger newTrigger() {
        return new Db2Trigger();
    }

    @Override
    public DBTypeDefinition newType() {
        return new Db2TypeDefinition();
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
