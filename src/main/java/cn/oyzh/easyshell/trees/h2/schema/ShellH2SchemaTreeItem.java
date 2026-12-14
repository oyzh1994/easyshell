package cn.oyzh.easyshell.trees.h2.schema;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.generator.sequence.H2SequenceSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.h2.ShellH2QueryUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.value.ShellDBScopeTreeItemValue;
import cn.oyzh.easyshell.trees.h2.function.ShellH2FunctionsTreeItem;
import cn.oyzh.easyshell.trees.h2.procedure.ShellH2ProceduresTreeItem;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.h2.terminal.ShellH2TerminalTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.util.h2.ShellH2ViewFactory;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.h2.view.ShellH2ViewTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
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
import cn.oyzh.fx.gui.svg.glyph.database.SchemaSVGGlyph;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.scene.control.TreeItem;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/**
 * H2 模式节点。
 * <p>
 * 与其它数据库一致，模式节点是 H2 的作用域节点：对象分组、索引/触发器能力、
 * 表/视图的结构变更入口以及数据工作流都收敛在这里，连接根节点只负责模式列表。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellH2SchemaTreeItem extends ShellDBSchemaTreeItem<ShellDBScopeTreeItemValue, H2Schema, ShellH2Client, ShellH2RootTreeItem> {

    /**
     * 构造模式节点
     *
     * @param value    模式
     * @param treeView 树视图
     */
    public ShellH2SchemaTreeItem(H2Schema value, RichTreeView treeView) {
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
        items.add(new ShellDBTablesTreeItem<ShellH2Client>(this.getTreeView()));
        items.add(new ShellDBViewsTreeItem<ShellH2Client>(this.getTreeView()));
        items.add(new ShellDBIndexesTreeItem(this.getTreeView(), this));
        items.add(new ShellDBTriggersTreeItem(this.getTreeView(), this));
        items.add(new ShellH2FunctionsTreeItem(this.getTreeView()));
        items.add(new ShellH2ProceduresTreeItem(this.getTreeView()));
        items.add(new ShellDBSequencesTreeItem<ShellH2Client>(this.getTreeView()));
        items.add(new ShellDBQueriesTreeItem<ShellH2Client>(this.getTreeView()));
        items.add(new ShellH2TerminalTreeItem(this.getTreeView()));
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
        ShellH2ViewFactory.updateSchema(this.value(), this.parent());
    }

//    @Override
//    protected void dump() {
//        ShellH2ViewFactory.dumpData(this.client(), this.schema(), null, 1, 0);
//    }

    // 旧实现：与基类默认实现完全一致（只按作用域转发到数据页面），已由 ShellDBSchemaTreeItem#runSqlFile()/transportData() 提供，原文注释保留待清理
//    @Override
//    protected void runSqlFile() {
//        ShellH2ViewFactory.runSqlFile(this.client(), this.schema());
//    }

