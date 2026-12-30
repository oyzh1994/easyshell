package cn.oyzh.easyshell.tabs.iris;
import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.tabs.db.ShellDBTabIdentity;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexRenamedEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerRenamedEvent;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeRenamedEvent;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexDesignEvent;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerDesignEvent;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeDesignEvent;
import cn.oyzh.easyshell.event.db.type.ShellDBTypeDroppedEvent;
import cn.oyzh.easyshell.tabs.db.ShellDBScopeTabUtil;
import cn.oyzh.easyshell.tabs.db.ShellDBTypeDesignTab;
import cn.oyzh.easyshell.event.db.trigger.ShellDBTriggerDroppedEvent;
import cn.oyzh.easyshell.tabs.db.ShellDBTriggerDesignTab;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab;
import cn.oyzh.easyshell.event.db.index.ShellDBIndexDroppedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDesignEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionDroppedEvent;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionRenamedEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureDesignEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureDroppedEvent;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureRenamedEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryAddEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryDeletedEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryOpenEvent;
import cn.oyzh.easyshell.event.db.query.ShellDBQueryRenamedEvent;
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
import cn.oyzh.easyshell.query.iris.ShellIrisQueryUtil;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBFunctionDesignTab;
import cn.oyzh.easyshell.tabs.db.ShellDBIndexDesignTab;
import cn.oyzh.easyshell.tabs.iris.home.ShellIrisHomeTab;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBProcedureDesignTab;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.db.ShellDBSequenceDesignTab;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;

import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;

import cn.oyzh.easyshell.trees.db.object.ShellDBQueryTreeItem;
import cn.oyzh.easyshell.trees.iris.schema.ShellIrisSchemaTreeItem;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.easyshell.event.db.ShellDBObjectChangedEvent;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.event.FXEventListener;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabUtil;
import cn.oyzh.fx.db.table.DBTable;

