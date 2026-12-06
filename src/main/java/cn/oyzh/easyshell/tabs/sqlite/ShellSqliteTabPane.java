package cn.oyzh.easyshell.tabs.sqlite;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDesignEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionAlertedEvent;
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
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.event.db.index.ShellIndexRenamedEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellTriggerRenamedEvent;
import cn.oyzh.easyshell.event.db.index.ShellIndexDesignEvent;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.event.db.trigger.ShellTriggerDesignEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellTriggerDroppedEvent;
import cn.oyzh.easyshell.tabs.db.trigger.ShellTriggerDesignTab;
import cn.oyzh.easyshell.event.db.index.ShellIndexDroppedEvent;
import cn.oyzh.easyshell.event.sqlite.query.ShellSqliteQueryChangedEvent;
import cn.oyzh.easyshell.event.sqlite.query.ShellSqliteQueryDeletedEvent;
import cn.oyzh.easyshell.event.sqlite.query.ShellSqliteQueryOpenEvent;
import cn.oyzh.easyshell.event.sqlite.query.ShellSqliteQueryRenamedEvent;
import cn.oyzh.easyshell.sqlite.function.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.table.SQLiteTable;
import cn.oyzh.easyshell.sqlite.view.SQLiteView;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryUtil;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.sqlite.function.ShellSqliteFunctionDesignTab;
import cn.oyzh.easyshell.tabs.db.index.ShellIndexDesignTab;
import cn.oyzh.easyshell.tabs.sqlite.home.ShellSqliteHomeTab;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.sqlite.table.ShellSqliteTableDesignTab;

import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;
import cn.oyzh.easyshell.tabs.sqlite.view.ShellSqliteViewDesignTab;

import cn.oyzh.easyshell.trees.sqlite.ShellSqliteTreeView;
import cn.oyzh.easyshell.trees.sqlite.table.ShellSqliteTableTreeItem;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewTreeItem;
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
 * SQLite 标签页容器。
 *
 * @since 2026-11-03
 */
