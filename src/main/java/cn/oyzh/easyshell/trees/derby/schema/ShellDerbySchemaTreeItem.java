package cn.oyzh.easyshell.trees.derby.schema;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.generator.sequence.DerbySequenceAlertSqlGenerator;
import cn.oyzh.easyshell.derby.generator.sequence.DerbySequenceSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyIndex;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.easyshell.derby.object.DerbySchema;
import cn.oyzh.easyshell.derby.object.DerbySequence;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyTrigger;
import cn.oyzh.easyshell.derby.object.DerbyView;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.derby.ShellDerbyQueryUtil;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.derby.root.ShellDerbyRootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.derby.terminal.ShellDerbyTerminalTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.util.derby.ShellDerbyViewFactory;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.derby.view.ShellDerbyViewTreeItem;
import cn.oyzh.easyshell.trees.derby.table.ShellDerbyTableTreeItem;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;

/**
 * Derby 模式节点。
 * <p>
 * 与其它数据库一致，模式节点是 Derby 的作用域节点：对象分组、索引/触发器能力、
 * 表/视图的结构变更入口以及数据工作流都收敛在这里，连接根节点只负责模式列表。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDerbySchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, DerbySchema, ShellDerbyClient, ShellDerbyRootTreeItem> {

    /**
     * 构造模式节点
     *
     * @param value    模式
     * @param treeView 树视图
     */
    public ShellDerbySchemaTreeItem(DerbySchema value, RichTreeView treeView) {
        super(treeView, value);
        super.setSortable(false);
        super.setFilterable(true);
        this.setValue(new ShellDBScopeTreeItemValue(this, this::schema, SchemaSVGGlyph::new));
    }

    // 旧实现：模式名改由 ShellDBSchemaTreeItem#schema() 统一自报，原文注释保留待清理
