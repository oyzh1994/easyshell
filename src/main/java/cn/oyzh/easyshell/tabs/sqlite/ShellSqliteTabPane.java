package cn.oyzh.easyshell.tabs.sqlite;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.tabs.db.ShellDBTabIdentity;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionAddedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDesignEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionAlertedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDroppedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionRenamedEvent;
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
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexRenamedEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerRenamedEvent;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexDesignEvent;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerDesignEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerDroppedEvent;
import cn.oyzh.easyshell.tabs.db.ShellDBTriggerDesignTab;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexDroppedEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryAddEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryDeletedEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryOpenEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryRenamedEvent;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryUtil;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.sqlite.function.ShellSqliteFunctionDesignTab;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTab;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab;
import cn.oyzh.easyshell.tabs.sqlite.home.ShellSqliteHomeTab;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;

import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;

import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.table.ShellSqliteTableTreeItem;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewTreeItem;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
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
 * SQLite 标签页容器。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class ShellSqliteTabPane extends RichTabPane implements FXEventListener, DBDialectObject {

    private SimpleObjectProperty<ShellSqliteClient> clientProperty;

    /**
     * 树视图
     */
    private ShellSqliteTreeView treeView;

    private Consumer<String> viewAddedHandler;

    private Runnable viewCountChangedHandler;

    private Consumer<String> tableAddedHandler;

    private Runnable tableCountChangedHandler;

    private Consumer<ShellQuery> queryChangedHandler;

    private Consumer<ShellQuery> queryDeletedHandler;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellSqliteClient client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellSqliteClient getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    @Override
    public DBDialect getDialect() {
        ShellSqliteClient client = this.getClient();
        return client == null ? null : client.getDialect();
    }

    /**
     * 获取客户端属性
     *
     * @return 客户端属性
     */
    public SimpleObjectProperty<ShellSqliteClient> clientProperty() {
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
    public ShellSqliteTreeView getTreeView() {
        return treeView;
    }

    /**
     * 设置数据库树
     *
     * @param treeView 数据库树
     */
    public void setTreeView(ShellSqliteTreeView treeView) {
        this.treeView = treeView;
    }

    /**
     * 判断事件节点是否属于本 TabPane 对应的数据库树
     * <p>
     * 事件总线是全局的：同一事件会广播给所有已注册的 {@link ShellSqliteTabPane} 实例，
     * 其中包含连接尚未初始化完成、treeView 尚未绑定的实例。事件处理器必须先确认
     * 事件来源节点属于本树，否则不能以 {@code this.treeView.root()} 为入口打开设计页。
     *
     * @param dbItem 事件携带的作用域节点
     * @return 属于本树返回 true
     */
    private boolean owns(ShellDBTreeItem<?, ?> dbItem) {
        return this.treeView != null && dbItem != null && dbItem.getTreeView() == this.treeView;
    }

    /**
     * 设置视图新增处理器
     *
     * @param viewAddedHandler 视图新增处理器
     */
    public void setViewAddedHandler(Consumer<String> viewAddedHandler) {
        this.viewAddedHandler = viewAddedHandler;
    }

    /**
     * 设置视图数量变更处理器
     *
     * @param viewCountChangedHandler 视图数量变更处理器
     */
    public void setViewCountChangedHandler(Runnable viewCountChangedHandler) {
        this.viewCountChangedHandler = viewCountChangedHandler;
    }

    /**
     * 设置表新增处理器
     *
     * @param tableAddedHandler 表新增处理器
     */
    public void setTableAddedHandler(Consumer<String> tableAddedHandler) {
        this.tableAddedHandler = tableAddedHandler;
    }

    /**
     * 设置表数量变更处理器
     *
     * @param tableCountChangedHandler 表数量变更处理器
     */
    public void setTableCountChangedHandler(Runnable tableCountChangedHandler) {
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
            this.closeTab(ShellSqliteHomeTab.class);
        }
    }

    /**
     * 初始化HomeTab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            this.addTab(new ShellSqliteHomeTab());
        }
    }

    /**
     * 获取主页标签页
     *
     * @return 主页标签页
     */
    public ShellSqliteHomeTab getHomeTab() {
        return this.getTab(ShellSqliteHomeTab.class);
    }

    /**
     * 显示主页
     */
    public void showHome() {
        this.initHomeTab();
        ShellSqliteHomeTab tab = this.getHomeTab();
        if (tab != null) {
            this.select(tab);
        }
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
        if (!view) {
            this.openTableRecord(objectName);
            return;
        }
        this.openViewRecord(objectName);
    }

    /**
     * 打开表记录标签页
     *
     * @param tableName 表名称
     */
    public void openTableRecord(String tableName) {
        ShellDBRecordTab tab = this.getRecordTab(tableName);
        if (tab == null) {
            ShellSqliteTableTreeItem item = this.treeView == null ? null : this.treeView.findTableItem(tableName);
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
        ShellDBRecordTab tab = this.getRecordTab(viewName);
        if (tab == null) {
            ShellSqliteViewTreeItem item = this.treeView == null ? null : this.treeView.findViewItem(viewName);
            if (item == null) {
                return;
            }
            try {
                item.columns();
            } catch (Exception ex) {
                this.openViewDesign(viewName);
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
        if (this.treeView == null) {
            return;
        }
        this.openTerminal(this.treeView.root());
    }

    /**
     * 打开终端标签页
     *
     * @param dbItem 数据库树节点
     */
    public void openTerminal(ShellSqliteRootTreeItem dbItem) {
        if (dbItem == null) {
            return;
        }
        ShellDBTerminalTab tab = new ShellDBTerminalTab();
        this.addTab(tab);
        tab.init(ShellTerminalTargets.of(dbItem));
        this.select(tab);
    }

    /**
     * 打开表设计标签页
     *
     * @param tableName 表名称
     */
    public void openTableDesign(String tableName) {
        if (this.treeView == null) {
            return;
        }
        this.openTableDesign(tableName, this.treeView.root());
    }

    /**
     * 打开表设计标签页
     * <p>
     * 事件处理路径直接使用事件携带的作用域节点，避免依赖 {@code this.treeView}，
     * 从而规避未绑定树视图的实例收到广播事件时空指针。
     *
     * @param tableName 表名称
     * @param dbItem    数据库树节点
     */
    public void openTableDesign(String tableName, ShellSqliteRootTreeItem dbItem) {
        if (dbItem == null) {
            return;
        }
        for (Tab item : this.getTabs()) {
            if (item instanceof ShellDBTableDesignTab tab && tableName != null
                    && tableName.equals(tab.tableName())) {
                this.select(tab);
                return;
            }
        }
        SQLiteTable table = tableName == null ? null
                : this.getClient().selectTable(this.getClient().tableParam(null, null, tableName));
        ShellDBTableDesignTab tab = new ShellDBTableDesignTab();
        this.addTab(tab);
        tab.init(table, dbItem);
        this.select(tab);
    }

    /**
     * 打开视图设计标签页
     *
     * @param viewName 视图名称
     */
    public void openViewDesign(String viewName) {
        if (this.treeView == null) {
            return;
        }
        this.openViewDesign(viewName, this.treeView.root());
    }

    /**
     * 打开视图设计标签页
     *
     * @param viewName 视图名称
     * @param dbItem   数据库树节点
     */
    public void openViewDesign(String viewName, ShellSqliteRootTreeItem dbItem) {
        if (dbItem == null) {
            return;
        }
        for (Tab item : this.getTabs()) {
            if (item instanceof ShellDBViewDesignTab tab && viewName != null
                    && viewName.equals(tab.viewName())) {
                this.select(tab);
                return;
            }
        }
        SQLiteView view = viewName == null ? null
                : this.getClient().selectView(this.getClient().viewParam(null, null, viewName));
        ShellDBViewDesignTab tab = new ShellDBViewDesignTab();
        this.addTab(tab);
        tab.init(view, dbItem);
        this.select(tab);
    }

    /**
     * 打开函数设计标签页
     *
     * @param functionName 函数名称
     */
    public void openFunctionDesign(String functionName) {
        if (this.treeView == null) {
            return;
        }
        this.openFunctionDesign(functionName, this.treeView.root());
    }

    /**
     * 打开函数设计标签页
     *
     * @param functionName 函数名称
     * @param dbItem       数据库树节点
     */
    public void openFunctionDesign(String functionName, ShellSqliteRootTreeItem dbItem) {
        if (dbItem == null) {
            return;
        }
        ShellSqliteFunctionDesignTab existing = this.getFunctionDesignTab(functionName);
        if (existing != null) {
            this.select(existing);
            return;
        }
        SQLiteFunction function = null;
        if (functionName != null) {
            function = this.getClient().<SQLiteFunction>selectFunctions(null, null).stream()
                    .filter(item -> functionName.equals(item.getName()))
                    .findFirst().orElse(null);
        }
        ShellSqliteFunctionDesignTab tab = new ShellSqliteFunctionDesignTab();
        this.addTab(tab);
        tab.init(function, dbItem);
        this.select(tab);
    }

    /**
     * 获取函数设计tab
     *
     * @param functionName 函数名称
     * @return 匹配的设计tab，无匹配返回null
     */
    private ShellSqliteFunctionDesignTab getFunctionDesignTab(String functionName) {
        if (functionName == null) {
            return null;
        }
        for (Tab item : this.getTabs()) {
            if (item instanceof ShellSqliteFunctionDesignTab tab
                    && functionName.equals(tab.functionName())) {
                return tab;
            }
        }
        return null;
    }

    /**
     * 执行on表Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableOpen(ShellDBTableOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        this.openObject(event.tableName(), false);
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
            JulLog.error("Exception caught", ex);
        }
    }

    /**
     * 执行on表Changed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAlerted(ShellDBTableAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.tableName());
        if (tab != null) {
            tab.reload();
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellSqliteQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表清空事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableCleared(ShellDBTableClearedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.tableName());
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
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.tableName());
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
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem)
                || dbItem.getTreeView() != this.treeView) {
            return;
        }
        if (this.tableAddedHandler != null) {
            this.tableAddedHandler.accept(event.tableName());
        }
        if (this.tableCountChangedHandler != null) {
            this.tableCountChangedHandler.run();
        }
    }

    /**
     * 表删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableDropped(ShellDBTableDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.tableName());
        if (tab != null) {
            tab.closeTab();
        }
        // 删除表时同步关闭其设计页，避免残留旧对象状态
        ShellDBTableDesignTab designTab = this.getTableDesignTab(event.tableName());
        if (designTab != null) {
            designTab.closeTab();
        }
        if (this.tableCountChangedHandler != null) {
            this.tableCountChangedHandler.run();
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellSqliteQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableRenamed(ShellDBTableRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.tableName());
        if (tab != null) {
            // 旧实现关闭记录页会造成 tree 与 tab 内容错开；改为原地更新名称并刷新
            tab.reloadRenamed(event.getNewTableName());
        }
        // 设计页原地刷新为新名，保持与 tree 选中项一致
        ShellDBTableDesignTab designTab = this.getTableDesignTab(event.tableName());
        if (designTab != null) {
            // 旧实现关闭设计页会造成 tree 与 tab 内容错开；改为原地刷新
            designTab.reloadRenamed(event.getNewTableName());
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellSqliteQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 执行on视图Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewOpen(ShellDBViewOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        this.openObject(event.viewName(), true);
    }

    /**
     * 执行on视图Design处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDesign(ShellDBViewDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        this.openViewDesign(event.viewName(), dbItem);
    }

    /**
     * 执行on视图Changed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewAlerted(ShellDBViewAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.viewName());
        if (tab != null) {
            tab.reload();
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellSqliteQueryUtil.refreshViews(this.getClient());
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
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem)
                || dbItem.getTreeView() != this.treeView) {
            return;
        }
        if (this.viewAddedHandler != null) {
            this.viewAddedHandler.accept(event.viewName());
        }
        if (this.viewCountChangedHandler != null) {
            this.viewCountChangedHandler.run();
        }
    }

    /**
     * 视图删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDropped(ShellDBViewDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.viewName());
        if (tab != null) {
            tab.closeTab();
        }
        // 删除视图时同步关闭其设计页，避免残留旧对象状态
        ShellDBViewDesignTab designTab = this.getViewDesignTab(event.viewName());
        if (designTab != null) {
            designTab.closeTab();
        }
        if (this.viewCountChangedHandler != null) {
            this.viewCountChangedHandler.run();
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellSqliteQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewRenamed(ShellDBViewRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.viewName());
        if (tab != null) {
            // 旧实现关闭记录页会造成 tree 与 tab 内容错开；改为原地更新名称并刷新
            tab.reloadRenamed(event.getNewViewName());
        }
        // 设计页原地刷新为新名，保持与 tree 选中项一致
        ShellDBViewDesignTab designTab = this.getViewDesignTab(event.viewName());
        if (designTab != null) {
            // 旧实现关闭设计页会造成 tree 与 tab 内容错开；改为原地刷新
            designTab.reloadRenamed(event.getNewViewName());
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellSqliteQueryUtil.refreshViews(this.getClient());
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
            JulLog.error("Exception caught", ex);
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
    /**
     * trigger重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerRenamed(ShellDBTriggerRenamedEvent event) {
        // 仅处理当前数据库类型的事件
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
            JulLog.error("Exception caught", ex);
        }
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
            JulLog.error("Exception caught", ex);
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
            JulLog.error("Exception caught", ex);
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
    /**
     * index重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexRenamed(ShellDBIndexRenamedEvent event) {
        // 仅处理当前数据库类型的事件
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
            JulLog.error("Exception caught", ex);
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellSqliteQueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 执行on索引Dropped处理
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
            JulLog.error("Exception caught", ex);
        }
        // 缓存刷新统一由对象变更事件（onObjectChanged）处理
        // ShellSqliteQueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 执行onFunctionDesign处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDesign(ShellDBFunctionDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        this.openFunctionDesign(event.functionName(), dbItem);
    }

    /**
     * 函数新增事件
     * <p>
     * SQLite 的函数没有查询补全缓存（视图型函数除外），新增后只需刷新树上的函数分组；
     * 视图型函数同时按视图处理，回填视图节点并刷新视图缓存。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionAdded(ShellDBFunctionAddedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem rootItem)
                || rootItem.getTreeView() != this.treeView) {
            return;
        }
        ShellDBFunctionsTreeItem<?> group = rootItem.getFunctionTypeChild();
        if (group != null) {
            // 未加载的分组不主动拉取数据，只更新显示内容
            if (group.isLoaded()) {
                group.reloadChild();
            } else {
                group.refresh();
            }
        }
        if (event.data() instanceof SQLiteFunction function) {
            this.applyViewFunction(function);
        }
    }

    /**
     * 执行onFunctionChanged处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionAlerted(ShellDBFunctionAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        if (event.data() instanceof SQLiteFunction function) {
            this.applyViewFunction(function);
        }
    }

    /**
     * 函数删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDropped(ShellDBFunctionDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellSqliteFunctionDesignTab tab = this.getFunctionDesignTab(event.functionName());
        if (tab != null) {
            tab.closeTab();
        }
    }

    /**
     * 函数重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionRenamed(ShellDBFunctionRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellSqliteFunctionDesignTab tab = this.getFunctionDesignTab(event.functionName());
        if (tab != null) {
            // 旧实现关闭 tab 会造成 tree 与 tab 内容错开；改为原地刷新
            tab.reloadRenamed(event.getNewFunctionName());
        }
    }

    /**
     * 视图型函数按视图处理
     * <p>
     * SQLite 的视图在内部以函数对象描述，新增/变更后需要回填视图节点并刷新视图缓存。
     *
     * @param function 函数对象
     */
    private void applyViewFunction(SQLiteFunction function) {
        if (!SQLiteFunction.KIND_TABLE_VIEW.equals(function.getKind())) {
            return;
        }
        if (this.viewAddedHandler != null) {
            this.viewAddedHandler.accept(function.getName());
        }
        ShellSqliteQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 查询新增事件
     * <p>
     * 查询分组的「新增查询」通过事件发布，SQLite 必须先确认事件来源于本树再新建查询 tab，
     * 否则多连接场景下未绑定树视图的实例收不到或误处理事件。
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryAdd(ShellDBQueryAddEvent event) {
        if (!(event.data() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        try {
            ShellDBQueryMainTab tab = new ShellDBQueryMainTab();
            this.addTab(tab);
            this.select(tab);
            tab.init(new ShellQuery(), ShellQueryTargets.of(dbItem));
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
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
//    private void onQueryChanged(ShellSqliteQueryChangedEvent event) {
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
        if (!(event.data() instanceof ShellSqliteRootTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        this.openTerminal(dbItem);
    }

    /**
     * 获取记录Tab
     *
     * @param tableName 表名称
     * @return 获取到的记录Tab
     */
    private ShellDBRecordTab getRecordTab(String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBRecordTab recordTab
                    && recordTab.target() != null
                    && StringUtil.equals(recordTab.target().objectName(), tableName)) {
                return recordTab;
            }
        }
        return null;
    }

    /**
     * 查找表设计tab
     *
     * @param tableName 表名称
     * @return 结果
     */
    private ShellDBTableDesignTab getTableDesignTab(String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBTableDesignTab designTab
                    && StringUtil.equals(tableName, designTab.tableName())) {
                return designTab;
            }
        }
        return null;
    }

    /**
     * 查找视图设计tab
     *
     * @param viewName 视图名称
     * @return 结果
     */
    private ShellDBViewDesignTab getViewDesignTab(String viewName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBViewDesignTab designTab
                    && StringUtil.equals(viewName, designTab.viewName())) {
                return designTab;
            }
        }
        return null;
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
                ShellSqliteQueryUtil.refreshDatabases(this.getClient());
                ShellSqliteQueryUtil.refreshIndex(this.getClient());
            }
            case TABLE -> ShellSqliteQueryUtil.refreshTables(this.getClient());
            case VIEW -> ShellSqliteQueryUtil.refreshViews(this.getClient());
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
        ShellSqliteQueryUtil.invalidateOtherScopes(this.getClient());
    }
}
