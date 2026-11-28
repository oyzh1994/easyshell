package cn.oyzh.easyshell.tabs.mysql;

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
import cn.oyzh.easyshell.event.mysql.database.ShellMysqlDatabaseClosedEvent;
import cn.oyzh.easyshell.event.mysql.database.ShellMysqlDatabaseDroppedEvent;
import cn.oyzh.easyshell.event.mysql.event.ShellMysqlEventDesignEvent;
import cn.oyzh.easyshell.event.mysql.event.ShellMysqlEventDroppedEvent;
import cn.oyzh.easyshell.event.mysql.event.ShellMysqlEventRenamedEvent;
import cn.oyzh.easyshell.event.mysql.function.ShellMysqlFunctionDesignEvent;
import cn.oyzh.easyshell.event.mysql.function.ShellMysqlFunctionDroppedEvent;
import cn.oyzh.easyshell.event.mysql.function.ShellMysqlFunctionRenamedEvent;
import cn.oyzh.easyshell.event.mysql.procedure.ShellMysqlProcedureDesignEvent;
import cn.oyzh.easyshell.event.mysql.procedure.ShellMysqlProcedureDroppedEvent;
import cn.oyzh.easyshell.event.mysql.procedure.ShellMysqlProcedureRenamedEvent;
import cn.oyzh.easyshell.event.mysql.query.ShellMysqlQueryAddEvent;
import cn.oyzh.easyshell.event.mysql.query.ShellMysqlQueryDeletedEvent;
import cn.oyzh.easyshell.event.mysql.query.ShellMysqlQueryOpenEvent;
import cn.oyzh.easyshell.event.mysql.query.ShellMysqlQueryRenamedEvent;
import cn.oyzh.easyshell.event.mysql.table.ShellMysqlTableAlertedEvent;
import cn.oyzh.easyshell.event.mysql.table.ShellMysqlTableClearedEvent;
import cn.oyzh.easyshell.event.mysql.table.ShellMysqlTableDesignEvent;
import cn.oyzh.easyshell.event.mysql.table.ShellMysqlTableDroppedEvent;
import cn.oyzh.easyshell.event.mysql.table.ShellMysqlTableOpenEvent;
import cn.oyzh.easyshell.event.mysql.table.ShellMysqlTableRenamedEvent;
import cn.oyzh.easyshell.event.mysql.table.ShellMysqlTableTruncatedEvent;
import cn.oyzh.easyshell.event.mysql.terminal.ShellMysqlTerminalOpenEvent;
import cn.oyzh.easyshell.event.mysql.view.ShellMysqlViewAlertedEvent;
import cn.oyzh.easyshell.event.mysql.view.ShellMysqlViewDesignEvent;
import cn.oyzh.easyshell.event.mysql.view.ShellMysqlViewDroppedEvent;
import cn.oyzh.easyshell.event.mysql.view.ShellMysqlViewOpenEvent;
import cn.oyzh.easyshell.event.mysql.view.ShellMysqlViewRenamedEvent;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryUtil;
import cn.oyzh.easyshell.tabs.mysql.event.ShellMysqlEventDesignTab;
import cn.oyzh.easyshell.tabs.mysql.function.ShellMysqlFunctionDesignTab;
import cn.oyzh.easyshell.tabs.db.index.ShellIndexDesignTab;
import cn.oyzh.easyshell.tabs.mysql.home.ShellMysqlHomeTab;
import cn.oyzh.easyshell.tabs.mysql.procedure.ShellMysqlProcedureDesignTab;
import cn.oyzh.easyshell.tabs.mysql.query.ShellMysqlQueryMainTab;
import cn.oyzh.easyshell.tabs.mysql.table.ShellMysqlTableDesignTab;
import cn.oyzh.easyshell.tabs.mysql.table.ShellMysqlTableRecordTab;
import cn.oyzh.easyshell.tabs.mysql.terminal.ShellMysqlTerminalTab;
import cn.oyzh.easyshell.tabs.mysql.view.ShellMysqlViewDesignTab;
import cn.oyzh.easyshell.tabs.mysql.view.ShellMysqlViewRecordTab;
import cn.oyzh.easyshell.trees.mysql.database.ShellMysqlDatabaseTreeItem;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.event.FXEventListener;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;

/**
 * MySQL 数据库标签页容器，负责各类功能标签的打开、查找与事件响应
 *
 * @author oyzh
 * @since 2025-11-10
 */
public class ShellMysqlTabPane extends RichTabPane implements FXEventListener {

