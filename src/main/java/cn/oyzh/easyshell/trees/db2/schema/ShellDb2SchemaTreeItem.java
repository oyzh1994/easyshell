package cn.oyzh.easyshell.trees.db2.schema;

import cn.oyzh.common.thread.Task;
import cn.oyzh.common.thread.TaskBuilder;
import cn.oyzh.easyshell.db.index.ShellSelectIndexParam;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.check.Db2Check;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.column.Db2Columns;
import cn.oyzh.easyshell.db2.column.Db2SelectColumnParam;
import cn.oyzh.easyshell.db2.foreignKey.Db2ForeignKey;
import cn.oyzh.easyshell.db2.function.Db2AlertFunctionParam;
import cn.oyzh.easyshell.db2.function.Db2CreateFunctionParam;
import cn.oyzh.easyshell.db2.index.Db2Index;
import cn.oyzh.easyshell.db2.function.Db2Function;
import cn.oyzh.easyshell.db2.procedure.Db2AlertProcedureParam;
import cn.oyzh.easyshell.db2.procedure.Db2CreateProcedureParam;
import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
import cn.oyzh.easyshell.db2.record.Db2DeleteRecordParam;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.db2.record.Db2SelectRecordParam;
import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.db2.sequence.Db2AlertSequenceParam;
import cn.oyzh.easyshell.db2.sequence.Db2CreateSequenceParam;
import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
import cn.oyzh.easyshell.db2.table.Db2AlertTableParam;
import cn.oyzh.easyshell.db2.table.Db2CreateTableParam;
import cn.oyzh.easyshell.db2.table.Db2Table;
import cn.oyzh.easyshell.db2.trigger.Db2Trigger;
import cn.oyzh.easyshell.db2.view.Db2AlertViewParam;
import cn.oyzh.easyshell.db2.view.Db2CreateViewParam;
import cn.oyzh.easyshell.db2.view.Db2View;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.db2.ShellDb2EventUtil;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.trigger.ShellSelectTriggerParam;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.db.type.ShellSelectTypeParam;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.trees.type.ShellTypesTreeItem;
import cn.oyzh.fx.db.DBTypeDefinition;
import cn.oyzh.easyshell.db2.type.Db2TypeDefinition;
import cn.oyzh.easyshell.trees.trigger.ShellTriggersTreeItem;
import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
import cn.oyzh.easyshell.query.db2.ShellDb2ExplainResult;
import cn.oyzh.easyshell.trees.index.ShellIndexTreeItem;
import cn.oyzh.easyshell.trees.index.ShellIndexesTreeItem;
import cn.oyzh.easyshell.trees.db2.ShellDb2TreeItem;
import cn.oyzh.easyshell.trees.db2.function.ShellDb2FunctionTreeItem;
import cn.oyzh.easyshell.trees.db2.function.ShellDb2FunctionsTreeItem;
import cn.oyzh.easyshell.trees.db2.procedure.ShellDb2ProcedureTreeItem;
import cn.oyzh.easyshell.trees.db2.procedure.ShellDb2ProceduresTreeItem;
import cn.oyzh.easyshell.trees.db2.query.ShellDb2QueriesTreeItem;
import cn.oyzh.easyshell.trees.db2.root.ShellDb2RootTreeItem;
import cn.oyzh.easyshell.trees.db2.sequence.ShellDb2SequencesTreeItem;
import cn.oyzh.easyshell.trees.db2.table.ShellDb2TableTreeItem;
import cn.oyzh.easyshell.trees.db2.table.ShellDb2TablesTreeItem;
import cn.oyzh.easyshell.trees.db2.terminal.ShellDb2TerminalTreeItem;
import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewTreeItem;
import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewsTreeItem;
import cn.oyzh.easyshell.util.db2.ShellDb2ViewFactory;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.menu.MenuItemManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Db2数据库树模式节点
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2SchemaTreeItem extends ShellDb2TreeItem<ShellDb2SchemaTreeItemValue> implements ShellIndexTarget, ShellTriggerTarget, ShellTypeTarget {

    /**
     * 当前值
     */
    private final Db2Schema value;

    /**
     * 获取模式值
     *
     * @return 模式值
     */
    public Db2Schema value() {
        return value;
    }

    /**
     * 构造Db2数据库树模式节点
     *
     * @param database 模式
     * @param treeView 树视图
     */
    public ShellDb2SchemaTreeItem(Db2Schema database, RichTreeView treeView) {
        super(treeView);
        super.setSortable(false);
        super.setFilterable(true);
        this.value = database;
        this.setValue(new ShellDb2SchemaTreeItemValue(this));
    }

    @Override
    public ShellDb2RootTreeItem parent() {
        return (ShellDb2RootTreeItem) super.parent();
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String schema() {
        return this.value.getName();
    }

    /**
     * 获取用户名
     *
     * @return 用户名
     */
    public String userName() {
        return this.info().getUser();
    }

    @Override
    public List<MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        if (!this.isChildEmpty()) {
            FXMenuItem closeSchema = MenuItemHelper.closeSchema(this::closeDB);
            items.add(closeSchema);
        }
        FXMenuItem editSchema = MenuItemHelper.editSchema(this::editDB);
        items.add(editSchema);
        FXMenuItem deleteSchema = MenuItemHelper.deleteSchema(this::delete);
        items.add(deleteSchema);
        items.add(MenuItemManager.getSeparatorMenuItem());
        FXMenuItem dumpData = MenuItemHelper.dumpData(this::dump);
        items.add(dumpData);
        FXMenuItem runSqlFile = MenuItemHelper.runSqlFile(this::runSqlFile);
        items.add(runSqlFile);
        FXMenuItem transportData = MenuItemHelper.transportData(this::transportData);
        items.add(transportData);
        return items;
    }

    /**
     * 运行sql文件
     */
    private void runSqlFile() {
        ShellDb2ViewFactory.runSqlFile(this.client(), this.schema());
    }

    /**
     * 传输数据
     */
    private void transportData() {
        ShellDb2ViewFactory.transportData(this.info(), this.schema());
    }

    /**
     * 转储
     */
    private void dump() {
        ShellDb2ViewFactory.dumpData(this.client(), this.schema(), null, 1);
    }

    @Override
    public void delete() {
        Task task = TaskBuilder.newBuilder()
                .onStart(() -> {
                    if (MessageBox.confirm(ShellI18nHelper.confirmDeleteSchema(this.schema()), this.getWindow())) {
                        if (this.parent().dropSchema(this.schema())) {
                            ShellDb2EventUtil.schemaDropped(this);
                            super.remove();
                        } else {
                            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                        }
                    }
                })
                .onSuccess(super::refresh)
                .build();
        super.startWaiting(task);
    }

    /**
     * 编辑数据库
     */
    public void editDB() {
        ShellDb2ViewFactory.updateSchema(this.value, this.parent());
    }

    /**
     * 关闭数据库
     */
    public void closeDB() {
        this.clearChild();
        this.collapse();
        this.setLoaded(false);
        ShellDb2EventUtil.schemaClosed(this);
    }

    @Override
    public void loadChild() {
        if (!this.isLoading() && !this.isLoaded()) {
            this.setLoaded(true);
            this.setLoading(true);
            Task task = TaskBuilder.newBuilder()
                    .onStart(() -> {
                        List<TreeItem<?>> typeItems = new ArrayList<>();
                        typeItems.add(new ShellDb2TablesTreeItem(this.getTreeView()));
                        typeItems.add(new ShellDb2ViewsTreeItem(this.getTreeView()));
                        typeItems.add(new ShellIndexesTreeItem(this.getTreeView(), this));
                        typeItems.add(new ShellTriggersTreeItem(this.getTreeView(), this));
                        typeItems.add(new ShellTypesTreeItem(this.getTreeView(), this));
                        typeItems.add(new ShellDb2FunctionsTreeItem(this.getTreeView()));
                        typeItems.add(new ShellDb2ProceduresTreeItem(this.getTreeView()));
                        typeItems.add(new ShellDb2SequencesTreeItem(this.getTreeView()));
                        typeItems.add(new ShellDb2QueriesTreeItem(this.getTreeView()));
                        typeItems.add(new ShellDb2TerminalTreeItem(this.getTreeView()));
                        super.setChild(typeItems);
                    })
                    .onSuccess(this::expend)
                    .onError(ex -> {
                        this.setLoaded(false);
                        MessageBox.error(ex.getMessage(), this.getWindow());
                    })
                    .onFinish(() -> this.setLoading(false))
                    .build();
            super.startWaiting(task);
        }

    }

    /**
     * 获取表类型子节点
     *
     * @return 表类型子节点
     */
    public ShellDb2TablesTreeItem getTableTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellDb2TablesTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取表节点列表
     *
     * @return 表节点列表
     */
    public List<ShellDb2TableTreeItem> getTableChild() {
        List<ShellDb2TableTreeItem> list = new ArrayList<>();
        for (RichTreeItem<?> child : this.getTableTypeChild().richChildren()) {
            if (child instanceof ShellDb2TableTreeItem treeItem) {
                list.add(treeItem);
            }
        }
        return list;
    }

    /**
     * 获取查询类型子节点
     *
     * @return 查询类型子节点
     */
    public ShellDb2QueriesTreeItem getQueryTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellDb2QueriesTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取函数类型子节点
     *
     * @return 函数类型子节点
     */
    public ShellDb2FunctionsTreeItem getFunctionTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellDb2FunctionsTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取函数节点列表
     *
     * @return 函数节点列表
     */
    public List<ShellDb2FunctionTreeItem> getFunctionChild() {
        List<ShellDb2FunctionTreeItem> list = new ArrayList<>();
        for (RichTreeItem<?> child : this.getFunctionTypeChild().richChildren()) {
            if (child instanceof ShellDb2FunctionTreeItem treeItem) {
                list.add(treeItem);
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
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellDb2ProceduresTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取过程节点列表
     *
     * @return 过程节点列表
     */
    public List<ShellDb2ProcedureTreeItem> getProcedureChild() {
        List<ShellDb2ProcedureTreeItem> list = new ArrayList<>();
        for (RichTreeItem<?> child : this.getProcedureTypeChild().richChildren()) {
            if (child instanceof ShellDb2ProcedureTreeItem treeItem) {
                list.add(treeItem);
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
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellDb2ViewsTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取视图节点列表
     *
     * @return 视图节点列表
     */
    public List<ShellDb2ViewTreeItem> getViewChild() {
        List<ShellDb2ViewTreeItem> list = new ArrayList<>();
        for (RichTreeItem<?> child : this.getViewTypeChild().richChildren()) {
            if (child instanceof ShellDb2ViewTreeItem treeItem) {
                list.add(treeItem);
            }
        }
        return list;
    }

    /**
     * 获取索引类型子节点
     *
     * @return 索引类型子节点
     */
    public ShellIndexesTreeItem getIndexTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellIndexesTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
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
            for (RichTreeItem<?> child : typeChild.richChildren()) {
                if (child instanceof ShellIndexTreeItem treeItem) {
                    list.add(treeItem);
                }
            }
        }
        return list;
    }

    public ShellDb2SequencesTreeItem getSequenceTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellDb2SequencesTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    /**
     * 获取db客户端
     *
     * @return db客户端
     */
    public ShellDb2Client client() {
        return this.parent().client();
    }

    /**
     * 获取db信息
     *
     * @return db信息
     */
    public ShellConnect info() {
        return this.parent().connect();
    }

    // [已停用] 旧的数量查询实现（保留备用）
//    /**
//     * 获取表数量
//     *
//     * @return 表数量
//     */
//    public int tableSize() {
//        return this.client().tableSize(this.schema());
//    }

    // [已停用] 旧的数量查询实现（保留备用）
//    /**
//     * 获取视图数量
//     *
//     * @return 视图数量
//     */
//    public int viewSize() {
//        return this.client().viewSize(this.schema());
//    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String infoName() {
        return this.info().getName();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    @Override
    public String connectName() {
        return this.info().getName();
    }

    @Override
    public void onPrimaryDoubleClick() {
        if (!this.isLoaded()) {
            this.loadChild();
        } else {
            super.onPrimaryDoubleClick();
        }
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
    public void createTable(Db2Table table, Db2Columns columns, DBObjects<Db2Index> indexes, DBObjects<Db2ForeignKey> foreignKeys, DBObjects<Db2Trigger> triggers, DBObjects<Db2Check> checks) {
        Db2CreateTableParam param = new Db2CreateTableParam();
        param.setTable(table);
        param.setChecks(checks);
        param.setColumns(columns);
        param.setIndexes(indexes);
        param.setTriggers(triggers);
        param.setForeignKeys(foreignKeys);
        this.client().createTable(param);
    }

    /**
     * 创建表
     *
     * @param param 创建表参数
     */
    public void createTable(Db2CreateTableParam param) {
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
    public Db2CreateTableParam createTableParam(Db2Table table, Db2Columns columns, DBObjects<Db2Index> indexes, DBObjects<Db2ForeignKey> foreignKeys, DBObjects<Db2Trigger> triggers, DBObjects<Db2Check> checks) {
        Db2CreateTableParam param = new Db2CreateTableParam();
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
    public void alterTable(Db2Table table, Db2Columns columns, DBObjects<Db2Index> indexes, DBObjects<Db2ForeignKey> foreignKeys, DBObjects<Db2Trigger> triggers, DBObjects<Db2Check> checks) {
        Db2AlertTableParam param = new Db2AlertTableParam();
        param.setTable(table);
        param.setChecks(checks);
        param.setColumns(columns);
        param.setIndexes(indexes);
        param.setTriggers(triggers);
        param.setForeignKeys(foreignKeys);
        param.setPrimaryKeys(this.selectePrimaryKeys(table.getName()));
        param.setExistAutoIncrement(this.existAutoIncrement(table.getName()));
        this.client().alertTable(param);
    }

    /**
     * 修改表
     *
     * @param param 修改表参数
     */
    public void alterTable(Db2AlertTableParam param) {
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
    public Db2AlertTableParam alterTableParam(Db2Table table, Db2Columns columns, DBObjects<Db2Index> indexes, DBObjects<Db2ForeignKey> foreignKeys, DBObjects<Db2Trigger> triggers, DBObjects<Db2Check> checks) {
        Db2AlertTableParam param = new Db2AlertTableParam();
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
        this.client().renameTable(this.schema(), oldTableName, newTableName);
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

    //    /**
    //     * 重命名事件
    //     *
    //     * @param oldEventName 事件名称
    //     * @param newEventName 新事件名称
    //     */
    //    public void renameEvent(String oldEventName, String newEventName) {
    //        this.client().renameEvent(this.dbName(), oldEventName, newEventName);
    //    }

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
        this.client().clearTable(this.schema(), tableName);
    }

    /**
     * 截断表
     *
     * @param tableName 表名称
     */
    public void truncateTable(String tableName) {
        this.client().truncateTable(this.schema(), tableName);
    }

    /**
     * 删除表
     *
     * @param tableName 表名称
     */
    public void dropTable(String tableName) {
        this.client().dropTable(this.schema(), tableName);
    }

    /**
     * 执行sql
     *
     * @param sql sql语句
     * @return 执行结果
     */
    public DBQueryResults<ShellDb2ExecuteResult> executeSql(String sql) {
        return this.client().executeSql(this.schema(), sql);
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
        return this.client().explainSql(this.schema(), sql);
    }

    /**
     * 创建函数
     *
     * @param function 函数
     */
    public void createFunction(Db2Function function) {
        Db2CreateFunctionParam param = new Db2CreateFunctionParam();
        param.setFunction(function);
        param.setSchema(this.schema());
        this.client().createFunction(param);
    }

    /**
     * 修改函数
     *
     * @param function 函数
     */
    public void alertFunction(Db2Function function) {
        Db2AlertFunctionParam param = new Db2AlertFunctionParam();
        param.setFunction(function);
        param.setSchema(this.schema());
        this.client().alertFunction(param);
    }

    /**
     * 删除函数
     *
     * @param function 函数
     */
    public void dropFunction(Db2Function function) {
        this.client().dropFunction(function);
    }

    /**
     * 查询过程
     *
     * @param procedureName 过程名称
     * @return 过程
     */
    public Db2Procedure selectProcedure(String procedureName) {
        return this.client().selectProcedure(this.schema(), procedureName);
    }

    /**
     * 创建过程
     *
     * @param procedure 过程
     */
    public void createProcedure(Db2Procedure procedure) {
        Db2CreateProcedureParam param = new Db2CreateProcedureParam();
        param.setSchema(this.schema());
        param.setProcedure(procedure);
        this.client().createProcedure(param);
    }

    /**
     * 修改过程
     *
     * @param procedure 过程
     */
    public void alertProcedure(Db2Procedure procedure) {
        Db2AlertProcedureParam param = new Db2AlertProcedureParam();
        param.setSchema(this.schema());
        param.setProcedure(procedure);
        this.client().alertProcedure(param);
    }

    /**
     * 删除过程
     *
     * @param procedure 过程
     */
    public void dropProcedure(Db2Procedure procedure) {
        this.client().dropProcedure(procedure);
    }

    /**
     * 查询函数
     *
     * @param functionName 函数名称
     * @return 函数
     */
    public Db2Function selectFunction(String functionName) {
        return this.client().selectFunction(this.schema(), functionName);
    }

    /**
     * 查询视图
     *
     * @param viewName 视图名称
     * @return 视图
     */
    public Db2View selectView(String viewName) {
        return this.client().selectView(this.schema(), viewName);
    }

    /**
     * 查询表
     *
     * @param tableName 表名称
     * @return 表
     */
    public Db2Table selectTable(String tableName) {
        return this.client().selectTable(this.schema(), tableName);
    }

    /**
     * 创建视图
     *
     * @param view 视图
     */
    public void createView(Db2View view) {
        Db2CreateViewParam param = new Db2CreateViewParam();
        param.setView(view);
        param.setSchema(this.schema());
        this.client().createView(param);
    }

    /**
     * 修改视图
     *
     * @param view 视图
     */
    public void alertView(Db2View view) {
        Db2AlertViewParam param = new Db2AlertViewParam();
        param.setView(view);
        param.setSchema(this.schema());
        this.client().alertView(param);
    }

    /**
     * 删除视图
     *
     * @param view 视图
     */
    public void dropView(Db2View view) {
        this.client().dropView(view);
    }

    /**
     * 判断视图是否存在
     *
     * @param viewName 视图名称
     * @return 是否存在
     */
    public boolean existView(String viewName) {
        return this.client().existView(this.schema(), viewName);
    }

    /**
     * 查询索引
     *
     * @param indexName 索引名称
     * @return 索引
     */
    public Db2Index selectIndex(String indexName) {
        return this.client().selectIndex(this.schema(), indexName);
    }

    @Override
    public String selectIndexDefinition(String indexName) {
        return this.client().selectIndexDefinition(this.schema(), indexName);
    }

    @Override
    public void executeIndexSql(List<String> sqlList) {
        this.client().executeIndexSql(this.schema(), sqlList);
    }

    @Override
    public boolean existIndex(String indexName) {
        return this.client().existIndex(this.schema(), indexName);
    }

    @Override
    public String indexScope() {
        return this.schema();
    }

    @Override
    public List<? extends DBIndex> selectIndexes() {
        return this.client().selectSchemaIndexes(new ShellSelectIndexParam(this.schema()));
    }

    @Override
    public void dropIndex(String indexName, String tableName) {
        Db2Index index = new Db2Index();
        index.setSchema(this.schema());
        index.setName(indexName);
        this.client().dropIndex(index);
    }

    @Override
    public DBIndex newIndex() {
        Db2Index index = new Db2Index();
        index.setSchema(this.schema());
        return index;
    }

    @Override
    public void reloadIndexes() {
        ShellIndexesTreeItem typeChild = this.getIndexTypeChild();
        if (typeChild == null) {
            return;
        }
        if (typeChild.isLoaded()) {
            typeChild.reloadChild();
        } else {
            typeChild.refresh();
        }
    }

    @Override
    public boolean itemVisible() {
        return this.isVisible();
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
     * 获取数据库方言
     *
     * @return 数据库方言
     */
    @Override
    public DBDialect dialect() {
        return this.client().dialect();
    }

    /**
     * 删除记录
     *
     * @param param 删除记录参数
     * @return 影响行数
     */
    public int deleteRecord(Db2DeleteRecordParam param) {
        return this.client().deleteRecord(param);
    }

    /**
     * 查询检查约束
     *
     * @param tableName 表名称
     * @return 检查约束列表
     */
    public List<Db2Check> checks(String tableName) {
        return this.client().selectChecks(this.schema(), tableName);
    }

    /**
     * 查询触发器
     *
     * @param tableName 表名称
     * @return 触发器列表
     */
    public List<Db2Trigger> triggers(String tableName) {
        return this.client().selectTriggers(this.schema(), tableName);
    }

    /**
     * 查询列
     *
     * @param tableName 表名称
     * @return 列列表
     */
    public List<Db2Column> columns(String tableName) {
        Db2SelectColumnParam param = new Db2SelectColumnParam();
        param.setSchema(this.schema());
        param.setTableName(tableName);
        return this.client().selectColumns(param);
    }

    /**
     * 查询索引
     *
     * @param tableName 表名称
     * @return 索引列表
     */
    public List<Db2Index> indexes(String tableName) {
        return this.client().indexes(this.schema(), tableName);
    }

    /**
     * 查询外键
     *
     * @param tableName 表名称
     * @return 外键列表
     */
    public List<Db2ForeignKey> foreignKeys(String tableName) {
        return this.client().selectForeignKeys(this.schema(), tableName);
    }

    /**
     * 查询记录
     *
     * @param param 查询记录参数
     * @return 记录
     */
    public Db2Record selectRecord(Db2SelectRecordParam param) {
        return this.client().selectRecord(param);
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect connect() {
        return this.client().getShellConnect();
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

    public void cloneSequence(String sequenceName, String newSequenceName) {
        this.client().cloneSequence(this.schema(), sequenceName, newSequenceName);
    }

    public Db2Sequence selectSequence(String sequenceName) {
        return this.client().selectSequence(this.schema(), sequenceName);
    }

    public void dropSequence(Db2Sequence sequence) {
        this.client().dropSequence(sequence);
    }

    public void renameSequence(String oldSequenceName, String newSequenceName) {
        this.client().renameSequence(this.schema(), oldSequenceName, newSequenceName);
    }

    public void createSequence(Db2Sequence sequence) {
        Db2CreateSequenceParam param = new Db2CreateSequenceParam();
        param.setSequence(sequence);
        param.setSchema(this.schema());
        this.client().createSequence(param);
    }

    public void alertSequence(Db2Sequence sequence) {
        Db2AlertSequenceParam param = new Db2AlertSequenceParam();
        param.setSequence(sequence);
        param.setSchema(this.schema());
        this.client().alertSequence(param);
    }

    @Override
    public String triggerScope() {
        return this.indexScope();
    }

    @Override
    public List<? extends DBTrigger> selectTriggers() {
        return this.client().selectSchemaTriggers(new ShellSelectTriggerParam(this.schema()));
    }

    @Override
    public String selectTriggerDefinition(String triggerName) {
        return this.client().selectTriggerDefinition(this.schema(), triggerName);
    }

    @Override
    public void executeTriggerSql(List<String> sqlList) {
        this.client().executeTriggerSql(this.schema(), sqlList);
    }

    @Override
    public boolean existTrigger(String triggerName) {
        return this.client().existTrigger(this.schema(), triggerName);
    }

    @Override
    public void dropTrigger(String triggerName, String tableName) {
        this.client().dropTrigger(this.schema(), triggerName, tableName);
    }

    @Override
    public DBTrigger newTrigger() {
        return new Db2Trigger();
    }

    @Override
    public void reloadTriggers() {
        ShellTriggersTreeItem typeChild = this.getTriggerTypeChild();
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
     * 获取触发器类型子节点
     *
     * @return 触发器类型子节点
     */
    public ShellTriggersTreeItem getTriggerTypeChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellTriggersTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }

    @Override
    public String typeScope() {
        return this.indexScope();
    }

    @Override
    public List<? extends DBTypeDefinition> selectTypes() {
        return this.client().selectSchemaTypes(new ShellSelectTypeParam(this.indexScope()));
    }

    @Override
    public String selectTypeDefinition(String typeName) {
        return this.client().selectTypeDefinition(this.indexScope(), typeName);
    }

    @Override
    public void executeTypeSql(List<String> sqlList) {
        this.client().executeTypeSql(this.indexScope(), sqlList);
    }

    @Override
    public boolean existType(String typeName) {
        return this.client().existType(this.indexScope(), typeName);
    }

    @Override
    public void dropType(String typeName, String objectType) {
        this.client().dropType(this.indexScope(), typeName, objectType);
    }

    @Override
    public DBTypeDefinition newType() {
        return new Db2TypeDefinition();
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
     * 获取类型（自定义类型）类型子节点
     *
     * @return 类型子节点
     */
    public ShellTypesTreeItem getTypeListChild() {
        for (RichTreeItem<?> child : this.richChildren()) {
            if (child instanceof ShellTypesTreeItem treeItem) {
                return treeItem;
            }
        }
        return null;
    }
}
