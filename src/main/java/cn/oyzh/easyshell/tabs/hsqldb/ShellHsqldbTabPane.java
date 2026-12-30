package cn.oyzh.easyshell.tabs.hsqldb;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.tabs.db.ShellDBTabIdentity;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionAddedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionAlertedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDesignEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDroppedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionRenamedEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureAddedEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureAlertedEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureDesignEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureDroppedEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureRenamedEvent;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaClosedEvent;
import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaDroppedEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceAddedEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceAlertedEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceDesignEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceDroppedEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceRenamedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableAlertedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableAddedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableClearedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableDesignEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableDroppedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableOpenEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableRenamedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableTruncatedEvent;
import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalOpenEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewAlertedEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewAddedEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewDesignEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewDroppedEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewOpenEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewRenamedEvent;
import cn.oyzh.easyshell.trees.hsqldb.schema.ShellHsqldbSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexRenamedEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerRenamedEvent;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexDesignEvent;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerDesignEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerDroppedEvent;
import cn.oyzh.easyshell.tabs.db.ShellDBTriggerDesignTab;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexDroppedEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryAddEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryDeletedEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryOpenEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryRenamedEvent;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbView;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSequence;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbQueryUtil;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTab;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.hsqldb.home.ShellHsqldbHomeTab;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBFunctionDesignTab;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBProcedureDesignTab;
import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTab;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;

import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;

import cn.oyzh.easyshell.trees.hsqldb.ShellHsqldbTreeView;
import cn.oyzh.easyshell.trees.hsqldb.root.ShellHsqldbRootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.table.ShellHsqldbTableTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.view.ShellHsqldbViewTreeItem;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.event.FXEventListener;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabUtil;
import cn.oyzh.fx.db.table.DBTable;