    /**
     * 客户端属性
     */
    private SimpleObjectProperty<ShellMysqlClient> clientProperty;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellMysqlClient client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellMysqlClient getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    /**
     * 客户端属性
     *
     * @return 结果
     */
    public SimpleObjectProperty<ShellMysqlClient> clientProperty() {
        if (this.clientProperty == null) {
            clientProperty = new SimpleObjectProperty<>();
        }
        return this.clientProperty;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.initHomeTab();
        // 监听tab
        this.getTabs().addListener((ListChangeListener<? super Tab>) (c) -> {
            while (c.next()) {
                if (c.wasAdded() || c.wasRemoved()) {
                    TaskManager.startDelay(this::flushHomeTab, 100);
                }
            }
        });
    }

    /**
     * 刷新主页标签
     */
    private void flushHomeTab() {
        if (this.getClient() == null || this.getClient().getState() == ShellConnState.CLOSED) {
            return;
        }
        if (this.tabsEmpty()) {
            this.initHomeTab();
        } else if (this.tabsSize() > 1) {
            this.closeHomeTab();
        }
    }

    /**
     * 获取主页tab
     *
     * @return 主页tab
     */
    public ShellMysqlHomeTab getHomeTab() {
        return super.getTab(ShellMysqlHomeTab.class);
    }

    /**
     * 初始化主页tab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            super.addTab(new ShellMysqlHomeTab());
        }
    }

    /**
     * 关闭主页tab
     */
    public void closeHomeTab() {
        super.closeTab(ShellMysqlHomeTab.class);
    }

