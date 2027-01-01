package cn.oyzh.easyshell.tabs.phoenix;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryAddEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryDeletedEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryOpenEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryRenamedEvent;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexDesignEvent;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexDroppedEvent;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexRenamedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableAddedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableAlertedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableDesignEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableClearedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableDroppedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableOpenEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableRenamedEvent;
import cn.oyzh.easyshell.event.db.table.ShellDBTableTruncatedEvent;
import cn.oyzh.easyshell.event.db.terminal.ShellDBTerminalOpenEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceDesignEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceDroppedEvent;
import cn.oyzh.easyshell.event.db.sequence.ShellDBSequenceRenamedEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewAddedEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewAlertedEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewDesignEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewDroppedEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewOpenEvent;
import cn.oyzh.easyshell.event.db.view.ShellDBViewRenamedEvent;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.tabs.phoenix.home.ShellPhoenixHomeTab;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTab;
import cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTab;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabUtil;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab;
import cn.oyzh.easyshell.trees.phoenix.ShellPhoenixTreeView;
import cn.oyzh.easyshell.trees.phoenix.root.ShellPhoenixRootTreeItem;
import cn.oyzh.easyshell.trees.phoenix.schema.ShellPhoenixSchemaTreeItem;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.easyshell.trees.phoenix.table.ShellPhoenixTableTreeItem;
import cn.oyzh.easyshell.trees.phoenix.view.ShellPhoenixViewTreeItem;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.ShellDBTabIdentity;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.event.FXEventListener;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.function.Consumer;

