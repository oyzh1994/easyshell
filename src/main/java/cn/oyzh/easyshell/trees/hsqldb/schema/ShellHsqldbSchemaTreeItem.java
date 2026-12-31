package cn.oyzh.easyshell.trees.hsqldb.schema;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.generator.sequence.HsqldbSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.hsqldb.generator.sequence.HsqldbSequenceSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbIndex;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSchema;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSequence;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTrigger;
import cn.oyzh.easyshell.hsqldb.object.HsqldbView;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbQueryUtil;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.hsqldb.root.ShellHsqldbRootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.terminal.ShellHsqldbTerminalTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbViewFactory;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.view.ShellHsqldbViewTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.table.ShellHsqldbTableTreeItem;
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
 * Hsqldb 模式节点。
 * <p>
 * 与其它数据库一致，模式节点是 Hsqldb 的作用域节点：对象分组、索引/触发器能力、
 * 表/视图的结构变更入口以及数据工作流都收敛在这里，连接根节点只负责模式列表。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbSchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, HsqldbSchema, ShellHsqldbClient, ShellHsqldbRootTreeItem> {

    /**
     * 构造模式节点
     *
     * @param value    模式
     * @param treeView 树视图
     */
    public ShellHsqldbSchemaTreeItem(HsqldbSchema value, RichTreeView treeView) {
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
        items.add(new ShellDBTablesTreeItem<ShellHsqldbClient>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellHsqldbClient>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellDBFunctionsTreeItem<ShellHsqldbClient>(this.getTreeView()));
        items.add(new ShellDBProceduresTreeItem<ShellHsqldbClient>(this.getTreeView()));
        items.add(new ShellDBSequencesTreeItem<ShellHsqldbClient>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellHsqldbClient>(this.getTreeView()));
        items.add(new ShellHsqldbTerminalTreeItem(this.getTreeView()));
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
        ShellHsqldbViewFactory.updateSchema(this.value(), this.parent());
    }

//    @Override
//    protected void dump() {
//        ShellHsqldbViewFactory.dumpData(this.client(), this.schema(), null, 1, 0);
//    }

    // 旧实现：与基类默认实现完全一致（只按作用域转发到数据页面），已由 ShellDBSchemaTreeItem#runSqlFile()/transportData() 提供，原文注释保留待清理
//    @Override
//    protected void runSqlFile() {
//        ShellHsqldbViewFactory.runSqlFile(this.client(), this.schema());
//    }

//    @Override
//    protected void transportData() {
//        ShellHsqldbViewFactory.transportData(this.connect(), this.schema());
//    }

    @Override
    public DBSequence newSequence() {
        HsqldbSequence sequence = new HsqldbSequence();
        sequence.setSchema(this.schema());
        return sequence;
    }

    @Override
    public ShellDBTableTreeItem<?, ?, ShellHsqldbClient, ?> newTableNode(DBTable table) {
        return new ShellHsqldbTableTreeItem((HsqldbTable) table, this.getTreeView());
    }

    @Override
    public ShellDBViewTreeItem<?, ?, ShellHsqldbClient, ?> newViewNode(DBView view) {
        return new ShellHsqldbViewTreeItem((HsqldbView) view, this.getTreeView());
    }

    @Override
    public DBIndex newIndex() {
        return new HsqldbIndex();
    }

    @Override
    public DBTrigger newTrigger() {
        return new HsqldbTrigger();
    }

    // ===== 序列设计页（公共 Controller / FXML）方言差异 =====

    @Override
    public boolean supportsSequenceOrder() {
        return false;
    }

    @Override
    public boolean supportsSequenceField(DBSequence sequence, ShellSequenceTarget.SequenceField field) {
        // HSQLDB 2.x 的 CREATE/ALTER SEQUENCE 不支持 CACHE 子句，禁用缓存字段避免填写后被忽略
        return field != ShellSequenceTarget.SequenceField.CACHE;
    }

    @Override
    public void applySequenceDefaults(DBSequence sequence) {
        sequence.setCurrentVal(BigInteger.ONE);
        sequence.setIncrementBy(BigInteger.ONE);
    }

    @Override
    public String createSequenceSql(DBSequenceCreateParam<?> param) {
        HsqldbSequence sequence = (HsqldbSequence) param.getSequence();
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        if (StringUtil.isBlank(sequence.getName())) {
            sequence.setName(param.getSequenceName());
        }
        return HsqldbSequenceSqlGenerator.create(sequence);
    }

    @Override
    public String alertSequenceSql(DBSequenceAlertParam<?> param) {
        return DBSequenceAlertSqlGenerator.generateSqlSingle(param, HsqldbSequenceAlertSqlGenerator.class);
    }

    // ===== 对象查询 =====

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public List<String> selectPrimaryKeys(String tableName) {
    //        return this.client().selectPrimaryKeys(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public HsqldbRoutine selectFunction(String functionName) {
    //        return this.client().selectFunction(this.dbName(), this.schema(), functionName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public HsqldbRoutine selectProcedure(String procedureName) {
    //        return this.client().selectProcedure(this.dbName(), this.schema(), procedureName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public HsqldbView selectView(String viewName) {
    //        return this.client().selectView(this.dbName(), this.schema(), viewName);
    //    }

    @Override
    public HsqldbTable selectTable(String tableName) {
        return this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public HsqldbSequence selectSequence(String sequenceName) {
    //        return this.client().selectSequence(new DBSequenceSelectParam(this.dbName(), this.schema(), sequenceName));
    //    }

    // ===== 分组节点 =====
    @Override
    public ShellDBTablesTreeItem<ShellHsqldbClient> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    @Override
    public ShellDBViewsTreeItem<ShellHsqldbClient> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    @Override
    public DBView newView() {
        HsqldbView view = new HsqldbView();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    @Override
    public void bindViewCompletion(ShellQueryEditor editor) {
        ShellHsqldbQueryUtil.bindCompletion(editor, this.client());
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
    public boolean isNewTable(HsqldbTable table) {
        return table == null || StringUtil.isBlank(table.originalName());
    }

    // ===== 视图结构变更 =====

    /**
     * 创建视图
     *
     * @param param 参数
     */
    public void createView(DBViewCreateParam<HsqldbView> param) {
        this.client().createView(param);
    }

    /**
     * 修改视图
     *
     * @param param 参数
     */
    public void alterView(DBViewAlertParam<HsqldbView> param) {
        this.client().alertView(param);
    }

    /**
     * 修改视图
     *
     * @param view         视图
     * @param originalName 原视图名称
     */
    public void alterView(HsqldbView view, String originalName) {
        view.setOriginalName(originalName);
        DBViewAlertParam<HsqldbView> param = new DBViewAlertParam<>(view);
        param.setView(view);
        this.alterView(param);
    }

    // ===== 对象节点增量维护 =====

    /**
     * 新增表节点
     *
     * @param table 表对象
     */
    public void addTable(HsqldbTable table) {
        ShellDBTablesTreeItem<ShellHsqldbClient> group = this.getTableTypeChild();
        if (group != null) {
            group.addTable(table);
        }
    }

    /**
     * 新增视图节点
     *
     * @param view 视图对象
     */
    public void addView(HsqldbView view) {
        ShellDBViewsTreeItem<ShellHsqldbClient> group = this.getViewTypeChild();
        if (group != null) {
            group.addView(view);
        }
    }

    /**
     * 刷新表数量
     */
    public void refreshTableCount() {
        ShellDBTablesTreeItem<ShellHsqldbClient> group = this.getTableTypeChild();
        if (group != null) {
            group.refreshCount();
        }
    }

    /**
     * 刷新视图数量
     */
    public void refreshViewCount() {
        ShellDBViewsTreeItem<ShellHsqldbClient> group = this.getViewTypeChild();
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
        ShellDBQueriesTreeItem<ShellHsqldbClient> group = this.getQueryTypeChild();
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
        ShellDBQueriesTreeItem<ShellHsqldbClient> group = this.getQueryTypeChild();
        if (group != null) {
            group.removeQuery(query);
        }
    }

    @Override
    public DBFunction newFunction() {
        HsqldbRoutine function = new HsqldbRoutine();
        function.setDbName(this.dbName());
        function.setSchema(this.schema());
        function.setType("FUNCTION");
        return function;
    }

    @Override
    public DBProcedure newProcedure() {
        HsqldbRoutine procedure = new HsqldbRoutine();
        procedure.setDbName(this.dbName());
        procedure.setSchema(this.schema());
        procedure.setType("PROCEDURE");
        return procedure;
    }
}
