package cn.oyzh.easyshell.trees.dameng.schema;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.check.DamengCheck;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.dameng.foreignKey.DamengForeignKey;
import cn.oyzh.easyshell.dameng.function.DamengFunction;
import cn.oyzh.easyshell.dameng.index.DamengIndex;
import cn.oyzh.easyshell.dameng.procedure.DamengProcedure;
import cn.oyzh.easyshell.dameng.record.DamengRecord;
import cn.oyzh.easyshell.dameng.record.DamengRecordPrimaryKey;
import cn.oyzh.easyshell.dameng.schema.DamengSchema;
import cn.oyzh.easyshell.dameng.sequence.DamengSequence;
import cn.oyzh.easyshell.dameng.table.DamengTable;
import cn.oyzh.easyshell.dameng.trigger.DamengTrigger;
import cn.oyzh.easyshell.dameng.type.DamengTypeDefinition;
import cn.oyzh.easyshell.dameng.view.DamengView;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
//import cn.oyzh.easyshell.event.dameng.ShellDamengEventUtil;
import cn.oyzh.easyshell.query.dameng.ShellDamengExecuteResult;
import cn.oyzh.easyshell.query.dameng.ShellDamengExplainResult;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProcedureGroupTreeItem;
import cn.oyzh.easyshell.trees.dameng.root.ShellDamengRootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequenceGroupTreeItem;
import cn.oyzh.easyshell.trees.dameng.table.ShellDamengTableTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTableGroupTreeItem;
import cn.oyzh.easyshell.trees.dameng.terminal.ShellDamengTerminalTreeItem;
import cn.oyzh.easyshell.trees.dameng.view.ShellDamengViewTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewGroupTreeItem;
import cn.oyzh.easyshell.trees.db.query.ShellDBQueryGroupTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.index.ShellIndexTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.trees.type.ShellTypesTreeItem;
import cn.oyzh.easyshell.util.dameng.ShellDamengViewFactory;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.fx.db.DBFunction;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBView;
import cn.oyzh.fx.db.DBTable;
import cn.oyzh.fx.db.DBProcedure;
import cn.oyzh.fx.db.DBSequence;
import cn.oyzh.fx.db.DBIndexs;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBTriggers;
import cn.oyzh.fx.db.DBTypeDefinition;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBTriggerSelectParam;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.param.DBRecordDeleteParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.param.DBTypeSelectParam;