//    @Override
//    protected void transportData() {
//        ShellH2ViewFactory.transportData(this.connect(), this.schema());
//    }

    /**
     * 创建方言的序列模型
     *
     * @return 序列模型
     */
    @Override
    public DBSequence newSequence() {
        H2Sequence sequence = new H2Sequence();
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
    public ShellDBTableTreeItem<?, ?, ShellH2Client, ?> newTableNode(DBTable table) {
        return new ShellH2TableTreeItem((H2Table) table, this.getTreeView());
    }

    /**
     * 创建视图节点
     *
     * @param view 视图对象
     * @return 视图节点
     */
    @Override
    public ShellDBViewTreeItem<?, ?, ShellH2Client, ?> newViewNode(DBView view) {
        return new ShellH2ViewTreeItem((H2View) view, this.getTreeView());
    }

    @Override
    public DBIndex newIndex() {
        return new H2Index();
    }

    @Override
    public DBTrigger newTrigger() {
        return new H2Trigger();
    }

    // ===== 序列设计页（公共 Controller / FXML）方言差异 =====

    @Override
    public boolean supportsSequenceOrder() {
        return false;
    }

    @Override
    public void applySequenceDefaults(DBSequence sequence) {
        sequence.setCurrentVal(BigInteger.ONE);
        sequence.setIncrementBy(BigInteger.ONE);
    }

    /**
     * 创建预览 SQL：把公共参数中的作用域补齐到 H2 序列对象。
     *
     * @param param 创建参数
     * @return SQL
     */
    @Override
    public String createSequenceSql(DBSequenceCreateParam<?> param) {
        H2Sequence sequence = (H2Sequence) param.getSequence();
        if (StringUtil.isBlank(sequence.getSchema())) {
            sequence.setSchema(param.getSchema());
        }
        if (StringUtil.isBlank(sequence.getName())) {
            sequence.setName(param.getSequenceName());
        }
        return H2SequenceSqlGenerator.create(sequence);
    }

    /**
     * 修改预览 SQL：直接使用公共参数，由生成器读取 originalSequence。
     *
     * @param param 修改参数
     * @return SQL
     */
    @Override
    public String alertSequenceSql(DBSequenceAlertParam<?> param) {
        return H2SequenceSqlGenerator.generateSqlSingle(param);
    }

    // ===== 对象查询 =====

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public List<String> selectPrimaryKeys(String tableName) {
    //        return this.client().selectPrimaryKeys(this.dbName(), this.schema(), tableName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public H2Routine selectFunction(String functionName) {
    //        return this.client().selectFunction(this.dbName(), this.schema(), functionName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public H2Routine selectProcedure(String procedureName) {
    //        return this.client().selectProcedure(this.dbName(), this.schema(), procedureName);
    //    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public H2View selectView(String viewName) {
    //        return this.client().selectView(this.dbName(), this.schema(), viewName);
    //    }

    @Override
    public H2Table selectTable(String tableName) {
        return this.client().selectTable(this.client().tableParam(this.dbName(), this.schema(), tableName));
    }

    // 旧实现：已由 ShellDBSchemaTarget/ShellDBSchemaTreeItem 的模板方法统一，原文注释保留待清理
    //    @Override
    //    public H2Sequence selectSequence(String sequenceName) {
    //        return this.client().selectSequence(new DBSequenceSelectParam(this.dbName(), this.schema(), sequenceName));
    //    }

    // ===== 分组节点 =====
    /**
     * 获取表分组节点
     *
     * @return 表分组节点
     */
    @Override
    public ShellDBTablesTreeItem<ShellH2Client> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    /**
     * 获取视图分组节点
     *
     * @return 视图分组节点
     */
    @Override
    public ShellDBViewsTreeItem<ShellH2Client> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    /**
     * 新建 H2 视图对象（集中式视图设计页新建用）
     *
     * @return 视图对象
     */
    @Override
    public DBView newView() {
        cn.oyzh.easyshell.h2.object.H2View view = new cn.oyzh.easyshell.h2.object.H2View();
        view.setDbName(this.dbName());
        view.setSchema(this.schema());
        return view;
    }

    /**
     * 绑定视图定义编辑器的补全上下文。
     * <p>
     * H2 的查询目标按根节点构造，模式节点无法转换为统一查询目标，
     * 因此覆写为按连接直接绑定补全入口，方言特化归位到本节点而非公共接口。
     *
     * @param editor 定义编辑器
     */
    @Override
    public void bindViewCompletion(ShellQueryEditor editor) {
        ShellH2QueryUtil.bindCompletion(editor, this.client());
    }

    /**
     * 获取函数分组节点
     * <p>
     * H2 函数与过程共用同一例程分组类型，返回类型由本方言收窄。
     *
     * @return 函数分组节点
     */
    @Override
    @SuppressWarnings("unchecked")
    public ShellH2FunctionsTreeItem getFunctionTypeChild() {
        return this.child(ShellH2FunctionsTreeItem.class);
    }

    /**
     * 获取过程分组节点
     *
     * @return 过程分组节点
     */
    @Override
    @SuppressWarnings("unchecked")
    public ShellH2ProceduresTreeItem getProcedureTypeChild() {
        return this.child(ShellH2ProceduresTreeItem.class);
    }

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
    public boolean isNewTable(H2Table table) {
        return table == null || StringUtil.isBlank(table.originalName());
    }

    // ===== 视图结构变更 =====

    /**
     * 创建视图
     *
     * @param param 参数
     */
    public void createView(DBViewCreateParam<H2View> param) {
        this.client().createView(param);
    }

    /**
     * 修改视图
     *
     * @param param 参数
     */
    public void alterView(DBViewAlertParam<H2View> param) {
        this.client().alertView(param);
    }

    /**
     * 修改视图
     *
     * @param view         视图
     * @param originalName 原视图名称
     */
    public void alterView(H2View view, String originalName) {
        view.setOriginalName(originalName);
        DBViewAlertParam<H2View> param = new DBViewAlertParam<>(view);
        param.setView(view);
        this.alterView(param);
    }

    // ===== 对象节点增量维护 =====

    /**
     * 新增表节点
     *
     * @param table 表对象
     */
    public void addTable(H2Table table) {
        ShellDBTablesTreeItem<ShellH2Client> group = this.getTableTypeChild();
        if (group != null) {
            group.addTable(table);
        }
    }

    /**
     * 新增视图节点
     *
     * @param view 视图对象
     */
    public void addView(H2View view) {
        ShellDBViewsTreeItem<ShellH2Client> group = this.getViewTypeChild();
        if (group != null) {
            group.addView(view);
        }
    }

    /**
     * 刷新表数量
     */
    public void refreshTableCount() {
        ShellDBTablesTreeItem<ShellH2Client> group = this.getTableTypeChild();
        if (group != null) {
            group.refreshCount();
        }
    }

    /**
     * 刷新视图数量
     */
    public void refreshViewCount() {
        ShellDBViewsTreeItem<ShellH2Client> group = this.getViewTypeChild();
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
        ShellDBQueriesTreeItem<ShellH2Client> group = this.getQueryTypeChild();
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
        ShellDBQueriesTreeItem<ShellH2Client> group = this.getQueryTypeChild();
        if (group != null) {
            group.removeQuery(query);
        }
    }

    /**
     * 创建 H2 函数模型。
     *
     * @return 函数模型
     */
    @Override
    public DBFunction newFunction() {
        H2Routine function = new H2Routine();
        function.setDbName(this.dbName());
        function.setSchema(this.schema());
        function.setType("FUNCTION");
        return function;
    }

    /**
     * 创建 H2 过程模型。
     *
     * @return 过程模型
     */
    @Override
    public DBProcedure newProcedure() {
        H2Routine procedure = new H2Routine();
        procedure.setDbName(this.dbName());
        procedure.setSchema(this.schema());
        procedure.setType("PROCEDURE");
        return procedure;
    }
}
