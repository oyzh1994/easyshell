package cn.oyzh.easyshell.trees.kingbase.schema;

import cn.oyzh.easyshell.kingbase.generator.sequence.KingbaseSequenceCreateSqlGenerator;
import cn.oyzh.easyshell.kingbase.generator.sequence.KingbaseSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.easyshell.db.data.adapter.KingbaseDataAdapter;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.kingbase.object.KingbaseColumn;
import cn.oyzh.easyshell.kingbase.object.KingbaseFunction;
import cn.oyzh.easyshell.kingbase.object.KingbaseIndex;
import cn.oyzh.easyshell.kingbase.object.KingbaseProcedure;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecord;
import cn.oyzh.easyshell.kingbase.object.KingbaseRecordPrimaryKey;
import cn.oyzh.easyshell.kingbase.object.KingbaseSchema;
import cn.oyzh.easyshell.kingbase.object.KingbaseSequence;
import cn.oyzh.easyshell.kingbase.object.KingbaseTable;
import cn.oyzh.easyshell.kingbase.object.KingbaseTrigger;
import cn.oyzh.easyshell.kingbase.object.KingbaseTypeDefinition;
import cn.oyzh.easyshell.kingbase.object.KingbaseView;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.kingbase.database.ShellKingbaseDatabaseTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.kingbase.table.ShellKingbaseTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.kingbase.terminal.ShellKingbaseTerminalTreeItem;
import cn.oyzh.easyshell.trees.kingbase.view.ShellKingbaseViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.util.kingbase.ShellKingbaseViewFactory;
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
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;

//import cn.oyzh.easyshell.event.kingbase.ShellKingbaseEventUtil;