/**
 * Dameng数据库树模式节点
 *
 * @author oyzh
 * @since 2026-09-02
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
        items.add(new ShellDBTableGroupTreeItem<ShellDamengClient>(this.getTreeView()));
        items.add(new ShellDBViewGroupTreeItem<ShellDamengClient>(this.getTreeView()));
        items.add(new ShellIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellTypesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionGroupTreeItem<ShellDamengClient>(this.getTreeView()));
        items.add(new ShellDBProcedureGroupTreeItem<ShellDamengClient>(this.getTreeView()));
        items.add(new ShellDBSequenceGroupTreeItem<ShellDamengClient>(this.getTreeView()));
        items.add(new ShellDBQueryGroupTreeItem<ShellDamengClient>(this.getTreeView()));
        items.add(new ShellDamengTerminalTreeItem(this.getTreeView()));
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
//        ShellDamengEventUtil.schemaDropped(this);
//    }

//    @Override
//    protected void onClosed() {
//        ShellDamengEventUtil.schemaClosed(this);
//    }

    @Override
    public void editDB() {
        ShellDamengViewFactory.updateSchema(this.value(), this.parent());
    }

//    @Override
//    protected void dump() {
//        ShellDamengViewFactory.dumpData(this.client(), this.schema(), null, 1);
//    }

    // 旧实现：与基类默认实现完全一致（只按作用域转发到数据页面），已由 ShellDBSchemaTreeItem#runSqlFile()/transportData() 提供，原文注释保留待清理
//    @Override
//    protected void runSqlFile() {
//        ShellDamengViewFactory.runSqlFile(this.client(), this.schema());
//    }

//    @Override
//    protected void transportData() {
//        ShellDamengViewFactory.transportData(this.connect(), this.schema());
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
    public ShellDBTableGroupTreeItem<ShellDamengClient> getTableTypeChild() {
        return this.child(ShellDBTableGroupTreeItem.class);
    }

    /**
     * 获取表节点列表
     *
     * @return 表节点列表
     */
    @Override
    public List<ShellDamengTableTreeItem> getTableChild() {
        List<ShellDamengTableTreeItem> list = new ArrayList<>();
        ShellDBTableGroupTreeItem<ShellDamengClient> typeChild = this.getTableTypeChild();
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
    @Override
    public ShellDBViewGroupTreeItem<ShellDamengClient> getViewTypeChild() {
        return this.child(ShellDBViewGroupTreeItem.class);
    }

    /**
     * 获取视图节点列表
     *
     * @return 视图节点列表
     */
    @Override
    public List<ShellDamengViewTreeItem> getViewChild() {
        List<ShellDamengViewTreeItem> list = new ArrayList<>();
        ShellDBViewGroupTreeItem<ShellDamengClient> typeChild = this.getViewTypeChild();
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
    @Override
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
    @Override
    public ShellDBFunctionGroupTreeItem<ShellDamengClient> getFunctionTypeChild() {
        return this.child(ShellDBFunctionGroupTreeItem.class);
    }

    /**
     * 获取函数节点列表
     *
     * @return 函数节点列表
     */
    @Override
    public List<ShellDBFunctionTreeItem<?>> getFunctionChild() {
        List<ShellDBFunctionTreeItem<?>> list = new ArrayList<>();
        ShellDBFunctionGroupTreeItem<ShellDamengClient> typeChild = this.getFunctionTypeChild();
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
    public ShellDBProcedureGroupTreeItem<ShellDamengClient> getProcedureTypeChild() {
        return this.child(ShellDBProcedureGroupTreeItem.class);
    }

    /**
     * 获取过程节点列表
     *
     * @return 过程节点列表
     */
    @Override
    public List<ShellDBProcedureTreeItem<?>> getProcedureChild() {
        List<ShellDBProcedureTreeItem<?>> list = new ArrayList<>();
        ShellDBProcedureGroupTreeItem<ShellDamengClient> typeChild = this.child(ShellDBProcedureGroupTreeItem.class);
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
    //    public void createTable(DamengTable table, DBColumns<DamengColumn> columns, DBIndexs<DamengIndex> indexes, DBForeignKeys<DamengForeignKey> foreignKeys, DBTriggers<DamengTrigger> triggers, DBChecks<DamengCheck> checks) {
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
    //    public DBTableCreateParam<DamengTable > createTableParam(DamengTable table, DBColumns<DamengColumn> columns, DBIndexs<DamengIndex> indexes, DBForeignKeys<DamengForeignKey> foreignKeys, DBTriggers<DamengTrigger> triggers, DBChecks<DamengCheck> checks) {
    //        DBTableCreateParam<DamengTable > param = new DBTableCreateParam<>(table);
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
    //    public void alterTable(DamengTable table, DBColumns<DamengColumn> columns, DBIndexs<DamengIndex> indexes, DBForeignKeys<DamengForeignKey> foreignKeys, DBTriggers<DamengTrigger> triggers, DBChecks<DamengCheck> checks) {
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
    //    public DBTableAlertParam<DamengTable> alterTableParam(DamengTable table, DBColumns<DamengColumn> columns, DBIndexs<DamengIndex> indexes, DBForeignKeys<DamengForeignKey> foreignKeys, DBTriggers<DamengTrigger> triggers, DBChecks<DamengCheck> checks) {
    //        DBTableAlertParam<DamengTable> param = new DBTableAlertParam<>(table);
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
    //        this.client().renameView(this.dbName(),this.schema(), oldViewName, newViewName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 重命名函数
    //     *
    //     * @param oldFunctionName 函数名称
    //     * @param newFunctionName 新函数名称
    //     */
    //    public void renameFunction(String oldFunctionName, String newFunctionName) {
    //        this.client().renameFunction(this.dbName(),this.schema(), oldFunctionName, newFunctionName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 重命名过程
    //     *
    //     * @param oldProcedureName 过程名称
    //     * @param newProcedureName 新过程名称
    //     */
    //    public void renameProcedure(String oldProcedureName, String newProcedureName) {
    //        this.client().renameProcedure(this.dbName(),this.schema(), oldProcedureName, newProcedureName);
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
    //    public DBQueryResults<ShellDamengExecuteResult> executeSql(String sql) {
    //        return this.client().executeSql(null, this.schema(), sql);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 执行单条sql
    //     *
    //     * @param sql sql语句
    //     * @return 执行结果
    //     */
    //    public ShellDamengExecuteResult executeSingleSql(String sql) {
    //        return this.client().executeSingleSql(this.dbName(),this.schema(), sql);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 解析sql
    //     *
    //     * @param sql sql语句
    //     * @return 解析结果
    //     */
    //    public DBQueryResults<ShellDamengExplainResult> explainSql(String sql) {
    //        return (DBQueryResults<ShellDamengExplainResult>) this.client().explainSql(this.dbName(), this.schema(), sql);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void createFunction(DamengFunction function) {
    //        DBFunctionCreateParam<DamengFunction> param = new DBFunctionCreateParam<>(null, this.schema());
    //        param.setFunction(function);
    //        param.setSchema(this.schema());
    //        this.client().createFunction(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void alertFunction(DamengFunction function) {
    //        DBFunctionAlertParam<DamengFunction> param = new DBFunctionAlertParam<>(null, this.schema());
    //        param.setFunction(function);
    //        param.setSchema(this.schema());
    //        this.client().alertFunction(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除函数
    //     *
    //     * @param function 函数对象
    //     */
    //    public void dropFunction(DamengFunction function) throws Exception {
    //        this.client().dropFunction(function);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public DamengFunction selectFunction(String functionName) {
    //        return this.client().selectFunction(this.dbName(), this.schema(), functionName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //   @Override
    //    public DamengProcedure selectProcedure(String procedureName) {
    //        return this.client().selectProcedure(this.dbName(), this.schema(), procedureName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建过程
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void createProcedure(DamengProcedure procedure) {
    //        DBProcedureCreateParam<DamengProcedure> param = new DBProcedureCreateParam<>(this.dbName(), this.schema());
    //        param.setProcedure(procedure);
    //        this.client().createProcedure(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改过程
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void alertProcedure(DamengProcedure procedure) {
    //        DBProcedureAlertParam<DamengProcedure> param = new DBProcedureAlertParam<>(this.dbName(), this.schema());
    //        param.setProcedure(procedure);
    //        this.client().alertProcedure(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除过程
    //     *
    //     * @param procedure 过程对象
    //     */
    //    public void dropProcedure(DamengProcedure procedure) throws Exception {
    //        this.client().dropProcedure(procedure);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public DamengView selectView(String viewName) {
    //        return this.client().selectView(this.dbName(), this.schema(), viewName);
    //    }

    @Override
    public DamengTable selectTable(String tableName) {
        return this.client().selectTable(this.dbName(), this.schema(), tableName);
    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建视图
    //     *
    //     * @param view 视图对象
    //     */
    //    public void createView(DamengView view) {
    //        DBViewCreateParam<DamengView> param = new DBViewCreateParam<DamengView>(view);
    //        param.setView(view);
    //        this.client().createView(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改视图
    //     *
    //     * @param view 视图对象
    //     */
    //    public void alertView(DamengView view) {
    //        DBViewAlertParam<DamengView> param = new DBViewAlertParam<DamengView>(view);
    //        param.setView(view);
    //        this.client().alertView(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除视图
    //     *
    //     * @param view 视图对象
    //     */
    //    public void dropView(DamengView view) {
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
    //        return this.client().existView(this.schema(), null, viewName);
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
    //    public List<DamengCheck> checks(String tableName) {
    //        return this.client().selectChecks(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表触发器列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表触发器列表
    //     */
    //    public List<DamengTrigger> triggers(String tableName) {
    //        return this.client().selectTriggers(DBTriggerSelectParam.of(this.dbName(), this.schema(), tableName));
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表列列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表列列表
    //     */
    //    public List<DamengColumn> columns(String tableName) {
    //        DBColumnSelectParam param = new DBColumnSelectParam(null, this.schema(), tableName);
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
    //    public List<DamengIndex> indexes(String tableName) {
    //        return this.client().selectIndexes(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 获取表外键列表
    //     *
    //     * @param tableName 表名称
    //     * @return 表外键列表
    //     */
    //    public List<DamengForeignKey> foreignKeys(String tableName) {
    //        return this.client().selectForeignKeys(this.dbName(), this.schema(), tableName);
    //    }

    /**
     * 查询单条记录
     *
     * @param param 查询记录参数
     * @return 记录
     */
    public DamengRecord selectRecord(DBRecordSelectParam<DamengColumn, DamengRecordPrimaryKey> param) {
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
    //    public DamengSequence selectSequence(String sequenceName) {
    //        return (DamengSequence) this.client().selectSequence(new DBSequenceSelectParam(this.dbName(), this.schema(), sequenceName));
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 删除序列
    //     *
    //     * @param sequence 序列对象
    //     */
    //    public void dropSequence(DamengSequence sequence) throws SQLException {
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
    //    public void createSequence(DamengSequence sequence) {
    //        DBSequenceCreateParam<DamengSequence> param = new DBSequenceCreateParam<>(this.dbName(), this.schema());
    //        param.setSequence(sequence);
    //        this.client().createSequence(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改序列
    //     *
    //     * @param sequence 序列对象
    //     */
    //    public void alertSequence(DamengSequence sequence) {
    //        DBSequenceAlertParam<DamengSequence> param = new DBSequenceAlertParam<>(this.dbName(), this.schema());
    //        param.setSequence(sequence);
    //        this.client().alertSequence(param);
    //    }

    /**
     * 创建方言的函数模型
     *
     * @return 函数模型
     */
    @Override
    public DBFunction newFunction() {
        DamengFunction function = new DamengFunction();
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
        DamengProcedure procedure = new DamengProcedure();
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
        DamengSequence sequence = new DamengSequence();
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
    public ShellDBTableTreeItem<?, ?, ShellDamengClient, ?> newTableNode(DBTable table) {
        return new ShellDamengTableTreeItem((DamengTable) table, this.getTreeView());
    }

    /**
     * 创建视图节点
     *
     * @param view 视图对象
     * @return 视图节点
     */
    @Override
    public ShellDBViewTreeItem<?, ?, ShellDamengClient, ?> newViewNode(DBView view) {
        return new ShellDamengViewTreeItem((DamengView) view, this.getTreeView());
    }

    /**
     * 创建方言的表模型
     *
     * @return 表模型
     */
    @Override
    public DBTable newTable() {
        DamengTable table = new DamengTable();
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
        DamengView view = new DamengView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public DBIndex newIndex() {
        return new DamengIndex();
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
    //        ShellTypesTreeItem typeChild = this.getTypeListChild();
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
    //    public ShellTypesTreeItem getTypeListChild() {
    //        return this.child(ShellTypesTreeItem.class);
    //    }

}
