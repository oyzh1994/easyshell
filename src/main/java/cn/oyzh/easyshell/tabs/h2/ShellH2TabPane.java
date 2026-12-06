package cn.oyzh.easyshell.tabs.h2;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDesignEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDroppedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionRenamedEvent;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaClosedEvent;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaDroppedEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceDesignEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceDroppedEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceRenamedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableAlertedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableClearedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableDesignEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableDroppedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableOpenEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableRenamedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableTruncatedEvent;
import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalOpenEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewAlertedEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewDesignEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewDroppedEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewOpenEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewRenamedEvent;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.event.db.index.ShellIndexRenamedEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellTriggerRenamedEvent;
import cn.oyzh.easyshell.event.db.index.ShellIndexDesignEvent;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.event.db.trigger.ShellTriggerDesignEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellTriggerDroppedEvent;
import cn.oyzh.easyshell.tabs.db.trigger.ShellTriggerDesignTab;
import cn.oyzh.easyshell.event.db.index.ShellIndexDroppedEvent;
import cn.oyzh.easyshell.event.h2.query.ShellH2QueryChangedEvent;
import cn.oyzh.easyshell.event.h2.query.ShellH2QueryDeletedEvent;
import cn.oyzh.easyshell.event.h2.query.ShellH2QueryOpenEvent;
import cn.oyzh.easyshell.event.h2.query.ShellH2QueryRenamedEvent;
import cn.oyzh.easyshell.h2.table.H2Table;
import cn.oyzh.easyshell.h2.view.H2View;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.routine.H2Routine;
import cn.oyzh.easyshell.h2.sequence.H2Sequence;
import cn.oyzh.easyshell.query.h2.ShellH2QueryUtil;
import cn.oyzh.easyshell.tabs.db.index.ShellIndexDesignTab;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.h2.home.ShellH2HomeTab;
import cn.oyzh.easyshell.tabs.h2.function.ShellH2FunctionDesignTab;
import cn.oyzh.easyshell.tabs.h2.sequence.ShellH2SequenceDesignTab;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.h2.table.ShellH2TableDesignTab;

import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;
import cn.oyzh.easyshell.tabs.h2.view.ShellH2ViewDesignTab;

import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.easyshell.trees.h2.function.ShellH2FunctionsTreeItem;
import cn.oyzh.easyshell.trees.h2.function.H2RoutineKind;
import cn.oyzh.easyshell.trees.h2.function.ShellH2RoutinesTreeItem;
import cn.oyzh.easyshell.trees.h2.root.ShellH2RootTreeItem;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.easyshell.trees.h2.sequence.ShellH2SequencesTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.easyshell.trees.h2.view.ShellH2ViewTreeItem;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.event.FXEventListener;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * H2 标签页容器。
 *
 * @since 2026-11-29
 */
public class ShellH2TabPane extends RichTabPane implements FXEventListener {

    private SimpleObjectProperty<ShellH2Client> clientProperty;

    /**
     * 树视图
     */
    private ShellH2TreeView treeView;

    private java.util.function.BiConsumer<String, String> viewAddedHandler;

    private Consumer<String> viewCountChangedHandler;

    private java.util.function.BiConsumer<String, String> tableAddedHandler;

    private Consumer<String> tableCountChangedHandler;

    private Consumer<ShellQuery> queryChangedHandler;

    private Consumer<ShellQuery> queryDeletedHandler;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellH2Client client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellH2Client getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    /**
     * 获取客户端属性
     *
     * @return 客户端属性
     */
    public SimpleObjectProperty<ShellH2Client> clientProperty() {
        if (this.clientProperty == null) {
            this.clientProperty = new SimpleObjectProperty<>();
        }
        return this.clientProperty;
    }

    /**
     * 获取数据库树
     *
     * @return 数据库树
     */
    public ShellH2TreeView getTreeView() {
        return treeView;
    }

    /**
     * 设置数据库树
     *
     * @param treeView 数据库树
     */
    public void setTreeView(ShellH2TreeView treeView) {
        this.treeView = treeView;
    }