//    /**
//     * 获取模式名称
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        return this.scopeName();
//    }

    /**
     * 更新模式节点名称
     *
     * @param name 新模式名称
     */
    public void setSchemaName(String name) {
        this.value().setName(name);
        this.refresh();
    }

    @Override
    protected List<TreeItem<?>> createGroupNodes() {
        List<TreeItem<?>> items = new ArrayList<>();
        items.add(new ShellDBTablesTreeItem<ShellDerbyClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellDerbyClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionsTreeItem<ShellDerbyClient>(this.getTreeView()));
        items.add(new ShellDBProceduresTreeItem<ShellDerbyClient>(this.getTreeView()));
        items.add(new ShellDBSequencesTreeItem<ShellDerbyClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellDerbyClient>(this.getTreeView()));
        items.add(new ShellDerbyTerminalTreeItem(this.getTreeView()));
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
//        this.parent().dropSchema(this.schema());
//        return true;
//    }

    @Override
    protected void onDropped() {
        super.onDropped();
        this.closeDB();
    }

    // 旧实现：直接调用 tabPane 关闭页签，已统一为父类 ShellDBSchemaTreeItem#onClosed 的 db 层模式关闭事件，原文注释保留待清理
//    @Override
//    protected void onClosed() {
//        this.parent().tabPane().closeSchemaTabs(this.schema());
//    }

    @Override
    public void editDB() {
        ShellDerbyViewFactory.updateSchema(this.value(), this.parent());
    }

//    @Override
//    protected void dump() {
//        ShellDerbyViewFactory.dumpData(this.client(), this.schema(), null, 1, 0);
//    }

    // 旧实现：与基类默认实现完全一致（只按作用域转发到数据页面），已由 ShellDBSchemaTreeItem#runSqlFile()/transportData() 提供，原文注释保留待清理
//    @Override
//    protected void runSqlFile() {
//        ShellDerbyViewFactory.runSqlFile(this.client(), this.schema());
//    }

//    @Override
//    protected void transportData() {
//        ShellDerbyViewFactory.transportData(this.connect(), this.schema());
//    }

    @Override
    public DBSequence newSequence() {
        DerbySequence sequence = new DerbySequence();
        sequence.setSchema(this.schema());
        return sequence;
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellDerbyClient, ?> newTableNode(DBTable table) {
        return new ShellDerbyTableTreeItem((DerbyTable) table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellDerbyClient, ?> newViewNode(DBView view) {
        return new ShellDerbyViewTreeItem((DerbyView) view, this.getTreeView());
    }

    @Override
    public DBIndex newIndex() {
        return new DerbyIndex();
    }

    /**
     * 克隆索引。
     * <p>
     * Derby 会把同表同列同唯一性的重复索引静默合并（目录只保留先创建的那个），
     * 克隆不会产生新索引。这里直接拒绝并提示，避免出现“克隆成功但索引不存在”的假象。
     *
     * @param index   索引
     * @param newName 新索引名称
     */
    @Override
    public void cloneIndex(DBIndex index, String newName) {
        throw new ShellException(
                "Derby merges duplicate indexes defined on the same columns; "
                        + "cloning an index would not create a new index, so cloning was cancelled");
    }

    @Override
    public DBTrigger newTrigger() {
        return new DerbyTrigger();
    }

    // ===== 序列设计页（公共 Controller / FXML）方言差异 =====

    @Override
    public boolean supportsSequenceOrder() {
        return false;
    }

    @Override
    public boolean supportsSequenceField(DBSequence sequence, ShellSequenceTarget.SequenceField field) {
        // Derby CREATE SEQUENCE 不支持 CACHE，界面不提供缓存字段，避免修改缓存值后不生效
        return field != ShellSequenceTarget.SequenceField.CACHE;
    }

    @Override
    public void applySequenceDefaults(DBSequence sequence) {
        sequence.setCurrentVal(BigInteger.ONE);
        sequence.setIncrementBy(BigInteger.ONE);
    }

    @Override
    public String createSequenceSql(DBSequenceCreateParam<?> param) {
        DerbySequence sequence = (DerbySequence) param.getSequence();
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        if (StringUtil.isBlank(sequence.getName())) {
            sequence.setName(param.getSequenceName());
        }
        return DerbySequenceSqlGenerator.create(sequence);
    }

    @Override
    public String alertSequenceSql(DBSequenceAlertParam<?> param) {
        return DBSequenceAlertSqlGenerator.generateSqlSingle(param, DerbySequenceAlertSqlGenerator.class);
    }

    // ===== 对象查询 =====

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public List<String> selectPrimaryKeys(String tableName) {
    //        return this.client().selectPrimaryKeys(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public DerbyRoutine selectFunction(String functionName) {
    //        return this.client().selectFunction(this.dbName(), this.schema(), functionName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public DerbyRoutine selectProcedure(String procedureName) {
    //        return this.client().selectProcedure(this.dbName(), this.schema(), procedureName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public DerbyView selectView(String viewName) {
    //        return this.client().selectView(this.dbName(), this.schema(), viewName);
    //    }

    @Override
    public DerbyTable selectTable(String tableName) {
        return this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public DerbySequence selectSequence(String sequenceName) {
    //        return this.client().selectSequence(new DBSequenceSelectParam(this.dbName(), this.schema(), sequenceName));
    //    }

    // ===== 分组节点 =====
    @Override
    public ShellDBTablesTreeItem<ShellDerbyClient> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    @Override
    public ShellDBViewsTreeItem<ShellDerbyClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    @Override
    public DBView newView() {
        DerbyView view = new DerbyView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public void bindViewCompletion(ShellQueryEditor editor) {
        ShellDerbyQueryUtil.bindCompletion(editor, this.client());
    }

    // 旧实现：函数/过程分组查找已由 ShellDBTreeItem#getFunctionTypeChild/#getProcedureTypeChild 统一提供，原文注释保留待清理

    // 旧实现：序列分组已由 ShellDBSchemaTreeItem#getSequenceTypeChild 统一提供，原文注释保留待清理

    // ===== 表结构变更 =====

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 创建表
    //     *
    //     * @param param 参数
    //     */
    //    public void createTable(DBTableCreateParam<?> param) {
    //        this.client().createTable(param);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    /**
    //     * 修改表
    //     *
    //     * @param param 参数
    //     */
    //    public void alterTable(DBTableAlertParam<?> param) {
    //        this.client().alertTable(param);
    //    }

    /**
     * 是否需要新建表
     *
     * @param table 表
     * @return 结果
     */
    public boolean isNewTable(DerbyTable table) {
        return table == null || StringUtil.isBlank(table.originalName());
    }

    // ===== 视图结构变更 =====

    /**
     * 创建视图
     *
     * @param param 参数
     */
    public void createView(DBViewCreateParam<DerbyView> param) {
        this.client().createView(param);
    }

    /**
     * 修改视图
     *
     * @param param 参数
     */
    public void alterView(DBViewAlertParam<DerbyView> param) {
        this.client().alertView(param);
    }

    /**
     * 修改视图
     *
     * @param view         视图
     * @param originalName 原视图名称
     */
    public void alterView(DerbyView view, String originalName) {
        view.setOriginalName(originalName);
        DBViewAlertParam<DerbyView> param = new DBViewAlertParam<>(view);
        param.setView(view);
        this.alterView(param);
    }

    // ===== 对象节点增量维护 =====

    /**
     * 新增表节点
     *
     * @param table 表对象
     */
    public void addTable(DerbyTable table) {
        ShellDBTablesTreeItem<ShellDerbyClient> group = this.getTableTypeChild();
        if (group != null) {
            group.addTable(table);
        }
    }

    /**
     * 新增视图节点
     *
     * @param view 视图对象
     */
    public void addView(DerbyView view) {
        ShellDBViewsTreeItem<ShellDerbyClient> group = this.getViewTypeChild();
        if (group != null) {
            group.addView(view);
        }
    }

    /**
     * 刷新表数量
     */
    public void refreshTableCount() {
        ShellDBTablesTreeItem<ShellDerbyClient> group = this.getTableTypeChild();
        if (group != null) {
            group.refreshCount();
        }
    }

    /**
     * 刷新视图数量
     */
    public void refreshViewCount() {
        ShellDBViewsTreeItem<ShellDerbyClient> group = this.getViewTypeChild();
        if (group != null) {
            group.refreshCount();
        }
    }

    /**
     * 新增或更新查询节点
     *
     * @param query 查询对象
     */
    public void upsertQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellDerbyClient> group = this.getQueryTypeChild();
        if (group != null) {
            group.upsertQuery(query);
        }
    }

    /**
     * 删除查询节点
     *
     * @param query 查询对象
     */
    public void removeQuery(ShellQuery query) {
        ShellDBQueriesTreeItem<ShellDerbyClient> group = this.getQueryTypeChild();
        if (group != null) {
            group.removeQuery(query);
        }
    }

    @Override
    public DBFunction newFunction() {
        DerbyRoutine function = new DerbyRoutine();
        function.setDbName(this.dbName());
        function.setSchema(this.schema());
        function.setType("FUNCTION");
        return function;
    }

    @Override
    public DBProcedure newProcedure() {
        DerbyRoutine procedure = new DerbyRoutine();
        procedure.setDbName(this.dbName());
        procedure.setSchema(this.schema());
        procedure.setType("PROCEDURE");
        return procedure;
    }
}