/**
 * Kingbase数据库树模式节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellKingbaseSchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, KingbaseSchema, ShellKingbaseClient, ShellKingbaseDatabaseTreeItem> implements ShellTypeTarget {

    /**
     * 构造Kingbase数据库树模式节点
     *
     * @param schema   模式
     * @param treeView 树视图
     */
    public ShellKingbaseSchemaTreeItem(KingbaseSchema schema, RichTreeView treeView) {
        super(treeView, schema);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellKingbaseClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellKingbaseClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTypesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionsTreeItem<ShellKingbaseClient>(this.getTreeView()));
        items.add(new ShellDBProceduresTreeItem<ShellKingbaseClient>(this.getTreeView()));
        items.add(new ShellDBSequencesTreeItem<ShellKingbaseClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellKingbaseClient>(this.getTreeView()));
        items.add(new ShellKingbaseTerminalTreeItem(this.getTreeView()));
        return items;
    }

    //    @Override
    //    protected String confirmDeleteMessage() {
    //        return ShellI18nHelper.confirmDeleteSchema(this.schema());
    //    }

    // 旧实现：与基类默认实现完全一致（client().dropSchema(dbName, schema)），已由 ShellDBSchemaTreeItem#dropScope() 提供，原文注释保留待清理
    //    @Override
    //    protected boolean dropScope() {
    //        return this.client().dropSchema(this.dbName(), this.schema());
    //    }

    // 旧实现：与基类默认实现完全一致（只发模式事件），已由 ShellDBSchemaTreeItem#onClosed()/onDropped() 提供，原文注释保留待清理
    //    @Override
    //    protected void onDropped() {
    //        ShellKingbaseEventUtil.schemaDropped(this);
    //    }

    //    @Override
    //    protected void onClosed() {
    //        ShellKingbaseEventUtil.schemaClosed(this);
    //    }

    @Override
    public void editDB() {
        ShellKingbaseViewFactory.updateSchema(this.value(), this.parent());
    }

    //    @Override
    //    protected void dump() {
    //        ShellKingbaseViewFactory.dumpData(this.client(), KingbaseDataAdapter.scopeName(this.dbName(), this.schema()), null, 1);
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
        return KingbaseDataAdapter.scopeName(this.dbName(), this.schema());
    }

    // 旧实现：与基类默认实现完全一致（只按作用域转发到数据页面），已由 ShellDBSchemaTreeItem#runSqlFile()/transportData() 提供，原文注释保留待清理
    //    @Override
    //    protected void runSqlFile() {
    //        ShellKingbaseViewFactory.runSqlFile(this.client(), KingbaseDataAdapter.scopeName(this.dbName(), this.schema()));
    //    }

    //    @Override
    //    protected void transportData() {
    //        ShellKingbaseViewFactory.transportData(this.connect(), KingbaseDataAdapter.scopeName(this.dbName(), this.schema()));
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
    public ShellDBTablesTreeItem<ShellKingbaseClient> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    /**
     * 获取表节点列表
     *
     * @return 表节点列表
     */
    @Override
    public List<ShellKingbaseTableTreeItem> getTableChild() {
        List<ShellKingbaseTableTreeItem> list = new ArrayList<>();
        ShellDBTablesTreeItem<ShellKingbaseClient> typeChild = this.getTableTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellKingbaseTableTreeItem treeItem) {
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
    public ShellDBViewsTreeItem<ShellKingbaseClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    /**
     * 获取视图节点列表
     *
     * @return 视图节点列表
     */
    @Override
    public List<ShellKingbaseViewTreeItem> getViewChild() {
        List<ShellKingbaseViewTreeItem> list = new ArrayList<>();
        ShellDBViewsTreeItem<ShellKingbaseClient> typeChild = this.getViewTypeChild();
        if (typeChild != null) {
            for (var child : typeChild.richChildren()) {
                if (child instanceof ShellKingbaseViewTreeItem treeItem) {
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
    public ShellDBFunctionsTreeItem<ShellKingbaseClient> getFunctionTypeChild() {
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
        ShellDBFunctionsTreeItem<ShellKingbaseClient> typeChild = this.getFunctionTypeChild();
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
    public ShellDBProceduresTreeItem<ShellKingbaseClient> getProcedureTypeChild() {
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
        ShellDBProceduresTreeItem<ShellKingbaseClient> typeChild = this.child(ShellDBProceduresTreeItem.class);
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

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建表
    //     *
    //     * @param table       表
    //     * @param columns     列
    //     * @param indexes     索引
    //     * @param foreignKeys 外键
    //     * @param triggers    触发器
    //     * @param checks      检查约束
    //     */
    //    public void createTable(KingbaseTable table, DBColumns<KingbaseColumn> columns, DBIndexs<KingbaseIndex> indexes, DBForeignKeys<KingbaseForeignKey> foreignKeys, DBTriggers<KingbaseTrigger> triggers, DBChecks<KingbaseCheck> checks) {
    //        this.client().createTable(this.createTableParam(table, columns, indexes, foreignKeys, triggers, checks));
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建表
    //     *
    //     * @param param 创建表参数
    //     */
    //    public void createTable(DBTableCreateParam<?> param) {
    //        this.client().createTable(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 构建创建表参数
    //     *
    //     * @param table       表
    //     * @param columns     列
    //     * @param indexes     索引
    //     * @param foreignKeys 外键
    //     * @param triggers    触发器
    //     * @param checks      检查约束
    //     * @return 创建表参数
    //     */
    //    public DBTableCreateParam<KingbaseTable> createTableParam(KingbaseTable table, DBColumns<KingbaseColumn> columns, DBIndexs<KingbaseIndex> indexes, DBForeignKeys<KingbaseForeignKey> foreignKeys, DBTriggers<KingbaseTrigger> triggers, DBChecks<KingbaseCheck> checks) {
    //        DBTableCreateParam<KingbaseTable> param = new DBTableCreateParam<>(table);
    //        param.setTable(table);
    //        param.setChecks(checks);
    //        param.setColumns(columns);
    //        param.setIndexes(indexes);
    //        param.setTriggers(triggers);
    //        param.setForeignKeys(foreignKeys);
    //        return param;
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改表
    //     *
    //     * @param table       表
    //     * @param columns     列
    //     * @param indexes     索引
    //     * @param foreignKeys 外键
    //     * @param triggers    触发器
    //     * @param checks      检查约束
    //     */
    //    public void alterTable(KingbaseTable table, DBColumns<KingbaseColumn> columns, DBIndexs<KingbaseIndex> indexes, DBForeignKeys<KingbaseForeignKey> foreignKeys, DBTriggers<KingbaseTrigger> triggers, DBChecks<KingbaseCheck> checks) {
    //        this.client().alertTable(this.alterTableParam(table, columns, indexes, foreignKeys, triggers, checks));
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改表
    //     *
    //     * @param param 修改表参数
    //     */
    //    public void alterTable(DBTableAlertParam<?> param) {
    //        this.client().alertTable(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 构建修改表参数
    //     *
    //     * @param table       表
    //     * @param columns     列
    //     * @param indexes     索引
    //     * @param foreignKeys 外键
    //     * @param triggers    触发器
    //     * @param checks      检查约束
    //     * @return 修改表参数
    //     */
    //    public DBTableAlertParam<KingbaseTable> alterTableParam(KingbaseTable table, DBColumns<KingbaseColumn> columns, DBIndexs<KingbaseIndex> indexes, DBForeignKeys<KingbaseForeignKey> foreignKeys, DBTriggers<KingbaseTrigger> triggers, DBChecks<KingbaseCheck> checks) {
    //        DBTableAlertParam<KingbaseTable> param = new DBTableAlertParam<>(table);
    //        param.setTable(table);
    //        param.setChecks(checks);
    //        param.setColumns(columns);
    //        param.setIndexes(indexes);
    //        param.setTriggers(triggers);
    //        param.setForeignKeys(foreignKeys);
    //        param.setPrimaryKeys(this.selectPrimaryKeys(table.getName()));
    //        param.setExistAutoIncrement(this.existAutoIncrement(table.getName()));
    //        return param;
    //    }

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
    //    public DBQueryResults<ShellKingbaseExecuteResult> executeSql(String sql) {
    //        return this.client().executeSql(this.dbName(), this.schema(), sql);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 执行单条sql
    //     *
    //     * @param sql sql语句
    //     * @return 执行结果
    //     */
    //    public ShellKingbaseExecuteResult executeSingleSql(String sql) {
    //        return this.client().executeSingleSql(this.dbName(), this.schema(), sql);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 解析sql
    //     *
    //     * @param sql sql语句
    //     * @return 解析结果
    //     */
    //    public DBQueryResults<ShellKingbaseExplainResult> explainSql(String sql) {
    //        return this.client().explainSql(this.dbName(), this.schema(), sql);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void createFunction(KingbaseFunction function) {
    //        DBFunctionCreateParam<KingbaseFunction> param = new DBFunctionCreateParam<>(this.dbName(), this.schema());
    //        param.setFunction(function);
    //        param.setSchema(this.schema());
    //        param.setDbName(this.dbName());
    //        this.client().createFunction(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void alertFunction(KingbaseFunction function) {
    //        DBFunctionAlertParam<KingbaseFunction> param = new DBFunctionAlertParam<>(this.dbName(), this.schema());
    //        param.setFunction(function);
    //        param.setSchema(this.schema());
    //        param.setDbName(this.dbName());
    //        this.client().alertFunction(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void dropFunction(KingbaseFunction function) throws Exception {
    //        this.client().dropFunction(function);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public KingbaseFunction selectFunction(String functionName) {
    //        return this.client().selectFunction(this.dbName(), this.schema(), functionName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public KingbaseProcedure selectProcedure(String procedureName) {
    //        return this.client().selectProcedure(this.dbName(), this.schema(), procedureName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建过程
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void createProcedure(KingbaseProcedure procedure) {
    //        DBProcedureCreateParam<KingbaseProcedure> param = new DBProcedureCreateParam<>(this.dbName(), this.schema());
    //        param.setSchema(this.schema());
    //        param.setDbName(this.dbName());
    //        param.setProcedure(procedure);
    //        this.client().createProcedure(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改过程
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void alertProcedure(KingbaseProcedure procedure) {
    //        DBProcedureAlertParam<KingbaseProcedure> param = new DBProcedureAlertParam<>(this.dbName(), this.schema());
    //        param.setSchema(this.schema());
    //        param.setDbName(this.dbName());
    //        param.setProcedure(procedure);
    //        this.client().alertProcedure(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除过程
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void dropProcedure(KingbaseProcedure procedure) throws Exception {
    //        this.client().dropProcedure(procedure);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public KingbaseView selectView(String viewName) {
    //        return this.client().selectView(this.dbName(), this.schema(), viewName);
    //    }

    @Override
    public KingbaseTable selectTable(String tableName) {
        return this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建视图
    //     *
    //     * @param view 视图对象
    //     */
    //    public void createView(KingbaseView view) {
    //        DBViewCreateParam<KingbaseView> param = new DBViewCreateParam<>(view);
    //        param.setView(view);
    //        param.setSchema(this.schema());
    //        param.setDbName(this.dbName());
    //        this.client().createView(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改视图
    //     *
    //     * @param view 视图对象
    //     */
    //    public void alertView(KingbaseView view) {
    //        DBViewAlertParam<KingbaseView> param = new DBViewAlertParam<>(view);
    //        param.setView(view);
    //        param.setSchema(this.schema());
    //        param.setDbName(this.dbName());
    //        this.client().alertView(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除视图
    //     *
    //     * @param view 视图对象
    //     */
    //    public void dropView(KingbaseView view) {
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
    //    public List<KingbaseCheck> checks(String tableName) {
    //        return this.client().selectChecks(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表触发器列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表触发器列表
    //     */
    //    public List<KingbaseTrigger> triggers(String tableName) {
    //        return this.client().selectTriggers(DBTriggerSelectParam.of(this.dbName(), this.schema(), tableName));
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表列列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表列列表
    //     */
    //    public List<KingbaseColumn> columns(String tableName) {
    //        DBColumnSelectParam param = new DBColumnSelectParam(this.dbName(), this.schema(), tableName);
    //        param.setSchema(this.schema());
    //        param.setDbName(this.dbName());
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
    //    public List<KingbaseIndex> indexes(String tableName) {
    //        return this.client().selectIndexes(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表外键列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表外键列表
    //     */
    //    public List<KingbaseForeignKey> foreignKeys(String tableName) {
    //        return this.client().selectForeignKeys(this.dbName(), this.schema(), tableName);
    //    }

    /**
     * 查询单条记录
     *
     * @param param 查询记录参数
     * @return 记录
     */
    public KingbaseRecord selectRecord(DBRecordSelectParam<KingbaseColumn, KingbaseRecordPrimaryKey> param) {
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
    //    public KingbaseSequence selectSequence(String sequenceName) {
    //        return this.client().selectSequence(new DBSequenceSelectParam(this.dbName(), this.schema(), sequenceName));
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除序列
    //     *
    //     * @param sequence 序列对象
    //     */
    //    public void dropSequence(KingbaseSequence sequence) throws SQLException {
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
    //    public void createSequence(KingbaseSequence sequence) {
    //        DBSequenceCreateParam<KingbaseSequence> param = new DBSequenceCreateParam<>(this.dbName(), this.schema());
    //        param.setSequence(sequence);
    //        param.setSchema(this.schema());
    //        param.setDbName(this.dbName());
    //        this.client().createSequence(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改序列
    //     *
    //     * @param sequence 序列对象
    //     */
    //    public void alertSequence(KingbaseSequence sequence) {
    //        DBSequenceAlertParam<KingbaseSequence> param = new DBSequenceAlertParam<>(this.dbName(), this.schema());
    //        param.setSequence(sequence);
    //        param.setSchema(this.schema());
    //        param.setDbName(this.dbName());
    //        this.client().alertSequence(param);
    //    }

    /**
     * 创建方言的函数模型
     *
     * @return 函数模型
     */
    @Override
    public DBFunction newFunction() {
        KingbaseFunction function = new KingbaseFunction();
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
        KingbaseProcedure procedure = new KingbaseProcedure();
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
        KingbaseSequence sequence = new KingbaseSequence();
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
    public ShellDBTableTreeItem<?, ?, ShellKingbaseClient, ?> newTableNode(DBTable table) {
        return new ShellKingbaseTableTreeItem((KingbaseTable) table, this.getTreeView());
    }

    /**
     * 创建视图节点
     *
     * @param view 视图对象
     * @return 视图节点
     */
    @Override
    public ShellDBViewTreeItem<?, ?, ShellKingbaseClient, ?> newViewNode(DBView view) {
        return new ShellKingbaseViewTreeItem((KingbaseView) view, this.getTreeView());
    }

    /**
     * 创建方言的表模型
     *
     * @return 表模型
     */
    @Override
    public DBTable newTable() {
        KingbaseTable table = new KingbaseTable();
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
        KingbaseView view = new KingbaseView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public DBIndex newIndex() {
        return new KingbaseIndex();
    }

    @Override
    public DBTrigger newTrigger() {
        return new KingbaseTrigger();
    }

    @Override
    public DBType newType() {
        return new KingbaseTypeDefinition();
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
    public String createSequenceSql(DBSequenceCreateParam<?> param) {
        return DBSequenceCreateSqlGenerator.generateSqlSingle(param, KingbaseSequenceCreateSqlGenerator.class);
    }

    @Override
    public String alertSequenceSql(DBSequenceAlertParam<?> param) {
        return DBSequenceAlertSqlGenerator.generateSqlSingle(param, KingbaseSequenceAlertSqlGenerator.class);
    }

}