    /**
     * 设置视图新增处理器
     *
     * @param viewAddedHandler 视图新增处理器
     */
    public void setViewAddedHandler(java.util.function.BiConsumer<String, String> viewAddedHandler) {
        this.viewAddedHandler = viewAddedHandler;
    }

    /**
     * 设置视图数量变更处理器
     *
     * @param viewCountChangedHandler 视图数量变更处理器
     */
    public void setViewCountChangedHandler(Consumer<String> viewCountChangedHandler) {
        this.viewCountChangedHandler = viewCountChangedHandler;
    }

    /**
     * 设置表新增处理器
     *
     * @param tableAddedHandler 表新增处理器
     */
    public void setTableAddedHandler(java.util.function.BiConsumer<String, String> tableAddedHandler) {
        this.tableAddedHandler = tableAddedHandler;
    }

    /**
     * 设置表数量变更处理器
     *
     * @param tableCountChangedHandler 表数量变更处理器
     */
    public void setTableCountChangedHandler(Consumer<String> tableCountChangedHandler) {
        this.tableCountChangedHandler = tableCountChangedHandler;
    }

    /**
     * 设置查询变更处理器
     *
     * @param queryChangedHandler 查询变更处理器
     */
    public void setQueryChangedHandler(Consumer<ShellQuery> queryChangedHandler) {
        this.queryChangedHandler = queryChangedHandler;
    }

    /**
     * 设置查询删除处理器
     *
     * @param queryDeletedHandler 查询删除处理器
     */
    public void setQueryDeletedHandler(Consumer<ShellQuery> queryDeletedHandler) {
        this.queryDeletedHandler = queryDeletedHandler;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.initHomeTab();
        this.getTabs().addListener((ListChangeListener<? super Tab>) change -> {
            while (change.next()) {
                if (change.wasAdded() || change.wasRemoved()) {
                    TaskManager.startDelay(this::flushHomeTab, 100);
                }
            }
        });
    }

    /**
     * 执行flushHomeTab处理
     */
    private void flushHomeTab() {
        if (this.getClient() == null || this.getClient().getState() == ShellConnState.CLOSED) {
            return;
        }
        if (this.tabsEmpty()) {
            this.initHomeTab();
        } else if (this.tabsSize() > 1 && this.getHomeTab() != null) {
            this.closeTab(ShellH2HomeTab.class);
        }
    }

    /**
     * 初始化HomeTab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            this.addTab(new ShellH2HomeTab());
        }
    }

    /**
     * 获取主页标签页
     *
     * @return 主页标签页
     */
    public ShellH2HomeTab getHomeTab() {
        return this.getTab(ShellH2HomeTab.class);
    }

    /**
     * 显示主页
     */
    public void showHome() {
        this.initHomeTab();
        ShellH2HomeTab tab = this.getHomeTab();
        if (tab != null) {
            this.select(tab);
        }
    }