/**
 * Hsqldb 标签页容器。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public class ShellHsqldbTabPane extends RichTabPane implements FXEventListener, DBDialectObject {

    private SimpleObjectProperty<ShellHsqldbClient> clientProperty;

    /**
     * 树视图
     */
    private ShellHsqldbTreeView treeView;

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
    public void setClient(ShellHsqldbClient client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellHsqldbClient getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    @Override
    public DBDialect getDialect() {
        return this.getClient().getDialect();
    }

    /**
     * 获取客户端属性
     *
     * @return 客户端属性
     */
    public SimpleObjectProperty<ShellHsqldbClient> clientProperty() {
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
    public ShellHsqldbTreeView getTreeView() {
        return treeView;
    }

    /**
     * 设置数据库树
     *
     * @param treeView 数据库树
     */
    public void setTreeView(ShellHsqldbTreeView treeView) {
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
            this.closeTab(ShellHsqldbHomeTab.class);
        }
    }

    /**
     * 初始化HomeTab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            this.addTab(new ShellHsqldbHomeTab());
        }
    }

    /**
     * 获取主页标签页
     *
     * @return 主页标签页
     */
    public ShellHsqldbHomeTab getHomeTab() {
        return this.getTab(ShellHsqldbHomeTab.class);
    }

    /**
     * 显示主页
     */
    public void showHome() {
        this.initHomeTab();
        ShellHsqldbHomeTab tab = this.getHomeTab();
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
        if (tab instanceof ShellDBTableDesignTab designTab) {
            return StringUtil.equalsIgnoreCase(designTab.scope(), schema);
        }
        if (tab instanceof ShellDBRecordTab recordTab
                && recordTab.target() != null) {
            return StringUtil.equalsIgnoreCase(recordTab.target().scope(), schema);
        }
        if (tab instanceof ShellDBViewDesignTab designTab) {
            return StringUtil.equalsIgnoreCase(designTab.scope(), schema);
        }
        if (tab instanceof ShellDBFunctionDesignTab designTab && designTab.target() != null) {
            return StringUtil.equalsIgnoreCase(designTab.scope(), schema);
        }
        if (tab instanceof ShellDBProcedureDesignTab designTab && designTab.target() != null) {
            return StringUtil.equalsIgnoreCase(designTab.scope(), schema);
        }
        if (tab instanceof ShellDBSequenceDesignTab designTab) {
            return StringUtil.equalsIgnoreCase(designTab.scope(), schema);
        }
        if (tab instanceof ShellDBQueryMainTab queryTab) {
            return StringUtil.equalsIgnoreCase(queryTab.query().getDbName(), schema);
        }
        if (tab instanceof ShellDBTerminalTab terminalTab && terminalTab.target() != null) {
            return StringUtil.equalsIgnoreCase(terminalTab.scope(), schema);
        }
        if (tab instanceof ShellDBIndexDesignTab indexTab
                && indexTab.target() instanceof ShellIndexTarget target) {
            return StringUtil.equalsIgnoreCase(target.indexScope(), schema);
        }
        if (tab instanceof ShellDBTriggerDesignTab triggerTab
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
        this.openQuery(query, this.treeView.root());
    }

    /**
     * 打开查询标签页
     *
     * @param query  查询对象
     * @param dbItem 数据库节点
     */
    public void openQuery(ShellQuery query, ShellDBTreeItem<?, ?> dbItem) {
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
        tab.init(query, ShellQueryTargets.of(dbItem));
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
            ShellHsqldbTableTreeItem item = this.treeView == null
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
            ShellHsqldbViewTreeItem item = this.treeView == null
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
        ShellDBTableDesignTab existing = this.getTableDesignTab(schema, tableName);
        if (existing != null) {
            this.select(existing);
            return;
        }
        HsqldbTable table = tableName == null ? null : this.getClient().selectTable(this.getClient().tableParam(null, schema, tableName));
        if (table == null) {
            table = new HsqldbTable();
            table.setName(tableName);
            table.setDbName(schema);
        }
        ShellDBTableDesignTab tab = new ShellDBTableDesignTab();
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
    public ShellHsqldbSchemaTreeItem schemaItem(String schema) {
        ShellHsqldbRootTreeItem root = this.treeView.root();
        if (!root.isLoaded()) {
            root.loadChild();
        }
        ShellHsqldbSchemaTreeItem item = root.schemaGroup(schema);
        if (item == null) {
            item = root.schemaGroup(this.getClient().schema());
        }
        if (item == null) {
            throw new ShellException("Hsqldb schema does not exist: " + schema);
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
        ShellDBViewDesignTab existing = this.getViewDesignTab(schema, viewName);
        if (existing != null) {
            this.select(existing);
            return;
        }
        HsqldbView view = viewName == null ? null : this.getClient().selectView(this.getClient().viewParam(null, schema, viewName));
        if (view == null) {
            view = new HsqldbView();
            view.setName(viewName);
            view.setDbName(schema);
        }
        ShellDBViewDesignTab tab = new ShellDBViewDesignTab();
        this.addTab(tab);
        tab.init(view, this.schemaItem(schema));
        this.select(tab);
    }

    /**
     * 打开 Hsqldb 函数设计标签页（统一设计页）。
     *
     * @param function 函数
     * @param target   作用域节点
     */
    private void openFunctionDesign(HsqldbRoutine function, ShellFunctionTarget<?> target) {
        ShellDBFunctionDesignTab tab = this.getFunctionDesignTab(target, function == null ? null : function.getName());
        if (tab == null) {
            tab = new ShellDBFunctionDesignTab();
            tab.init((DBFunction) function, target);
            this.addTab(tab);
        }
        this.select(tab);
    }

    /**
     * 打开 Hsqldb 过程设计标签页（统一设计页）。
     *
     * @param procedure 过程
     * @param target    作用域节点
     */
    private void openProcedureDesign(HsqldbRoutine procedure, ShellProcedureTarget<?> target) {
        ShellDBProcedureDesignTab tab = this.getProcedureDesignTab(target, procedure == null ? null : procedure.getName());
        if (tab == null) {
            tab = new ShellDBProcedureDesignTab();
            tab.init((DBProcedure) procedure, target);
            this.addTab(tab);
        }
        this.select(tab);
    }

    /**
     * 打开公共序列设计页。
     *
     * @param sequence 序列
     * @param target   序列作用域节点
     */
    public void openSequenceDesign(DBSequence sequence, ShellSequenceTarget<?> target) {
        String scope = target == null ? null : target.schema();
        String sequenceName = sequence == null ? null : sequence.getName();
        ShellDBSequenceDesignTab existing = this.getSequenceDesignTab(scope, sequenceName);
        if (existing != null) {
            this.select(existing);
            return;
        }
        ShellDBSequenceDesignTab tab = new ShellDBSequenceDesignTab();
        this.addTab(tab);
        tab.init(sequence, target);
        this.select(tab);
    }

    /**
     * 函数新增事件
     * <p>
     * Hsqldb 的例程没有查询补全缓存，新增/变更后只需刷新树上的例程分组，
     * 由事件统一驱动，避免各设计页各写一份刷新逻辑。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionAdded(ShellDBFunctionAddedEvent event) {
        this.reloadRoutines(event.getDbItem(), false);
    }

    /**
     * 函数结构变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionAlerted(ShellDBFunctionAlertedEvent event) {
        this.reloadRoutines(event.getDbItem(), false);
    }

    /**
     * 过程新增事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureAdded(ShellDBProcedureAddedEvent event) {
        this.reloadRoutines(event.getDbItem(), true);
    }

    /**
     * 过程结构变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureAlerted(ShellDBProcedureAlertedEvent event) {
        this.reloadRoutines(event.getDbItem(), true);
    }

    /**
     * 序列新增事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceAdded(ShellDBSequenceAddedEvent event) {
        this.reloadSequences(event.getDbItem());
    }

    /**
     * 序列结构变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceAlerted(ShellDBSequenceAlertedEvent event) {
        this.reloadSequences(event.getDbItem());
    }

    /**
     * 刷新例程分组
     *
     * @param dbItem    数据库节点
     * @param procedure 是否过程
     */
    private void reloadRoutines(ShellDBTreeItem<?, ?> dbItem, boolean procedure) {
        if (!(dbItem instanceof ShellHsqldbSchemaTreeItem schemaItem)
                || schemaItem.getTreeView() != this.treeView) {
            return;
        }
        RichTreeItem<?> group = procedure
                ? schemaItem.getProcedureTypeChild()
                : schemaItem.getFunctionTypeChild();
        this.reloadGroup(group);
    }

    /**
     * 刷新序列分组
     *
     * @param dbItem 数据库节点
     */
    private void reloadSequences(ShellDBTreeItem<?, ?> dbItem) {
        if (!(dbItem instanceof ShellHsqldbSchemaTreeItem schemaItem)
                || schemaItem.getTreeView() != this.treeView) {
            return;
        }
        this.reloadGroup(schemaItem.getSequenceTypeChild());
    }

    /**
     * 刷新分组节点
     * <p>
     * 未加载的分组不主动拉取数据，只更新显示内容，避免事件引起额外的数据库查询。
     *
     * @param group 分组节点
     */
    private void reloadGroup(RichTreeItem<?> group) {
        if (group == null) {
            return;
        }
        if (group.isLoaded()) {
            group.reloadChild();
        } else {
            group.refresh();
        }
    }

    /**
     * 执行on表Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableOpen(ShellDBTableOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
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
        if (!(event.getDbItem() instanceof ShellTableTarget<?> target)
                || target.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBTableDesignTab tab = ShellDBTableDesignTabUtil.find(this.getTabs(), target, event.tableName());
            if (tab == null) {
                tab = new ShellDBTableDesignTab();
                tab.init((DBTable) event.data(), target);
                this.addTab(tab);
            }
            this.select(tab);
            tab.selectSubItem(event.getSubTabId(), event.getItemName());
        } catch (Exception ex) {
            JulLog.warn("Hsqldb tab refresh error", ex);
        }
    }

    /**
     * 执行on表Changed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAlerted(ShellDBTableAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem.schema(), event.tableName());
        if (tab != null) {
            tab.reload();
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellHsqldbQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表清空事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableCleared(ShellDBTableClearedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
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
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem.schema(), event.tableName());
        if (tab != null) {
            tab.reload();
        }
    }

    /**
     * 表新增事件
     * <p>
     * 表节点的新增入口在树上，但其它页面（如SQL执行、数据导入）也可能建表，
     * 因此这里统一回填树节点并刷新表数量。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAdded(ShellDBTableAddedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)
                || dbItem.getTreeView() != this.treeView) {
            return;
        }
        if (this.tableAddedHandler != null) {
            this.tableAddedHandler.accept(dbItem.schema(), event.tableName());
        }
        if (this.tableCountChangedHandler != null) {
            this.tableCountChangedHandler.accept(dbItem.schema());
        }
    }

    /**
     * 表删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableDropped(ShellDBTableDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        this.closeTableRecordTabs(dbItem.schema(), event.tableName());
        this.closeTableDesignTabs(dbItem.schema(), event.tableName());
        if (this.tableCountChangedHandler != null) {
            this.tableCountChangedHandler.accept(dbItem.schema());
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellHsqldbQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableRenamed(ShellDBTableRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        ShellDBRecordTab recordTab = this.getRecordTab(dbItem.schema(), event.tableName());
        if (recordTab != null) {
            // 旧实现关闭记录页会造成 tree 与 tab 内容错开；改为原地更新名称并刷新
            recordTab.reloadRenamed(event.getNewTableName());
        }
        // 旧实现关闭设计页会造成 tree 与 tab 内容错开；改为按新名原地刷新
        this.reloadTableDesignTab(dbItem.schema(), event.tableName(), event.getNewTableName());
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellHsqldbQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 执行on视图Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewOpen(ShellDBViewOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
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
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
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
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        HsqldbRoutine routine = event.data() instanceof HsqldbRoutine item ? item : null;
        if (routine == null) {
            return;
        }
        if (routine.getName() == null) {
            routine.setName(event.functionName());
        }
        if (routine.isProcedure()) {
            this.openProcedureDesign(routine, dbItem);
        } else {
            this.openFunctionDesign(routine, dbItem);
        }
    }

    /**
     * 过程设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureDesign(ShellDBProcedureDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        HsqldbRoutine routine = event.data() instanceof HsqldbRoutine item ? item : null;
        if (routine == null) {
            return;
        }
        if (routine.getName() == null) {
            routine.setName(event.procedureName());
        }
        this.openProcedureDesign(routine, dbItem);
    }

    /**
     * 过程删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureDropped(ShellDBProcedureDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        this.closeRoutineDesignTabs(dbItem, event.procedureName());
    }

    /**
     * 过程重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureRenamed(ShellDBProcedureRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        this.reloadRoutineDesignTabs(dbItem, event.procedureName(), event.getNewProcedureName());
    }

    /**
     * 函数/过程删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDropped(ShellDBFunctionDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        this.closeRoutineDesignTabs(dbItem, event.functionName());
    }

    /**
     * 函数/过程重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionRenamed(ShellDBFunctionRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        // 旧实现关闭设计页会造成 tree 与 tab 内容错开；改为按新名原地刷新
        this.reloadRoutineDesignTabs(dbItem, event.functionName(), event.getNewFunctionName());
    }

    /**
     * 执行序列设计处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceDesign(ShellDBSequenceDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        HsqldbSequence sequence = event.data() instanceof HsqldbSequence item ? item : null;
        ShellDBSequencesTreeItem<ShellHsqldbClient> group = dbItem.getSequenceTypeChild();
        if (group == null) {
            return;
        }
        this.openSequenceDesign(sequence, dbItem);
    }

    /**
     * 序列删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceDropped(ShellDBSequenceDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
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
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        // 旧实现关闭设计页会造成 tree 与 tab 内容错开；改为按新名原地刷新
        this.reloadSequenceDesignTab(dbItem.schema(), event.sequenceName(), event.getNewSequenceName());
    }

    /**
     * 执行on视图Changed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewAlerted(ShellDBViewAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem.schema(), event.viewName());
        if (tab != null) {
            tab.reload();
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellHsqldbQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图新增事件
     * <p>
     * 与表一致，视图也可能在其它页面创建，这里统一回填树节点并刷新视图数量。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewAdded(ShellDBViewAddedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)
                || dbItem.getTreeView() != this.treeView) {
            return;
        }
        if (this.viewAddedHandler != null) {
            this.viewAddedHandler.accept(dbItem.schema(), event.viewName());
        }
        if (this.viewCountChangedHandler != null) {
            this.viewCountChangedHandler.accept(dbItem.schema());
        }
    }

    /**
     * 视图删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDropped(ShellDBViewDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        this.closeViewTabs(dbItem.schema(), event.viewName());
        if (this.viewCountChangedHandler != null) {
            this.viewCountChangedHandler.accept(dbItem.schema());
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellHsqldbQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewRenamed(ShellDBViewRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        ShellDBRecordTab recordTab = this.getRecordTab(dbItem.schema(), event.viewName());
        if (recordTab != null) {
            // 旧实现关闭记录页会造成 tree 与 tab 内容错开；改为原地更新名称并刷新
            recordTab.reloadRenamed(event.getNewViewName());
        }
        // 旧实现关闭设计页会造成 tree 与 tab 内容错开；改为按新名原地刷新
        this.reloadViewDesignTab(dbItem.schema(), event.viewName(), event.getNewViewName());
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellHsqldbQueryUtil.refreshViews(this.getClient());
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
    private List<ShellDBIndexDesignTab> getIndexTabs(ShellIndexTarget target) {
        List<ShellDBIndexDesignTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBIndexDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)) {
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
    private List<ShellDBTriggerDesignTab> getTriggerTabs(ShellTriggerTarget target) {
        List<ShellDBTriggerDesignTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBTriggerDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)) {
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
    private void onTriggerDesign(ShellDBTriggerDesignEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBTriggerDesignTab tab = this.getTriggerDesignTab(event.getTarget(), event.triggerName());
            if (tab == null) {
                tab = new ShellDBTriggerDesignTab();
                tab.init(event.data(), event.getTarget());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            JulLog.warn("Hsqldb tab refresh error", ex);
        }
    }

    /**
     * 获取触发器设计tab
     *
     * @param target      触发器设计目标
     * @param triggerName 触发器名称
     * @return 结果
     */
    private ShellDBTriggerDesignTab getTriggerDesignTab(ShellTriggerTarget target, String triggerName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBTriggerDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)) {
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
    private void onTriggerRenamed(ShellDBTriggerRenamedEvent event) {
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBTriggerDesignTab tab = this.getTriggerDesignTab(event.getTarget(), event.triggerName());
            if (tab != null) {
                // 旧实现关闭 tab 会造成 tree 与 tab 内容错开；改为原地刷新
                tab.reloadRenamed(event.newTriggerName());
            }
        } catch (Exception ex) {
            JulLog.warn("Hsqldb tab refresh error", ex);
        }
    }

    /**
     * 执行on索引Renamed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexRenamed(ShellDBIndexRenamedEvent event) {
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBIndexDesignTab tab = this.getIndexDesignTab(event.getTarget(), event.indexName());
            if (tab != null) {
                // 旧实现直接关闭 tab，导致 tree 选中项与 tab 内容错开；改为原地刷新
                // tab.closeTab();
                tab.reloadRenamed(event.newIndexName());
            }
        } catch (Exception ex) {
            JulLog.warn("Hsqldb tab refresh error", ex);
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellHsqldbQueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 执行onTriggerDropped处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerDropped(ShellDBTriggerDroppedEvent event) {
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBTriggerDesignTab tab = this.getTriggerDesignTab(event.getTarget(), event.triggerName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            JulLog.warn("Hsqldb tab refresh error", ex);
        }
    }

    /**
     * 执行on索引Design处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexDesign(ShellDBIndexDesignEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBIndexDesignTab tab = this.getIndexDesignTab(event.getTarget(), event.indexName());
            if (tab == null) {
                tab = new ShellDBIndexDesignTab();
                tab.init(event.data(), event.getTarget());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            JulLog.warn("Hsqldb tab refresh error", ex);
        }
    }

    /**
     * 获取索引设计tab
     *
     * @param target    索引设计目标
     * @param indexName 索引名称
     * @return 结果
     */
    private ShellDBIndexDesignTab getIndexDesignTab(ShellIndexTarget target, String indexName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBIndexDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)) {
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
    private void onIndexDropped(ShellDBIndexDroppedEvent event) {
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBIndexDesignTab tab = this.getIndexDesignTab(event.getTarget(), event.indexName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            JulLog.warn("Hsqldb tab refresh error", ex);
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellHsqldbQueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 查询新增事件
     * <p>
     * 查询分组的「新增查询」通过事件发布，Hsqldb 必须先确认事件来源于本树再新建查询 tab。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryAdd(ShellDBQueryAddEvent event) {
        if (!(event.data() instanceof ShellHsqldbSchemaTreeItem dbItem)
                || dbItem.getTreeView() != this.treeView) {
            return;
        }
        try {
            ShellDBQueryMainTab tab = new ShellDBQueryMainTab();
            this.addTab(tab);
            this.select(tab);
            tab.init(new ShellQuery(), ShellQueryTargets.of(dbItem));
        } catch (Exception ex) {
            JulLog.warn("Hsqldb tab refresh error", ex);
        }
    }

    /**
     * 查询打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryOpen(ShellDBQueryOpenEvent event) {
        ShellDBTreeItem<?, ?> dbItem = event.getDbItem();
        if (dbItem == null || dbItem.getTreeView() != this.treeView) {
            return;
        }
        this.openQuery(event.data(), dbItem);
    }

//    /**
//     * 执行on查询Changed处理
//     * <p>
//     * 查询保存不再单独发布方言事件，改为由 db 查询事件统一处理。
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onQueryChanged(ShellHsqldbQueryChangedEvent event) {
//        if (event.client() != this.getClient() || event.data() == null) {
//            return;
//        }
//        for (Tab item : this.getTabs()) {
//            if (item instanceof ShellDBQueryMainTab tab
//                    && StringUtil.equals(tab.query().getUid(), event.data().getUid())) {
//                tab.flush();
//                break;
//            }
//        }
//        if (this.queryChangedHandler != null) {
//            this.queryChangedHandler.accept(event.data());
//        }
//    }

    /**
     * 查询删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryDeleted(ShellDBQueryDeletedEvent event) {
        if (!(event.data() instanceof ShellDBQueryTreeItem<?> queryItem)
                || queryItem.getTreeView() != this.treeView) {
            return;
        }
        ShellDBQueryMainTab tab = this.getQueryTab(event.queryId());
        if (tab != null) {
            this.removeTab(tab);
        }
        if (this.queryDeletedHandler != null) {
            this.queryDeletedHandler.accept(queryItem.value());
        }
    }

    /**
     * 查询重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryRenamed(ShellDBQueryRenamedEvent event) {
        if (!(event.data() instanceof ShellDBQueryTreeItem<?> queryItem)
                || queryItem.getTreeView() != this.treeView) {
            return;
        }
        ShellDBQueryMainTab tab = this.getQueryTab(event.queryId());
        if (tab != null) {
            tab.query().setName(event.newQueryName());
            tab.flush();
        }
        if (this.queryChangedHandler != null) {
            this.queryChangedHandler.accept(queryItem.value());
        }
    }

    /**
     * 执行on终端Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTerminalOpen(ShellDBTerminalOpenEvent event) {
        if (!(event.data() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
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
        if (!(event.data() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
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
        if (!(event.data() instanceof ShellHsqldbSchemaTreeItem dbItem)) {
            return;
        }
        this.closeSchemaTabs(dbItem.schema());
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellHsqldbQueryUtil.refreshIndex(this.getClient());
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
    private ShellDBTableDesignTab getTableDesignTab(String schema, String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBTableDesignTab designTab
                    && StringUtil.equalsIgnoreCase(designTab.scope(), schema)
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
            ShellDBTableDesignTab tab = this.getTableDesignTab(schema, tableName);
            if (tab != null) {
                tab.closeTab();
            }
        }
    }

    /** 表重命名后原地刷新设计页（按旧名定位、新名重载）。 */
    private void reloadTableDesignTab(String schema, String oldName, String newName) {
        ShellDBTableDesignTab tab = this.getTableDesignTab(schema, oldName);
        if (tab != null) {
            tab.reloadRenamed(newName);
        }
    }

    /** 视图重命名后原地刷新设计页。 */
    private void reloadViewDesignTab(String schema, String oldName, String newName) {
        ShellDBViewDesignTab tab = this.getViewDesignTab(schema, oldName);
        if (tab != null) {
            tab.reloadRenamed(newName);
        }
    }

    /** Hsqldb 函数/过程重命名后原地刷新设计页。 */
    private void reloadRoutineDesignTabs(ShellHsqldbSchemaTreeItem dbItem, String oldName, String newName) {
        ShellDBFunctionDesignTab functionTab = this.getFunctionDesignTab(dbItem, oldName);
        if (functionTab != null) {
            functionTab.reloadRenamed(newName);
        }
        ShellDBProcedureDesignTab procedureTab = this.getProcedureDesignTab(dbItem, oldName);
        if (procedureTab != null) {
            procedureTab.reloadRenamed(newName);
        }
    }

    /** Hsqldb 序列重命名后原地刷新公共设计页。 */
    private void reloadSequenceDesignTab(String schema, String oldName, String newName) {
        ShellDBSequenceDesignTab tab = this.getSequenceDesignTab(schema, oldName);
        if (tab != null) {
            tab.reloadRenamed(newName);
        }
    }

    /**
     * 获取视图DesignTab
     *
     * @param schema 参数
     * @param viewName 视图名称
     * @return 获取到的视图DesignTab
     */
    private ShellDBViewDesignTab getViewDesignTab(String schema, String viewName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBViewDesignTab designTab
                    && StringUtil.equalsIgnoreCase(designTab.scope(), schema)
                    && StringUtil.equalsIgnoreCase(designTab.viewName(), viewName)) {
                return designTab;
            }
        }
        return null;
    }

    /**
     * 获取统一函数设计页。
     */
    private ShellDBFunctionDesignTab getFunctionDesignTab(ShellFunctionTarget<?> target, String functionName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBFunctionDesignTab designTab && ShellDBTabIdentity.sameScope(designTab.target(), target)
                    && StringUtil.equals(functionName, designTab.functionName())) {
                return designTab;
            }
        }
        return null;
    }

    /**
     * 获取统一过程设计页。
     */
    private ShellDBProcedureDesignTab getProcedureDesignTab(ShellProcedureTarget<?> target, String procedureName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBProcedureDesignTab designTab && ShellDBTabIdentity.sameScope(designTab.target(), target)
                    && StringUtil.equals(procedureName, designTab.procedureName())) {
                return designTab;
            }
        }
        return null;
    }

    /**
     * 关闭函数/过程设计页。
     */
    private void closeRoutineDesignTabs(ShellHsqldbSchemaTreeItem dbItem, String... names) {
        for (String name : names) {
            ShellDBFunctionDesignTab functionTab = this.getFunctionDesignTab(dbItem, name);
            if (functionTab != null) {
                functionTab.closeTab();
            }
            ShellDBProcedureDesignTab procedureTab = this.getProcedureDesignTab(dbItem, name);
            if (procedureTab != null) {
                procedureTab.closeTab();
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
    private ShellDBSequenceDesignTab getSequenceDesignTab(String schema, String sequenceName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBSequenceDesignTab designTab
                    && StringUtil.equalsIgnoreCase(designTab.scope(), schema)
                    && (StringUtil.isBlank(sequenceName)
                    ? StringUtil.isBlank(designTab.sequenceName())
                    : StringUtil.equalsIgnoreCase(designTab.sequenceName(), sequenceName))) {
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
            ShellDBSequenceDesignTab tab = this.getSequenceDesignTab(schema, sequenceName);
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
            ShellDBViewDesignTab tab = this.getViewDesignTab(schema, viewName);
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

    /**
     * 数据库对象变更事件（新增、结构变更、重命名、删除）
     * <p>
     * 四种动作对已打开页面而言都只需刷新对象列表缓存，
     * 具体对象种类由事件自身声明，不再为每种对象、每种动作各写一份相同的处理模板。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onObjectChanged(ShellDBObjectChangedEvent event) {
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        switch (event.objectKind()) {
            case DATABASE -> {
                // 库/模式列表与当前作用域缓存都可能失效
                ShellHsqldbQueryUtil.refreshDatabases(this.getClient());
                ShellHsqldbQueryUtil.refreshIndex(this.getClient());
            }
            case TABLE -> ShellHsqldbQueryUtil.refreshTables(this.getClient());
            case VIEW -> ShellHsqldbQueryUtil.refreshViews(this.getClient());
            case SCHEMA -> ShellHsqldbQueryUtil.refreshIndex(this.getClient());
            case INDEX, TRIGGER, TYPE -> {
                // 这些对象不参与查询补全缓存，也不影响作用域数据
                return;
            }
            default -> {
                // 未参与补全的对象族
                return;
            }
        }
        // 变更可能发生在其它库/模式：当前作用域已由上面的 refreshXxx 精确刷新，
        // 其余作用域统一失效，下次激活时重新拉取，避免补全读到旧数据
        ShellHsqldbQueryUtil.invalidateOtherScopes(this.getClient());
    }
}