/**
 * Phoenix 标签页容器。
 * <p>
 * 承载原生支持的页面：主页、查询、表/视图设计、索引设计、表/视图记录与终端；
 * 触发器、函数、过程、序列、独立类型、事件等 Phoenix 不支持的对象页面不提供。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellPhoenixTabPane extends RichTabPane implements FXEventListener, DBDialectObject {

    private SimpleObjectProperty<ShellPhoenixClient> clientProperty;

    /**
     * 树视图
     */
    private ShellPhoenixTreeView treeView;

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
    public void setClient(ShellPhoenixClient client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellPhoenixClient getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    @Override
    public DBDialect getDialect() {
        ShellPhoenixClient client = this.getClient();
        return client == null ? null : client.getDialect();
    }

    /**
     * 获取客户端属性
     *
     * @return 客户端属性
     */
    public SimpleObjectProperty<ShellPhoenixClient> clientProperty() {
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
    public ShellPhoenixTreeView getTreeView() {
        return treeView;
    }

    /**
     * 设置数据库树
     *
     * @param treeView 数据库树
     */
    public void setTreeView(ShellPhoenixTreeView treeView) {
        this.treeView = treeView;
    }

    /**
     * 判断事件节点是否属于当前页签的数据库树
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
     * 刷新主页标签页
     */
    private void flushHomeTab() {
        if (this.getClient() == null || this.getClient().getState() == ShellConnState.CLOSED) {
            return;
        }
        if (this.tabsEmpty()) {
            this.initHomeTab();
        } else if (this.tabsSize() > 1 && this.getHomeTab() != null) {
            this.closeTab(ShellPhoenixHomeTab.class);
        }
    }

    /**
     * 初始化主页标签页
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            this.addTab(new ShellPhoenixHomeTab());
        }
    }

    /**
     * 获取主页标签页
     *
     * @return 主页标签页
     */
    public ShellPhoenixHomeTab getHomeTab() {
        return this.getTab(ShellPhoenixHomeTab.class);
    }

    /**
     * 显示主页
     */
    public void showHome() {
        this.initHomeTab();
        ShellPhoenixHomeTab tab = this.getHomeTab();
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
        this.openObject(null, objectName, view);
    }

    /**
     * 在指定作用域下打开对象记录标签页
     *
     * @param scopeItem  作用域节点，为空时全树查找
     * @param objectName 对象名称
     * @param view       是否视图
     */
    public void openObject(ShellDBTreeItem<?, ?> scopeItem, String objectName, boolean view) {
        if (!view) {
            this.openTableRecord(scopeItem, objectName);
            return;
        }
        this.openViewRecord(scopeItem, objectName);
    }

    /**
     * 打开表记录标签页
     *
     * @param tableName 表名称
     */
    public void openTableRecord(String tableName) {
        this.openTableRecord(null, tableName);
    }

    /**
     * 在指定作用域下打开表记录标签页
     *
     * @param scopeItem 作用域节点，为空时全树查找
     * @param tableName 表名称
     */
    public void openTableRecord(ShellDBTreeItem<?, ?> scopeItem, String tableName) {
        ShellDBRecordTab tab = this.getRecordTab(scopeItem, tableName);
        if (tab == null) {
            ShellPhoenixTableTreeItem item = this.treeView == null ? null : this.treeView.findTableItem(scopeItem, tableName);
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
        this.openViewRecord(null, viewName);
    }

    /**
     * 在指定作用域下打开视图记录标签页
     *
     * @param scopeItem 作用域节点，为空时全树查找
     * @param viewName  视图名称
     */
    public void openViewRecord(ShellDBTreeItem<?, ?> scopeItem, String viewName) {
        ShellDBRecordTab tab = this.getRecordTab(scopeItem, viewName);
        if (tab == null) {
            ShellPhoenixViewTreeItem item = this.treeView == null ? null : this.treeView.findViewItem(scopeItem, viewName);
            if (item == null) {
                return;
            }
            try {
                item.columns();
            } catch (Exception ex) {
                // 复杂或损坏视图读取列元数据失败时降级打开视图设计页，避免点击无任何反馈
                if (scopeItem instanceof ShellViewTarget<?> target) {
                    this.openViewDesign(viewName, target);
                } else {
                    this.openViewDesign(viewName);
                }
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
    public void openTerminal(ShellDBTreeItem<?, ?> dbItem) {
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
        ShellTableTarget<?> target = this.treeView.root().schemaItem(null);
        this.openTableDesign(tableName, target);
    }

    /**
     * 打开表设计标签页
     *
     * @param tableName 表名称
     * @param dbItem    作用域节点
     */
    public void openTableDesign(String tableName, ShellTableTarget<?> dbItem) {
        if (dbItem == null) {
            return;
        }
        for (Tab item : this.getTabs()) {
            if (item instanceof ShellDBTableDesignTab tab && tableName != null
                    && StringUtil.equals(tableName, tab.tableName())) {
                this.select(tab);
                return;
            }
        }
        String dbName = dbItem instanceof ShellDBTreeItem<?, ?> item ? item.dbName() : null;
        String schema = dbItem instanceof ShellDBTreeItem<?, ?> item ? item.schema() : null;
        DBTable table = tableName == null ? null
                : this.getClient().selectTable(this.getClient().tableParam(dbName, schema, tableName));
        ShellDBTableDesignTab tab = new ShellDBTableDesignTab();
        tab.init(table, dbItem);
        this.addTab(tab);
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
        ShellViewTarget<?> target = this.treeView.root().schemaItem(null);
        this.openViewDesign(viewName, target);
    }

    /**
     * 打开视图设计标签页
     *
     * @param viewName 视图名称
     * @param dbItem   作用域节点
     */
    public void openViewDesign(String viewName, ShellViewTarget<?> dbItem) {
        if (dbItem == null) {
            return;
        }
        for (Tab item : this.getTabs()) {
            if (item instanceof ShellDBViewDesignTab tab && viewName != null
                    && StringUtil.equals(viewName, tab.viewName())) {
                this.select(tab);
                return;
            }
        }
        String dbName = dbItem instanceof ShellDBTreeItem<?, ?> item ? item.dbName() : null;
        String schema = dbItem instanceof ShellDBTreeItem<?, ?> item ? item.schema() : null;
        DBView view = viewName == null ? null : this.getClient().selectView(this.getClient().viewParam(dbName, schema, viewName));
        ShellDBViewDesignTab tab = new ShellDBViewDesignTab();
        tab.init(view, dbItem);
        this.addTab(tab);
        this.select(tab);
    }

    /**
     * 表设计事件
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
            JulLog.error("Phoenix operation failed", ex);
        }
    }

    /**
     * 视图设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDesign(ShellDBViewDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        if (dbItem instanceof ShellViewTarget<?> target) {
            this.openViewDesign(event.viewName(), target);
        }
    }

    /**
     * 表打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableOpen(ShellDBTableOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        this.openObject(dbItem, event.tableName(), false);
    }

    /**
     * 表变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAlerted(ShellDBTableAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem, event.tableName());
        if (tab != null) {
            tab.reload();
        }
    }

    /**
     * 表清空事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableCleared(ShellDBTableClearedEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem, event.tableName());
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
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem, event.tableName());
        if (tab != null) {
            tab.reload();
        }
    }

    /**
     * 表新增事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAdded(ShellDBTableAddedEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem)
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
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem, event.tableName());
        if (tab != null) {
            tab.closeTab();
        }
        ShellDBTableDesignTab designTab = this.getTableDesignTab(event.tableName());
        if (designTab != null) {
            designTab.closeTab();
        }
        if (this.tableCountChangedHandler != null) {
            this.tableCountChangedHandler.run();
        }
    }

    /**
     * 表重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableRenamed(ShellDBTableRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem, event.tableName());
        if (tab != null) {
            tab.closeTab();
            this.openTableRecord(dbItem, event.getNewTableName());
        }
        ShellDBTableDesignTab designTab = this.getTableDesignTab(event.tableName());
        if (designTab != null) {
            designTab.reloadRenamed(event.getNewTableName());
        }
    }

    /**
     * 视图打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewOpen(ShellDBViewOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        this.openObject(dbItem, event.viewName(), true);
    }

    /**
     * 视图变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewAlerted(ShellDBViewAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem, event.viewName());
        if (tab != null) {
            tab.reload();
        }
    }

    /**
     * 视图新增事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewAdded(ShellDBViewAddedEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem)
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
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem, event.viewName());
        if (tab != null) {
            tab.closeTab();
        }
        ShellDBViewDesignTab designTab = this.getViewDesignTab(event.viewName());
        if (designTab != null) {
            designTab.closeTab();
        }
        if (this.viewCountChangedHandler != null) {
            this.viewCountChangedHandler.run();
        }
    }

    /**
     * 视图重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewRenamed(ShellDBViewRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(dbItem, event.viewName());
        if (tab != null) {
            tab.closeTab();
            this.openViewRecord(dbItem, event.getNewViewName());
        }
        ShellDBViewDesignTab designTab = this.getViewDesignTab(event.viewName());
        if (designTab != null) {
            designTab.reloadRenamed(event.getNewViewName());
        }
    }

    /**
     * 查询新增事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryAdd(ShellDBQueryAddEvent event) {
        if (!(event.data() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        try {
            ShellDBQueryMainTab tab = new ShellDBQueryMainTab();
            this.addTab(tab);
            this.select(tab);
            tab.init(new ShellQuery(), ShellQueryTargets.of(dbItem));
        } catch (Exception ex) {
            JulLog.error("Phoenix operation failed", ex);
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
     * 终端打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTerminalOpen(ShellDBTerminalOpenEvent event) {
        if (!(event.data() instanceof ShellDBTreeItem<?, ?> dbItem) || !this.owns(dbItem)) {
            return;
        }
        this.openTerminal(dbItem);
    }

    /**
     * 获取记录页签
     *
     * @param tableName 表名称
     * @return 记录页签
     */
    private ShellDBRecordTab getRecordTab(String tableName) {
        return this.getRecordTab(null, tableName);
    }

    /**
     * 获取记录页签
     *
     * @param scopeItem  作用域节点，为空时不限制作用域
     * @param objectName 对象名称
     * @return 记录页签
     */
    private ShellDBRecordTab getRecordTab(ShellDBTreeItem<?, ?> scopeItem, String objectName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBRecordTab recordTab
                    && recordTab.target() != null
                    && StringUtil.equals(recordTab.target().objectName(), objectName)
                    && (scopeItem == null || StringUtil.equals(recordTab.target().scope(), scopeItem.scopeName()))) {
                return recordTab;
            }
        }
        return null;
    }

    /**
     * 获取查询页签
     *
     * @param queryId 查询标识
     * @return 查询页签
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
     * 查找表设计页签
     *
     * @param tableName 表名称
     * @return 设计页签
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
     * 查找视图设计页签
     *
     * @param viewName 视图名称
     * @return 设计页签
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
     * 打开序列设计标签页
     *
     * @param sequence 序列对象
     * @param target   序列作用域节点
     */
    public void openSequenceDesign(DBSequence sequence, ShellSequenceTarget<?> target) {
        ShellDBSequenceDesignTab existing = this.getSequenceDesignTab(target, sequence == null ? null : sequence.getName());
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
     * 序列设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceDesign(ShellDBSequenceDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellPhoenixSchemaTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        try {
            this.openSequenceDesign(event.data(), dbItem);
        } catch (Exception ex) {
            JulLog.error("Phoenix operation failed", ex);
        }
    }

    /**
     * 序列删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceDropped(ShellDBSequenceDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellPhoenixSchemaTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        try {
            ShellDBSequenceDesignTab tab = this.getSequenceDesignTab(dbItem, event.sequenceName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            JulLog.error("Phoenix operation failed", ex);
        }
    }

    /**
     * 序列重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceRenamed(ShellDBSequenceRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellPhoenixSchemaTreeItem dbItem) || !this.owns(dbItem)) {
            return;
        }
        try {
            ShellDBSequenceDesignTab tab = this.getSequenceDesignTab(dbItem, event.sequenceName());
            if (tab != null) {
                tab.reloadRenamed(event.getNewSequenceName());
            }
        } catch (Exception ex) {
            JulLog.error("Phoenix operation failed", ex);
        }
    }

    /**
     * 查找序列设计页签
     *
     * @param target       序列作用域节点
     * @param sequenceName 序列名称
     * @return 设计页签
     */
    private ShellDBSequenceDesignTab getSequenceDesignTab(ShellSequenceTarget<?> target, String sequenceName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBSequenceDesignTab designTab
                    && ShellDBTabIdentity.sameScope(designTab.target(), target)
                    && StringUtil.equals(sequenceName, designTab.sequenceName())) {
                return designTab;
            }
        }
        return null;
    }

    /**
     * 索引设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexDesign(ShellDBIndexDesignEvent event) {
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
            JulLog.error("Phoenix operation failed", ex);
        }
    }

    /**
     * 索引重命名事件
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
                tab.reloadRenamed(event.newIndexName());
            }
        } catch (Exception ex) {
            JulLog.error("Phoenix operation failed", ex);
        }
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
            JulLog.error("Phoenix operation failed", ex);
        }
    }

    /**
     * 查找索引设计页签
     *
     * @param target    索引设计目标
     * @param indexName 索引名称
     * @return 设计页签
     */
    private ShellDBIndexDesignTab getIndexDesignTab(ShellIndexTarget target, String indexName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBIndexDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)) {
                if (StringUtil.isBlank(indexName) ? tab1.isNew() : StringUtil.equals(indexName, tab1.indexName())) {
                    return tab1;
                }
            }
        }
        return null;
    }
}