/**
 * Iris数据库标签页容器，负责各类设计、查询、终端标签页的创建、切换与关闭
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisTabPane extends RichTabPane implements FXEventListener, DBDialectObject {

    /**
     * 客户端属性
     */
    private SimpleObjectProperty<ShellIrisClient> clientProperty;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellIrisClient client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellIrisClient getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    @Override
    public DBDialect getDialect() {
        return this.getClient().getDialect();
    }

    /**
     * 客户端属性
     *
     * @return 结果
     */
    public SimpleObjectProperty<ShellIrisClient> clientProperty() {
        if (this.clientProperty == null) {
            clientProperty = new SimpleObjectProperty<>();
        }
        return this.clientProperty;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.bindQueryIndexScope();
        this.initHomeTab();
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
    public ShellIrisHomeTab getHomeTab() {
        return super.getTab(ShellIrisHomeTab.class);
    }

    /**
     * 初始化主页tab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            super.addTab(new ShellIrisHomeTab());
        }
    }

    /**
     * 关闭主页tab
     */
    public void closeHomeTab() {
        super.closeTab(ShellIrisHomeTab.class);
    }

    /**
     * 获取函数tab
     *
     * @param dbItem       db节点
     * @param functionName 函数名称
     * @return 结果
     */
    private ShellDBFunctionDesignTab getFunctionDesignTab(ShellFunctionTarget<?> target, String functionName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBFunctionDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)
                    && StringUtil.equals(functionName, tab1.functionName())) {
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
    private ShellDBProcedureDesignTab getProcedureDesignTab(ShellProcedureTarget<?> target, String procedureName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBProcedureDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)
                    && StringUtil.equals(procedureName, tab1.procedureName())) {
                return tab1;
            }
        }
        return null;
    }

    /**
     * 获取序列tab
     *
     * @param dbItem        db节点
     * @param sequenceName 序列名称
     * @return 结果
     */
    private ShellDBSequenceDesignTab getSequenceDesignTab(ShellSequenceTarget<?> target, String sequenceName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBSequenceDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target) && StringUtil.equals(sequenceName, tab1.sequenceName())) {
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
    private ShellDBRecordTab getRecordTab(Object dbItem, String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBRecordTab tab1 && ShellDBTabIdentity.sameRecordSource(tab1.target(), dbItem, tableName)) {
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
    private ShellDBTableDesignTab getTableDesignTab(ShellTableTarget<?> target, String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBTableDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target) && StringUtil.equalsIgnoreCase(tableName, tab1.tableName())) {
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
    private ShellDBViewDesignTab getViewDesignTab(ShellViewTarget<?> target, String viewName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBViewDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)
                    && StringUtil.equals(viewName, tab1.viewName())) {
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
    private List<ShellIrisBaseTab> getBaseTabs(ShellIrisSchemaTreeItem dbItem) {
        List<ShellIrisBaseTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellIrisBaseTab tab1 && ShellDBTabIdentity.sameScope(tab1.dbItem(), dbItem)) {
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
    private ShellDBQueryMainTab getQueryMainTab(String queryId) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBQueryMainTab tab1 && StringUtil.equals(tab1.queryId(), queryId)) {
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
    private void onTableOpen(ShellDBTableOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab = this.getRecordTab(dbItem, event.tableName());
            if (tab == null) {
                tab = new ShellDBRecordTab();
                this.addTab(tab);
            }
            this.select(tab);
            tab.init(ShellRecordTargets.of(event.data()));
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 表重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableRenamed(ShellDBTableRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab1 = this.getRecordTab(dbItem, event.tableName());
            if (tab1 != null) {
                tab1.reloadRenamed(event.getNewTableName());
            }
            ShellDBTableDesignTab tab2 = this.getTableDesignTab(dbItem, event.tableName());
            if (tab2 != null) {
                tab2.reloadRenamed(event.getNewTableName());
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 表清空事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableCleared(ShellDBTableClearedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab = this.getRecordTab(dbItem, event.tableName());
            if (tab != null) {
                tab.reload();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 表截断事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableTruncated(ShellDBTableTruncatedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab = this.getRecordTab(dbItem, event.tableName());
            if (tab != null) {
                tab.reload();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 表删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableDropped(ShellDBTableDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab1 = this.getRecordTab(dbItem, event.tableName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellDBTableDesignTab tab2 = this.getTableDesignTab(dbItem, event.tableName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 表变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAlerted(ShellDBTableAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab = this.getRecordTab(dbItem, event.data());
            if (tab != null) {
                tab.flush();
                tab.reload();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 视图打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewOpen(ShellDBViewOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab = this.getRecordTab(dbItem, event.viewName());
            if (tab == null) {
                tab = new ShellDBRecordTab();
                this.addTab(tab);
            }
            this.select(tab);
            tab.init(ShellRecordTargets.of(event.data()));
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
    private void onQueryAdd(ShellDBQueryAddEvent event) {
        if (!(event.data() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBQueryMainTab tab = new ShellDBQueryMainTab();
            this.addTab(tab);
            this.select(tab);
            ShellQuery query = new ShellQuery();
            tab.init(query, ShellQueryTargets.of(dbItem));
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 查询删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryDeleted(ShellDBQueryDeletedEvent event) {
        if (!(event.data() instanceof ShellDBQueryTreeItem<?> queryItem)
                || queryItem.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBQueryMainTab tab = this.getQueryMainTab(event.queryId());
            if (tab != null) {
                this.removeTab(tab);
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 查询打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onQueryOpen(ShellDBQueryOpenEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBQueryMainTab tab = this.getQueryMainTab(event.queryId());
            if (tab == null) {
                tab = new ShellDBQueryMainTab();
                this.addTab(tab);
                tab.init(event.data(), ShellQueryTargets.of(dbItem));
            }
            this.select(tab);
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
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
                || queryItem.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBQueryMainTab tab = this.getQueryMainTab(event.queryId());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 函数重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionRenamed(ShellDBFunctionRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellFunctionTarget<?> target)
                || target.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBFunctionDesignTab tab = this.getFunctionDesignTab(target, event.functionName());
            if (tab != null) {
                tab.reloadRenamed(event.getNewFunctionName());
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 过程重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureRenamed(ShellDBProcedureRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellProcedureTarget<?> target)
                || target.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBProcedureDesignTab tab = this.getProcedureDesignTab(target, event.procedureName());
            if (tab != null) {
                tab.reloadRenamed(event.getNewProcedureName());
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 数据库关闭事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSchemaClosed(ShellDBSchemaClosedEvent event) {
        if (!(event.data() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        this.removeTab(this.getBaseTabs(dbItem));
        this.removeTab(this.getIndexTabs(dbItem));
        this.removeTab(this.getTriggerTabs(dbItem));
        this.removeTab(ShellDBScopeTabUtil.scopeTabs(this.getTabs(), dbItem, dbItem.schema()));
    }

    /**
     * 数据库删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSchemaDropped(ShellDBSchemaDroppedEvent event) {
        if (!(event.data() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        this.removeTab(this.getBaseTabs(dbItem));
        this.removeTab(this.getIndexTabs(dbItem));
        this.removeTab(this.getTriggerTabs(dbItem));
        this.removeTab(ShellDBScopeTabUtil.scopeTabs(this.getTabs(), dbItem, dbItem.schema()));
    }

    /**
     * 函数设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDesign(ShellDBFunctionDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellFunctionTarget<?> target)
                || target.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBFunctionDesignTab tab = this.getFunctionDesignTab(target, event.functionName());
            if (tab == null) {
                tab = new ShellDBFunctionDesignTab();
                tab.init((DBFunction) event.data(), target);
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 过程设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureDesign(ShellDBProcedureDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellProcedureTarget<?> target)
                || target.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBProcedureDesignTab tab = this.getProcedureDesignTab(target, event.procedureName());
            if (tab == null) {
                tab = new ShellDBProcedureDesignTab();
                tab.init((DBProcedure) event.data(), target);
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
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
     * 获取类型设计tab列表
     *
     * @param target 类型设计目标
     * @return tab列表
     */
    private List<ShellDBTypeDesignTab> getTypeTabs(ShellTypeTarget target) {
        List<ShellDBTypeDesignTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBTypeDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)) {
                list.add(tab1);
            }
        }
        return list;
    }

    /**
     * 类型设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTypeDesign(ShellDBTypeDesignEvent event) {
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBTypeDesignTab tab = this.getTypeDesignTab(event.getTarget(), event.typeName());
            if (tab == null) {
                tab = new ShellDBTypeDesignTab();
                tab.init(event.data(), event.getTarget());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 获取类型设计tab
     *
     * @param target   类型设计目标
     * @param typeName 类型名称
     * @return 结果
     */
    private ShellDBTypeDesignTab getTypeDesignTab(ShellTypeTarget target, String typeName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBTypeDesignTab tab1 && ShellDBTabIdentity.sameScope(tab1.target(), target)) {
                if (StringUtil.isBlank(typeName) ? tab1.isNew() : StringUtil.equals(typeName, tab1.typeName())) {
                    return tab1;
                }
            }
        }
        return null;
    }

    /**
     * 类型删除事件
     *
     * @param event 事件
     */
    /**
     * type重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTypeRenamed(ShellDBTypeRenamedEvent event) {
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBTypeDesignTab tab = this.getTypeDesignTab(event.getTarget(), event.typeName());
            if (tab != null) {
                tab.reloadRenamed(event.newTypeName());
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 执行on类型Dropped处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTypeDropped(ShellDBTypeDroppedEvent event) {
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBTypeDesignTab tab = this.getTypeDesignTab(event.getTarget(), event.typeName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 触发器设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerDesign(ShellDBTriggerDesignEvent event) {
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
            JulLog.error("IRIS operation failed", ex);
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
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBTriggerDesignTab tab = this.getTriggerDesignTab(event.getTarget(), event.triggerName());
            if (tab != null) {
                tab.reloadRenamed(event.newTriggerName());
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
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
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 执行on索引Design处理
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
            JulLog.error("IRIS operation failed", ex);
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
        if (event.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBIndexDesignTab tab = this.getIndexDesignTab(event.getTarget(), event.indexName());
            if (tab != null) {
                tab.reloadRenamed(event.newIndexName());
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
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
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 视图设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDesign(ShellDBViewDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellViewTarget<?> target)
                || target.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBViewDesignTab tab = this.getViewDesignTab(target, event.viewName());
            if (tab == null) {
                tab = new ShellDBViewDesignTab();
                tab.init(event.data(), target);
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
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
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 视图变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void viewAlerted(ShellDBViewAlertedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab = this.getRecordTab(dbItem, event.data());
            if (tab != null) {
                tab.flush();
                tab.reload();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
        ShellIrisQueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewRenamed(ShellDBViewRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab1 = this.getRecordTab(dbItem, event.viewName());
            if (tab1 != null) {
                tab1.reloadRenamed(event.getNewViewName());
            }
            ShellDBViewDesignTab tab2 = this.getViewDesignTab(dbItem, event.viewName());
            if (tab2 != null) {
                tab2.reloadRenamed(event.getNewViewName());
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 视图删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDropped(ShellDBViewDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBRecordTab tab1 = this.getRecordTab(dbItem, event.viewName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellDBViewDesignTab tab2 = this.getViewDesignTab(dbItem, event.viewName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 函数删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDropped(ShellDBFunctionDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellFunctionTarget<?> target)
                || target.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBFunctionDesignTab tab1 = this.getFunctionDesignTab(target, event.functionName());
            if (tab1 != null) {
                tab1.closeTab();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 过程删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureDropped(ShellDBProcedureDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellProcedureTarget<?> target)
                || target.getDialect() != this.getDialect()) {
            return;
        }
        try {
            ShellDBProcedureDesignTab tab1 = this.getProcedureDesignTab(target, event.procedureName());
            if (tab1 != null) {
                tab1.closeTab();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 终端打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTerminalOpen(ShellDBTerminalOpenEvent event) {
        if (!(event.data() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBTerminalTab tab = this.getTerminalTab(dbItem);
            if (tab == null) {
                tab = new ShellDBTerminalTab();
                this.addTab(tab);
                tab.init(ShellTerminalTargets.of(dbItem));
            }
            this.select(tab);
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 获取终端标签
     *
     * @param dbItem 数据库树节点
     * @return 终端标签
     */
    private ShellDBTerminalTab getTerminalTab(ShellIrisSchemaTreeItem dbItem) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBTerminalTab tab1 && tab1.target() != null && ShellDBTabIdentity.sameScope(tab1.target().source(), dbItem)){
                return tab1;
            }
        }
        return null;
    }

    /**
     * 执行onSequenceRenamed处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceRenamed(ShellDBSequenceRenamedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBSequenceDesignTab tab = this.getSequenceDesignTab(dbItem, event.sequenceName());
            if (tab != null) {
                tab.reloadRenamed(event.getNewSequenceName());
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 执行onSequenceDesign处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceDesign(ShellDBSequenceDesignEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBSequenceDesignTab tab = this.getSequenceDesignTab(dbItem, event.sequenceName());
            if (tab == null) {
                tab = new ShellDBSequenceDesignTab();
                tab.init(event.data(), dbItem);
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 执行onSequenceDropped处理
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSequenceDropped(ShellDBSequenceDroppedEvent event) {
        if (!(event.getDbItem() instanceof ShellIrisSchemaTreeItem dbItem)) {
            return;
        }
        try {
            ShellDBSequenceDesignTab tab1 = this.getSequenceDesignTab(dbItem, event.sequenceName());
            if (tab1 != null) {
                tab1.closeTab();
            }
        } catch (Exception ex) {
            JulLog.error("IRIS operation failed", ex);
        }
    }

    /**
     * 切换标签页时同步查询补全索引作用域
     * <p>
     * 补全索引仅加载当前库与模式下的对象，切换到查询页时按其作用域重新激活。
     */
    private void bindQueryIndexScope() {
        this.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellDBQueryMainTab tab) {
                ShellQueryTarget target = tab.target();
                if (target != null) {
                    target.activateIndex();
                }
            }
        });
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
            case SCHEMA -> {
                ShellIrisQueryUtil.refreshSchemas(this.getClient());
                ShellIrisQueryUtil.refreshIndex(this.getClient());
            }
            case TABLE -> ShellIrisQueryUtil.refreshTables(this.getClient());
            case VIEW -> ShellIrisQueryUtil.refreshViews(this.getClient());
            case FUNCTION -> ShellIrisQueryUtil.refreshFunctions(this.getClient());
            case PROCEDURE -> ShellIrisQueryUtil.refreshProcedures(this.getClient());
            case SEQUENCE -> ShellIrisQueryUtil.refreshSequences(this.getClient());
            case INDEX, TRIGGER, TYPE -> {
                return;
            }
            default -> {
                return;
            }
        }
        ShellIrisQueryUtil.invalidateOtherScopes(this.getClient());
    }
}