    /**
     * 关闭指定模式下所有数据库对象页。
     *
     * @param schema 模式名称
     */
    public void closeSchemaTabs(String schema) {
        if (StringUtil.isBlank(schema)) {
            return;
        }
        List<Tab> tabs = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (this.isSchemaTab(tab, schema)) {
                tabs.add(tab);
            }
        }
        if (!tabs.isEmpty()) {
            this.removeTab(tabs);
        }
    }

    /**
     * 判断是否为SchemaTab
     *
     * @param tab 参数
     * @param schema 参数
     * @return 是否满足条件
     */
    private boolean isSchemaTab(Tab tab, String schema) {
        if (tab instanceof ShellDBRecordTab recordTab
                && recordTab.target() != null) {
            return StringUtil.equalsIgnoreCase(recordTab.target().scope(), schema);
        }
        if (tab instanceof ShellH2TableDesignTab designTab) {
            return StringUtil.equalsIgnoreCase(designTab.schema(), schema);
        }
        if (tab instanceof ShellDBRecordTab recordTab
                && recordTab.target() != null) {
            return StringUtil.equalsIgnoreCase(recordTab.target().scope(), schema);
        }
        if (tab instanceof ShellH2ViewDesignTab designTab) {
            return StringUtil.equalsIgnoreCase(designTab.schema(), schema);
        }
        if (tab instanceof ShellH2FunctionDesignTab designTab) {
            return StringUtil.equalsIgnoreCase(designTab.schema(), schema);
        }
        if (tab instanceof ShellH2SequenceDesignTab designTab) {
            return StringUtil.equalsIgnoreCase(designTab.schema(), schema);
        }
        if (tab instanceof ShellDBQueryMainTab queryTab) {
            return StringUtil.equalsIgnoreCase(queryTab.query().getDbName(), schema);
        }
        if (tab instanceof ShellDBTerminalTab terminalTab && terminalTab.target() != null) {
            return StringUtil.equalsIgnoreCase(terminalTab.scope(), schema);
        }
        if (tab instanceof ShellIndexDesignTab indexTab
                && indexTab.target() instanceof ShellIndexTarget target) {
            return StringUtil.equalsIgnoreCase(target.indexScope(), schema);
        }
        if (tab instanceof ShellTriggerDesignTab triggerTab
                && triggerTab.target() instanceof ShellTriggerTarget target) {
            return StringUtil.equalsIgnoreCase(target.triggerScope(), schema);
        }
        return false;
    }

    /**
     * 打开新增查询标签页
     */
    public void openQuery() {
        this.openQuery(new ShellQuery());
    }

    /**
     * 打开查询标签页
     *
     * @param query 查询对象
     */
    public void openQuery(ShellQuery query) {
        if (query != null && StringUtil.isNotBlank(query.getUid())) {
            for (Tab item : this.getTabs()) {
                if (item instanceof ShellDBQueryMainTab tab
                        && StringUtil.equals(tab.query().getUid(), query.getUid())) {
                    this.select(tab);
                    return;
                }
            }
        }
        ShellDBQueryMainTab tab = new ShellDBQueryMainTab();
        this.addTab(tab);
        if (query == null) {
            query = new ShellQuery();
        }
        tab.init(query, ShellQueryTargets.of(this.treeView.root()));
        this.select(tab);
    }

    /**
     * 打开对象记录标签页
     *
     * @param objectName 对象名称
     * @param view       是否视图
     */
    public void openObject(String objectName, boolean view) {
        this.openObject(this.getClient().schema(), objectName, view);
    }

    /**
     * 打开对象
     *
     * @param schema 参数
     * @param objectName 对象名称
     * @param view 视图
     */
    public void openObject(String schema, String objectName, boolean view) {
        if (!view) {
            this.openTableRecord(schema, objectName);
            return;
        }
        this.openViewRecord(schema, objectName);
    }

    /**
     * 打开表记录标签页
     *
     * @param tableName 表名称
     */
    public void openTableRecord(String tableName) {
        this.openTableRecord(this.getClient().schema(), tableName);
    }

    /**
     * 打开表记录
     *
     * @param schema 参数
     * @param tableName 表名称
     */
    public void openTableRecord(String schema, String tableName) {
        ShellDBRecordTab tab = this.getRecordTab(schema, tableName);
        if (tab == null) {
            ShellH2TableTreeItem item = this.treeView == null
                    ? null : this.treeView.findTableItem(schema, tableName);
            if (item == null) {
                return;
            }
            tab = new ShellDBRecordTab();
            this.addTab(tab);
            tab.init(ShellRecordTargets.of(item));
        }
        this.select(tab);
    }

    /**
     * 打开视图记录标签页
     *
     * @param viewName 视图名称
     */
    public void openViewRecord(String viewName) {
        this.openViewRecord(this.getClient().schema(), viewName);
    }

    /**
     * 打开视图记录
     *
     * @param schema 参数
     * @param viewName 视图名称
     */
    public void openViewRecord(String schema, String viewName) {
        ShellDBRecordTab tab = this.getRecordTab(schema, viewName);
        if (tab == null) {
            ShellH2ViewTreeItem item = this.treeView == null
                    ? null : this.treeView.findViewItem(schema, viewName);
            if (item == null) {
                return;
            }
            try {
                item.columns();
            } catch (Exception ex) {
                this.openViewDesign(schema, viewName);
                return;
            }
            tab = new ShellDBRecordTab();
            this.addTab(tab);
            tab.init(ShellRecordTargets.of(item));
        }
        this.select(tab);
    }

    /**
     * 打开终端标签页
     */
    public void openTerminal() {
        this.openTerminal(this.getClient().schema());
    }

    /**
     * 打开指定模式的终端标签页。
     *
     * @param schema 模式名称
     */
    public void openTerminal(String schema) {
        ShellDBTerminalTab tab = new ShellDBTerminalTab();
        this.addTab(tab);
        tab.init(ShellTerminalTargets.of(this.treeView.root(), schema));
        this.select(tab);
    }

    /**
     * 打开表设计标签页
     *
     * @param tableName 表名称
     */
    public void openTableDesign(String tableName) {
        this.openTableDesign(this.getClient().schema(), tableName);
    }

    /**
     * 打开表Design
     *
     * @param schema 参数
     * @param tableName 表名称
     */
    public void openTableDesign(String schema, String tableName) {
        ShellH2TableDesignTab existing = this.getTableDesignTab(schema, tableName);
        if (existing != null) {
            this.select(existing);
            return;
        }
        H2Table table = tableName == null ? null : this.getClient().selectTable(null, schema, tableName);
        if (table == null) {
            table = new H2Table();
            table.setName(tableName);
            table.setDbName(schema);
        }
        ShellH2TableDesignTab tab = new ShellH2TableDesignTab();
        this.addTab(tab);
        tab.init(table, this.schemaItem(schema));
        this.select(tab);
    }

    /**
     * 获取模式节点
     * <p>
     * 设计页的结构变更统一由作用域节点发起，此处确保根节点已加载后再定位。
     *
     * @param schema 模式名称
     * @return 模式节点
     */
    public ShellH2SchemaTreeItem schemaItem(String schema) {
        ShellH2RootTreeItem root = this.treeView.root();
        if (!root.isLoaded()) {
            root.loadChild();
        }
        ShellH2SchemaTreeItem item = root.schemaGroup(schema);
        if (item == null) {
            item = root.schemaGroup(this.getClient().schema());
        }
        if (item == null) {
            throw new ShellException("H2 schema does not exist: " + schema);
        }
        return item;
    }

    /**
     * 打开视图设计标签页
     *
     * @param viewName 视图名称
     */
    public void openViewDesign(String viewName) {
        this.openViewDesign(this.getClient().schema(), viewName);
    }

    /**
     * 打开视图Design
     *
     * @param schema 参数
     * @param viewName 视图名称
     */
    public void openViewDesign(String schema, String viewName) {
        ShellH2ViewDesignTab existing = this.getViewDesignTab(schema, viewName);
        if (existing != null) {
            this.select(existing);
            return;
        }
        H2View view = viewName == null ? null : this.getClient().selectView(null, schema, viewName);
        if (view == null) {
            view = new H2View();
            view.setName(viewName);
            view.setDbName(schema);
        }
        ShellH2ViewDesignTab tab = new ShellH2ViewDesignTab();
        this.addTab(tab);
        tab.init(view, this.schemaItem(schema));
        this.select(tab);
    }

    /**
     * 打开函数设计标签页。
     *
     * @param function 函数
     * @param group    函数分组节点
     */
    public void openFunctionDesign(H2Routine function, ShellH2FunctionsTreeItem group) {
        this.openRoutineDesign(function, group);
    }

    /**
     * 打开函数或过程设计标签页。
     *
     * @param function 例程
     * @param group    例程分组
     */
    public void openRoutineDesign(H2Routine function, ShellH2RoutinesTreeItem group) {
        String schema = group.schema();
        String functionName = function == null ? null : function.getName();
        ShellH2FunctionDesignTab existing = this.getRoutineDesignTab(
                schema, group.kind(), functionName);
        if (existing != null) {
            this.select(existing);
            return;
        }
        ShellH2FunctionDesignTab tab = new ShellH2FunctionDesignTab();
        this.addTab(tab);
        tab.init(function, group);
        this.select(tab);
    }

    /**
     * 打开序列设计页。
     *
     * @param sequence 序列
     * @param group    序列分组
     */
    public void openSequenceDesign(H2Sequence sequence, ShellH2SequencesTreeItem group) {
        String schema = group.schema();
        String sequenceName = sequence == null ? null : sequence.getName();
        ShellH2SequenceDesignTab existing = this.getSequenceDesignTab(schema, sequenceName);
        if (existing != null) {
            this.select(existing);
            return;
        }
        ShellH2SequenceDesignTab tab = new ShellH2SequenceDesignTab();
        this.addTab(tab);
        tab.init(sequence, group);
        this.select(tab);
    }

    /**
     * 执行on表Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableOpen(ShellDBTableOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.openObject(dbItem.schema(), event.tableName(), false);
    }

    /**
     * 执行on表Design处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableDesign(ShellDBTableDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.openTableDesign(dbItem.schema(), event.tableName());
    }

    /**
     * 执行on表Changed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAlerted(ShellDBTableAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem.schema(), event.tableName());
        if (tab != null) {
            tab.reload();
        }
        ShellH2QueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表清空事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableCleared(ShellDBTableClearedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem.schema(), event.tableName());
        if (tab != null) {
            tab.reload();
        }
    }

    /**
     * 表截断事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableTruncated(ShellDBTableTruncatedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem.schema(), event.tableName());
        if (tab != null) {
            tab.reload();
        }
    }

    /**
     * 表删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableDropped(ShellDBTableDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.closeTableRecordTabs(dbItem.schema(), event.tableName());
        this.closeTableDesignTabs(dbItem.schema(), event.tableName());
        if (this.tableCountChangedHandler != null) {
            this.tableCountChangedHandler.accept(dbItem.schema());
        }
        ShellH2QueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableRenamed(ShellDBTableRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        boolean hadRecordTab = this.closeTableRecordTabs(
                dbItem.schema(), event.tableName(), event.getNewTableName());
        this.closeTableDesignTabs(dbItem.schema(), event.tableName(), event.getNewTableName());
        if (hadRecordTab) {
            this.openTableRecord(dbItem.schema(), event.getNewTableName());
        }
        ShellH2QueryUtil.refreshTables(this.getClient());
    }

    /**
     * 执行on视图Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewOpen(ShellDBViewOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.openObject(dbItem.schema(), event.viewName(), true);
    }

    /**
     * 执行on视图Design处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDesign(ShellDBViewDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.openViewDesign(dbItem.schema(), event.viewName());
    }

    /**
     * 执行函数/过程设计处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDesign(ShellDBFunctionDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        H2Routine routine = event.data() instanceof H2Routine item ? item : null;
        if (routine != null && routine.getName() == null) {
            routine.setName(event.functionName());
        }
        ShellH2RoutinesTreeItem group = routine != null && routine.isProcedure()
                ? dbItem.getProcedureTypeChild()
                : dbItem.getFunctionTypeChild();
        if (group == null) {
            return;
        }
        this.openRoutineDesign(routine, group);
    }

    /**
     * 函数/过程删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDropped(ShellDBFunctionDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.closeFunctionDesignTabs(dbItem.schema(), event.functionName());
    }

    /**
     * 函数/过程重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionRenamed(ShellDBFunctionRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.closeFunctionDesignTabs(dbItem.schema(), event.functionName());
    }

    /**
     * 执行序列设计处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceDesign(ShellDBSequenceDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        H2Sequence sequence = event.data() instanceof H2Sequence item ? item : null;
        ShellH2SequencesTreeItem group = dbItem.getSequenceTypeChild();
        if (group == null) {
            return;
        }
        this.openSequenceDesign(sequence, group);
    }

    /**
     * 序列删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceDropped(ShellDBSequenceDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.closeSequenceDesignTabs(dbItem.schema(), event.sequenceName());
    }

    /**
     * 序列重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceRenamed(ShellDBSequenceRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.closeSequenceDesignTabs(dbItem.schema(), event.sequenceName());
    }

    /**
     * 执行on视图Changed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewAlerted(ShellDBViewAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem.schema(), event.viewName());
        if (tab != null) {
            tab.reload();
        }
        ShellH2QueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDropped(ShellDBViewDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.closeViewTabs(dbItem.schema(), event.viewName());
        if (this.viewCountChangedHandler != null) {
            this.viewCountChangedHandler.accept(dbItem.schema());
        }
        ShellH2QueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewRenamed(ShellDBViewRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        boolean hadRecordTab = this.closeViewRecordTabs(
                dbItem.schema(), event.viewName(), event.getNewViewName());
        this.closeViewDesignTabs(dbItem.schema(), event.viewName(), event.getNewViewName());
        if (hadRecordTab) {
            this.openViewRecord(dbItem.schema(), event.getNewViewName());
        }
        ShellH2QueryUtil.refreshViews(this.getClient());
    }

    /**
     * 索引设计事件
     *
     * @param event 事件
     */
    /**
     * 获取索引设计tab列表
     *
     * @param target 索引设计目标
     * @return tab列表
     */
    private List<ShellIndexDesignTab> getIndexTabs(ShellIndexTarget target) {
        List<ShellIndexDesignTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellIndexDesignTab tab1 && tab1.target() == target) {
                list.add(tab1);
            }
        }
        return list;
    }

    /**
     * 获取触发器设计tab列表
     *
     * @param target 触发器设计目标
     * @return tab列表
     */
    private List<ShellTriggerDesignTab> getTriggerTabs(ShellTriggerTarget target) {
        List<ShellTriggerDesignTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellTriggerDesignTab tab1 && tab1.target() == target) {
                list.add(tab1);
            }
        }
        return list;
    }

    /**
     * 触发器设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerDesign(ShellTriggerDesignEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.H2) {
            return;
        }
        try {
            ShellTriggerDesignTab tab = this.getTriggerDesignTab(event.getTarget(), event.triggerName());
            if (tab == null) {
                tab = new ShellTriggerDesignTab();
                tab.init(event.data(), event.getTarget());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 获取触发器设计tab
     *
     * @param target      触发器设计目标
     * @param triggerName 触发器名称
     * @return 结果
     */
    private ShellTriggerDesignTab getTriggerDesignTab(ShellTriggerTarget target, String triggerName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellTriggerDesignTab tab1 && tab1.target() == target) {
                // 新建触发器的名称为空，单独识别新建中的tab
                if (StringUtil.isBlank(triggerName) ? tab1.isNew() : StringUtil.equals(triggerName, tab1.triggerName())) {
                    return tab1;
                }
            }
        }
        return null;
    }

    /**
     * 触发器删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerRenamed(ShellTriggerRenamedEvent event) {
        if (event.dialect() != DBDialect.H2) {
            return;
        }
        try {
            ShellTriggerDesignTab tab = this.getTriggerDesignTab(event.getTarget(), event.triggerName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 执行on索引Renamed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexRenamed(ShellIndexRenamedEvent event) {
        if (event.dialect() != DBDialect.H2) {
            return;
        }
        try {
            ShellIndexDesignTab tab = this.getIndexDesignTab(event.getTarget(), event.indexName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellH2QueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 执行onTriggerDropped处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerDropped(ShellTriggerDroppedEvent event) {
        if (event.dialect() != DBDialect.H2) {
            return;
        }
        try {
            ShellTriggerDesignTab tab = this.getTriggerDesignTab(event.getTarget(), event.triggerName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 执行on索引Design处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexDesign(ShellIndexDesignEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.H2) {
            return;
        }
        try {
            ShellIndexDesignTab tab = this.getIndexDesignTab(event.getTarget(), event.indexName());
            if (tab == null) {
                tab = new ShellIndexDesignTab();
                tab.init(event.data(), event.getTarget());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 获取索引设计tab
     *
     * @param target    索引设计目标
     * @param indexName 索引名称
     * @return 结果
     */
    private ShellIndexDesignTab getIndexDesignTab(ShellIndexTarget target, String indexName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellIndexDesignTab tab1 && tab1.target() == target) {
                // 新建索引的名称为空，单独识别新建中的tab
                if (StringUtil.isBlank(indexName) ? tab1.isNew() : StringUtil.equals(indexName, tab1.indexName())) {
                    return tab1;
                }
            }
        }
        return null;
    }

    /**
     * 索引删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexDropped(ShellIndexDroppedEvent event) {
        if (event.dialect() != DBDialect.H2) {
            return;
        }
        try {
            ShellIndexDesignTab tab = this.getIndexDesignTab(event.getTarget(), event.indexName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellH2QueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 执行on查询Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryOpen(ShellH2QueryOpenEvent event) {
        if (event.client() == this.getClient()) {
            this.openQuery(event.data());
        }
    }

    /**
     * 执行on查询Changed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryChanged(ShellH2QueryChangedEvent event) {
        if (event.client() != this.getClient() || event.data() == null) {
            return;
        }
        for (Tab item : this.getTabs()) {
            if (item instanceof ShellDBQueryMainTab tab
                    && StringUtil.equals(tab.query().getUid(), event.data().getUid())) {
                tab.flush();
                break;
            }
        }
        if (this.queryChangedHandler != null) {
            this.queryChangedHandler.accept(event.data());
        }
    }

    /**
     * 执行on查询Deleted处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryDeleted(ShellH2QueryDeletedEvent event) {
        if (event.client() == this.getClient() && event.data() != null) {
            ShellDBQueryMainTab tab = this.getQueryTab(event.queryId());
            if (tab != null) {
                this.removeTab(tab);
            }
            if (this.queryDeletedHandler != null) {
                this.queryDeletedHandler.accept(event.data());
            }
        }
    }

    /**
     * 执行on查询Renamed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryRenamed(ShellH2QueryRenamedEvent event) {
        if (event.client() == this.getClient() && event.data() != null) {
            ShellDBQueryMainTab tab = this.getQueryTab(event.queryId());
            if (tab != null) {
                tab.query().setName(event.queryName());
                tab.flush();
            }
            if (this.queryChangedHandler != null) {
                this.queryChangedHandler.accept(event.data());
            }
        }
    }

    /**
     * 执行on终端Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTerminalOpen(ShellDBTerminalOpenEvent event) {
        if (!(event.data() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.openTerminal(dbItem.schema());
    }

    /**
     * 模式关闭事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSchemaClosed(ShellDBSchemaClosedEvent event) {
        if (!(event.data() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.closeSchemaTabs(dbItem.schema());
    }

    /**
     * 模式删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSchemaDropped(ShellDBSchemaDroppedEvent event) {
        if (!(event.data() instanceof ShellH2SchemaTreeItem dbItem)) {
            return;
        }
        this.closeSchemaTabs(dbItem.schema());
        ShellH2QueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 获取记录Tab
     *
     * @param schema 参数
     * @param tableName 表名称
     * @return 获取到的记录Tab
     */
    private ShellDBRecordTab getRecordTab(String schema, String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBRecordTab recordTab
                    && recordTab.target() != null
                    && StringUtil.equalsIgnoreCase(recordTab.target().scope(), schema)
                    && StringUtil.equalsIgnoreCase(recordTab.target().objectName(), tableName)) {
                return recordTab;
            }
        }
        return null;
    }

    /**
     * 获取表DesignTab
     *
     * @param schema 参数
     * @param tableName 表名称
     * @return 获取到的表DesignTab
     */
    private ShellH2TableDesignTab getTableDesignTab(String schema, String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellH2TableDesignTab designTab
                    && StringUtil.equalsIgnoreCase(designTab.schema(), schema)
                    && StringUtil.equalsIgnoreCase(designTab.tableName(), tableName)) {
                return designTab;
            }
        }
        return null;
    }

    /**
     * 关闭表记录Tabs
     *
     * @param schema 参数
     * @param tableNames 表Names
     * @return 是否满足条件
     */
    private boolean closeTableRecordTabs(String schema, String... tableNames) {
        boolean closed = false;
        for (String tableName : tableNames) {
            ShellDBRecordTab tab = this.getRecordTab(schema, tableName);
            if (tab != null) {
                tab.closeTab();
                closed = true;
            }
        }
        return closed;
    }

    /**
     * 关闭表DesignTabs
     *
     * @param schema 参数
     * @param tableNames 表Names
     */
    private void closeTableDesignTabs(String schema, String... tableNames) {
        for (String tableName : tableNames) {
            ShellH2TableDesignTab tab = this.getTableDesignTab(schema, tableName);
            if (tab != null) {
                tab.closeTab();
            }
        }
    }

    /**
     * 获取视图DesignTab
     *
     * @param schema 参数
     * @param viewName 视图名称
     * @return 获取到的视图DesignTab
     */
    private ShellH2ViewDesignTab getViewDesignTab(String schema, String viewName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellH2ViewDesignTab designTab
                    && StringUtil.equalsIgnoreCase(designTab.schema(), schema)
                    && StringUtil.equalsIgnoreCase(designTab.viewName(), viewName)) {
                return designTab;
            }
        }
        return null;
    }

    /**
     * 获取RoutineDesignTab
     *
     * @param schema 参数
     * @param kind 参数
     * @param functionName function名称
     * @return 获取到的RoutineDesignTab
     */
    private ShellH2FunctionDesignTab getRoutineDesignTab(String schema, H2RoutineKind kind,
                                                         String functionName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellH2FunctionDesignTab designTab
                    && StringUtil.equalsIgnoreCase(designTab.schema(), schema)
                    && designTab.isProcedure() == (kind == H2RoutineKind.PROCEDURE)
                    && (StringUtil.isBlank(functionName)
                    ? designTab.isNewData()
                    : StringUtil.equalsIgnoreCase(designTab.originalName(), functionName))) {
                return designTab;
            }
        }
        return null;
    }

    /**
     * 关闭函数设计页。
     *
     * @param schema        模式
     * @param functionNames 函数名称
     */
    public void closeFunctionDesignTabs(String schema, String... functionNames) {
        for (String functionName : functionNames) {
            for (H2RoutineKind kind : H2RoutineKind.values()) {
                ShellH2FunctionDesignTab tab = this.getRoutineDesignTab(schema, kind, functionName);
                if (tab != null) {
                    tab.closeTab();
                }
            }
        }
    }

    /**
     * 获取SequenceDesignTab
     *
     * @param schema 参数
     * @param sequenceName sequence名称
     * @return 获取到的SequenceDesignTab
     */
    private ShellH2SequenceDesignTab getSequenceDesignTab(String schema, String sequenceName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellH2SequenceDesignTab designTab
                    && StringUtil.equalsIgnoreCase(designTab.schema(), schema)
                    && (StringUtil.isBlank(sequenceName)
                    ? designTab.isNewData()
                    : StringUtil.equalsIgnoreCase(designTab.originalName(), sequenceName))) {
                return designTab;
            }
        }
        return null;
    }

    /**
     * 关闭SequenceDesignTabs
     *
     * @param schema 参数
     * @param sequenceNames sequenceNames
     */
    public void closeSequenceDesignTabs(String schema, String... sequenceNames) {
        for (String sequenceName : sequenceNames) {
            ShellH2SequenceDesignTab tab = this.getSequenceDesignTab(schema, sequenceName);
            if (tab != null) {
                tab.closeTab();
            }
        }
    }

    /**
     * 关闭视图记录Tabs
     *
     * @param schema 参数
     * @param viewNames 视图Names
     * @return 是否满足条件
     */
    private boolean closeViewRecordTabs(String schema, String... viewNames) {
        boolean closed = false;
        for (String viewName : viewNames) {
            ShellDBRecordTab tab = this.getRecordTab(schema, viewName);
            if (tab != null) {
                tab.closeTab();
                closed = true;
            }
        }
        return closed;
    }

    /**
     * 关闭视图DesignTabs
     *
     * @param schema 参数
     * @param viewNames 视图Names
     */
    private void closeViewDesignTabs(String schema, String... viewNames) {
        for (String viewName : viewNames) {
            ShellH2ViewDesignTab tab = this.getViewDesignTab(schema, viewName);
            if (tab != null) {
                tab.closeTab();
            }
        }
    }

    /**
     * 关闭视图Tabs
     *
     * @param schema 参数
     * @param viewName 视图名称
     */
    private void closeViewTabs(String schema, String viewName) {
        this.closeViewRecordTabs(schema, viewName);
        this.closeViewDesignTabs(schema, viewName);
    }

    /**
     * 获取查询Tab
     *
     * @param queryId 查询标识
     * @return 获取到的查询Tab
     */
    private ShellDBQueryMainTab getQueryTab(String queryId) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBQueryMainTab queryTab
                    && StringUtil.equals(queryTab.query().getUid(), queryId)) {
                return queryTab;
            }
        }
        return null;
    }
}