    /**
     * 获取事件tab
     *
     * @param dbItem    db节点
     * @param eventName 事件名称
     * @return 结果
     */
    private ShellMysqlEventDesignTab getEventDesignTab(ShellMysqlDatabaseTreeItem dbItem, String eventName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlEventDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(eventName, tab1.eventName())) {
                return tab1;
            }
        }
        return null;
    }

    /**
     * 获取函数tab
     *
     * @param dbItem       db节点
     * @param functionName 函数名称
     * @return 结果
     */
    private ShellMysqlFunctionDesignTab getFunctionDesignTab(ShellMysqlDatabaseTreeItem dbItem, String functionName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlFunctionDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(functionName, tab1.functionName())) {
                return tab1;
            }
        }
        return null;
    }

    /**
     * 获取过程tab
     *
     * @param dbItem        db节点
     * @param procedureName 过程名称
     * @return 结果
     */
    private ShellMysqlProcedureDesignTab getProcedureDesignTab(ShellMysqlDatabaseTreeItem dbItem, String procedureName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlProcedureDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(procedureName, tab1.procedureName())) {
                return tab1;
            }
        }
        return null;
    }

    /**
     * 获取表记录tab
     *
     * @param dbItem    db节点
     * @param tableName 表名称
     * @return 结果
     */
    private ShellMysqlTableRecordTab getTableRecordTab(ShellMysqlDatabaseTreeItem dbItem, String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlTableRecordTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(tableName, tab1.tableName())) {
                return tab1;
            }
        }
        return null;
    }

    /**
     * 获取表设计tab
     *
     * @param dbItem    db节点
     * @param tableName 表名称
     * @return 结果
     */
    private ShellMysqlTableDesignTab getTableDesignTab(ShellMysqlDatabaseTreeItem dbItem, String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlTableDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equalsIgnoreCase(tableName, tab1.tableName())) {
                return tab1;
            }
        }
        return null;
    }

    /**
     * 获取视图记录tab
     *
     * @param dbItem   db节点
     * @param viewName 视图名称
     * @return 结果
     */
    private ShellMysqlViewRecordTab getViewRecordTab(ShellMysqlDatabaseTreeItem dbItem, String viewName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlViewRecordTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(viewName, tab1.viewName())) {
                return tab1;
            }
        }
        return null;
    }

    /**
     * 获取设计记录tab
     *
     * @param dbItem   db节点
     * @param viewName 视图名称
     * @return 结果
     */
    private ShellMysqlViewDesignTab getViewDesignTab(ShellMysqlDatabaseTreeItem dbItem, String viewName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlViewDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(viewName, tab1.viewName())) {
                return tab1;
            }
        }
        return null;
    }

    /**
     * 获取tab列表
     *
     * @param dbItem 数据节点
     * @return tab列表
     */
    private List<ShellMysqlBaseTab> getBaseTabs(ShellMysqlDatabaseTreeItem dbItem) {
        List<ShellMysqlBaseTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlBaseTab tab1 && tab1.dbItem() == dbItem) {
                list.add(tab1);
            }
        }
        return list;
    }

    /**
     * 获取查询tab
     *
     * @param queryId 数据id
     * @return 结果
     */
    private ShellMysqlQueryMainTab getMysqlQueryMainTab(String queryId) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlQueryMainTab tab1 && StringUtil.equals(tab1.queryId(), queryId)) {
                return tab1;
            }
        }
        return null;
    }

    /**
     * 表打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableOpen(ShellMysqlTableOpenEvent event) {
        try {
            ShellMysqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
            if (tab == null) {
                tab = new ShellMysqlTableRecordTab();
                this.addTab(tab);
            }
            this.select(tab);
            tab.init(event.data());
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 表重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableRenamed(ShellMysqlTableRenamedEvent event) {
        try {
            ShellMysqlTableRecordTab tab1 = this.getTableRecordTab(event.getDbItem(), event.getNewTableName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellMysqlTableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表清空事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableCleared(ShellMysqlTableClearedEvent event) {
        try {
            ShellMysqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
            if (tab != null) {
                tab.reload();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 表截断事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableTruncated(ShellMysqlTableTruncatedEvent event) {
        try {
            ShellMysqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
            if (tab != null) {
                tab.reload();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 表删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableDropped(ShellMysqlTableDroppedEvent event) {
        try {
            ShellMysqlTableRecordTab tab1 = this.getTableRecordTab(event.getDbItem(), event.tableName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellMysqlTableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAlerted(ShellMysqlTableAlertedEvent event) {
        try {
            ShellMysqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.data());
            if (tab != null) {
                tab.flush();
                tab.reload();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshTables(this.getClient());
    }

    /**
     * 视图打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewOpen(ShellMysqlViewOpenEvent event) {
        try {
            ShellMysqlViewRecordTab tab = this.getViewRecordTab(event.getDbItem(), event.viewName());
            if (tab == null) {
                tab = new ShellMysqlViewRecordTab();
                this.addTab(tab);
            }
            this.select(tab);
            tab.init(event.data());
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 查询新增事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryAdd(ShellMysqlQueryAddEvent event) {
        try {
            ShellMysqlQueryMainTab tab = new ShellMysqlQueryMainTab();
            this.addTab(tab);
            this.select(tab);
            ShellQuery query = new ShellQuery();
            tab.init(query, event.data());
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 查询删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryDeleted(ShellMysqlQueryDeletedEvent event) {
        try {
            ShellMysqlQueryMainTab tab = this.getMysqlQueryMainTab(event.queryId());
            if (tab != null) {
                this.removeTab(tab);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 查询打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryOpen(ShellMysqlQueryOpenEvent event) {
        try {
            ShellMysqlQueryMainTab tab = this.getMysqlQueryMainTab(event.queryId());
            if (tab == null) {
                tab = new ShellMysqlQueryMainTab();
                tab.init(event.data(), event.getDbItem());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 查询重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryRenamed(ShellMysqlQueryRenamedEvent event) {
        try {
            ShellMysqlQueryMainTab tab = this.getMysqlQueryMainTab(event.queryId());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 事件重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onEventRenamed(ShellMysqlEventRenamedEvent event) {
        try {
            ShellMysqlEventDesignTab tab = this.getEventDesignTab(event.getDbItem(), event.eventName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshEvents(this.getClient());
    }

    /**
     * 函数重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionRenamed(ShellMysqlFunctionRenamedEvent event) {
        try {
            ShellMysqlFunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshFunctions(this.getClient());
    }

    /**
     * 过程重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureRenamed(ShellMysqlProcedureRenamedEvent event) {
        try {
            ShellMysqlProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshProcedures(this.getClient());
    }

    /**
     * 数据库关闭事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onDatabaseClosed(ShellMysqlDatabaseClosedEvent event) {
        this.removeTab(this.getBaseTabs(event.data()));
        this.removeTab(this.getIndexTabs(event.data()));
        this.removeTab(this.getTriggerTabs(event.data()));
    }

    /**
     * 数据库删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onDatabaseDropped(ShellMysqlDatabaseDroppedEvent event) {
        this.removeTab(this.getBaseTabs(event.data()));
        this.removeTab(this.getIndexTabs(event.data()));
        this.removeTab(this.getTriggerTabs(event.data()));
        ShellMysqlQueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 函数设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDesign(ShellMysqlFunctionDesignEvent event) {
        try {
            ShellMysqlFunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
            if (tab == null) {
                tab = new ShellMysqlFunctionDesignTab();
                tab.init(event.data(), event.getDbItem());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 过程设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureDesign(ShellMysqlProcedureDesignEvent event) {
        try {
            ShellMysqlProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
            if (tab == null) {
                tab = new ShellMysqlProcedureDesignTab();
                tab.init(event.data(), event.getDbItem());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 事件设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onEventDesign(ShellMysqlEventDesignEvent event) {
        try {
            ShellMysqlEventDesignTab tab = this.getEventDesignTab(event.getDbItem(), event.eventName());
            if (tab == null) {
                tab = new ShellMysqlEventDesignTab();
                tab.init(event.data(), event.getDbItem());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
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
        if (event.dialect() != DBDialect.MYSQL) {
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
     */
    @EventSubscribe
    private void onTriggerRenamed(ShellTriggerRenamedEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.MYSQL) {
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

    @EventSubscribe
    private void onTriggerDropped(ShellTriggerDroppedEvent event) {
        if (event.dialect() != DBDialect.MYSQL) {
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

    @EventSubscribe
    private void onIndexDesign(ShellIndexDesignEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.MYSQL) {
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
     */
    @EventSubscribe
    private void onIndexRenamed(ShellIndexRenamedEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.MYSQL) {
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
        ShellMysqlQueryUtil.refreshIndex(this.getClient());
    }

    @EventSubscribe
    private void onIndexDropped(ShellIndexDroppedEvent event) {
        if (event.dialect() != DBDialect.MYSQL) {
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
        ShellMysqlQueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 视图设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDesign(ShellMysqlViewDesignEvent event) {
        try {
            ShellMysqlViewDesignTab tab = this.getViewDesignTab(event.getDbItem(), event.viewName());
            if (tab == null) {
                tab = new ShellMysqlViewDesignTab();
                tab.init(event.data(), event.getDbItem());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 表设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableDesign(ShellMysqlTableDesignEvent event) {
        try {
            ShellMysqlTableDesignTab tab = this.getTableDesignTab(event.getDbItem(), event.tableName());
            if (tab == null) {
                tab = new ShellMysqlTableDesignTab();
                tab.init(event.data(), event.getDbItem());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 视图变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void viewAlerted(ShellMysqlViewAlertedEvent event) {
        try {
            ShellMysqlViewRecordTab tab = this.getViewRecordTab(event.getDbItem(), event.data());
            if (tab != null) {
                tab.flush();
                tab.reload();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewRenamed(ShellMysqlViewRenamedEvent event) {
        try {
            ShellMysqlViewRecordTab tab1 = this.getViewRecordTab(event.getDbItem(), event.getNewViewName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellMysqlViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDropped(ShellMysqlViewDroppedEvent event) {
        try {
            ShellMysqlViewRecordTab tab1 = this.getViewRecordTab(event.getDbItem(), event.viewName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellMysqlViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 事件删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onEventDropped(ShellMysqlEventDroppedEvent event) {
        try {
            ShellMysqlEventDesignTab tab1 = this.getEventDesignTab(event.getDbItem(), event.eventName());
            if (tab1 != null) {
                tab1.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshEvents(this.getClient());
    }

    /**
     * 函数删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDropped(ShellMysqlFunctionDroppedEvent event) {
        try {
            ShellMysqlFunctionDesignTab tab1 = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
            if (tab1 != null) {
                tab1.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshFunctions(this.getClient());
    }

    /**
     * 过程删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureDropped(ShellMysqlProcedureDroppedEvent event) {
        try {
            ShellMysqlProcedureDesignTab tab1 = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
            if (tab1 != null) {
                tab1.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellMysqlQueryUtil.refreshProcedures(this.getClient());
    }

    /**
     * 终端打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTerminalOpen(ShellMysqlTerminalOpenEvent event) {
        try {
            ShellMysqlTerminalTab tab = this.getTerminalTab(event.data());
            if (tab == null) {
                tab = new ShellMysqlTerminalTab();
                this.addTab(tab);
                tab.init(event.data());
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 获取终端标签
     *
     * @param dbItem 数据库树节点
     * @return 终端标签
     */
    private ShellMysqlTerminalTab getTerminalTab(ShellMysqlDatabaseTreeItem dbItem) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellMysqlTerminalTab tab1 && tab1.dbItem() == dbItem) {
                return tab1;
            }
        }
        return null;
    }
}