public class ShellSqliteTabPane extends RichTabPane implements FXEventListener {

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
        ShellDBTerminalTab tab = new ShellDBTerminalTab();
        this.addTab(tab);
        tab.init(ShellTerminalTargets.of(this.treeView.root()));
        this.select(tab);
    }

    /**
     * 打开表设计标签页
     *
     * @param tableName 表名称
     */
    public void openTableDesign(String tableName) {
        for (Tab item : this.getTabs()) {
            if (item instanceof ShellSqliteTableDesignTab tab && tableName != null
                    && tableName.equals(tab.tableName())) {
                this.select(tab);
                return;
            }
        }
        SQLiteTable table = tableName == null ? null
                : this.getClient().<SQLiteTable>selectTable(null, null, tableName);
        ShellSqliteTableDesignTab tab = new ShellSqliteTableDesignTab();
        this.addTab(tab);
        tab.init(table, this.treeView.root());
        this.select(tab);
    }

    /**
     * 打开视图设计标签页
     *
     * @param viewName 视图名称
     */
    public void openViewDesign(String viewName) {
        for (Tab item : this.getTabs()) {
            if (item instanceof ShellSqliteViewDesignTab tab && viewName != null
                    && viewName.equals(tab.viewName())) {
                this.select(tab);
                return;
            }
        }
        SQLiteView view = viewName == null ? null
                : this.getClient().<SQLiteView>selectView(null, null, viewName);
        ShellSqliteViewDesignTab tab = new ShellSqliteViewDesignTab();
        this.addTab(tab);
        tab.init(view, this.treeView.root());
        this.select(tab);
    }

    /**
     * 打开函数设计标签页
     *
     * @param functionName 函数名称
     */
    public void openFunctionDesign(String functionName) {
        for (Tab item : this.getTabs()) {
            if (item instanceof ShellSqliteFunctionDesignTab tab && functionName != null
                    && functionName.equals(tab.functionName())) {
                this.select(tab);
                return;
            }
        }
        SQLiteFunction function = null;
        if (functionName != null) {
            function = this.getClient().<SQLiteFunction>selectFunctions(null, null).stream()
                    .filter(item -> functionName.equals(item.getName()))
                    .findFirst().orElse(null);
        }
        ShellSqliteFunctionDesignTab tab = new ShellSqliteFunctionDesignTab();
        this.addTab(tab);
        tab.init(function, this.treeView.root());
        this.select(tab);
    }

    /**
     * 执行on表Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableOpen(ShellDBTableOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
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
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        this.openTableDesign(event.tableName());
    }

    /**
     * 执行on表Changed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAlerted(ShellDBTableAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.tableName());
        if (tab != null) {
            tab.reload();
        }
        ShellSqliteQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表清空事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableCleared(ShellDBTableClearedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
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
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.tableName());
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
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.tableName());
        if (tab != null) {
            tab.closeTab();
        }
        if (this.tableCountChangedHandler != null) {
            this.tableCountChangedHandler.run();
        }
        ShellSqliteQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableRenamed(ShellDBTableRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.tableName());
        if (tab != null) {
            tab.closeTab();
            this.openTableRecord(event.getNewTableName());
        }
        ShellSqliteQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 执行on视图Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewOpen(ShellDBViewOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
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
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        this.openViewDesign(event.viewName());
    }

    /**
     * 执行on视图Changed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewAlerted(ShellDBViewAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.viewName());
        if (tab != null) {
            tab.reload();
        }
        ShellSqliteQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDropped(ShellDBViewDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.viewName());
        if (tab != null) {
            tab.closeTab();
        }
        if (this.viewCountChangedHandler != null) {
            this.viewCountChangedHandler.run();
        }
        ShellSqliteQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewRenamed(ShellDBViewRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        ShellDBRecordTab tab = this.getRecordTab(event.viewName());
        if (tab != null) {
            tab.closeTab();
            this.openViewRecord(event.getNewViewName());
        }
        ShellSqliteQueryUtil.refreshViews(this.getClient());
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
        if (event.dialect() != DBDialect.SQLITE) {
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
    /**
     * trigger重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerRenamed(ShellTriggerRenamedEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.SQLITE) {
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
     * 执行onTriggerDropped处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerDropped(ShellTriggerDroppedEvent event) {
        if (event.dialect() != DBDialect.SQLITE) {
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
        if (event.dialect() != DBDialect.SQLITE) {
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
    /**
     * index重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexRenamed(ShellIndexRenamedEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.SQLITE) {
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
        ShellSqliteQueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 执行on索引Dropped处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onIndexDropped(ShellIndexDroppedEvent event) {
        if (event.dialect() != DBDialect.SQLITE) {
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
        ShellSqliteQueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 执行onFunctionDesign处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDesign(ShellDBFunctionDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        this.openFunctionDesign(event.functionName());
    }

    /**
     * 执行onFunctionChanged处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionAlerted(ShellDBFunctionAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        if (event.data() instanceof SQLiteFunction function
                && SQLiteFunction.KIND_TABLE_VIEW.equals(function.getKind())) {
            if (this.viewAddedHandler != null) {
                this.viewAddedHandler.accept(function.getName());
            }
            ShellSqliteQueryUtil.refreshViews(this.getClient());
        }
    }

    /**
     * 执行on查询Open处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryOpen(ShellSqliteQueryOpenEvent event) {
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
    private void onQueryChanged(ShellSqliteQueryChangedEvent event) {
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
    private void onQueryDeleted(ShellSqliteQueryDeletedEvent event) {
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
    private void onQueryRenamed(ShellSqliteQueryRenamedEvent event) {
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
        if (!(event.data() instanceof ShellSqliteRootTreeItem)) {
            return;
        }
        this.openTerminal();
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
