package cn.oyzh.easyshell.tabs.db2;

import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.event.db.index.ShellIndexRenamedEvent;
import cn.oyzh.easyshell.event.db.trigger.ShellTriggerRenamedEvent;
import cn.oyzh.easyshell.event.db.type.ShellTypeRenamedEvent;
import cn.oyzh.easyshell.event.db.index.ShellIndexDesignEvent;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.event.db.trigger.ShellTriggerDesignEvent;
import cn.oyzh.easyshell.db.type.ShellTypeTarget;
import cn.oyzh.easyshell.event.db.type.ShellTypeDesignEvent;
import cn.oyzh.easyshell.event.db.type.ShellTypeDroppedEvent;
import cn.oyzh.easyshell.tabs.db.type.ShellTypeDesignTab;
import cn.oyzh.easyshell.event.db.trigger.ShellTriggerDroppedEvent;
import cn.oyzh.easyshell.tabs.db.trigger.ShellTriggerDesignTab;
import cn.oyzh.easyshell.event.db.index.ShellIndexDroppedEvent;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.event.db2.function.ShellDb2FunctionDesignEvent;
import cn.oyzh.easyshell.event.db2.function.ShellDb2FunctionDroppedEvent;
import cn.oyzh.easyshell.event.db2.function.ShellDb2FunctionRenamedEvent;
import cn.oyzh.easyshell.event.db2.procedure.ShellDb2ProcedureDesignEvent;
import cn.oyzh.easyshell.event.db2.procedure.ShellDb2ProcedureDroppedEvent;
import cn.oyzh.easyshell.event.db2.procedure.ShellDb2ProcedureRenamedEvent;
import cn.oyzh.easyshell.event.db2.query.ShellDb2QueryAddEvent;
import cn.oyzh.easyshell.event.db2.query.ShellDb2QueryDeletedEvent;
import cn.oyzh.easyshell.event.db2.query.ShellDb2QueryOpenEvent;
import cn.oyzh.easyshell.event.db2.query.ShellDb2QueryRenamedEvent;
import cn.oyzh.easyshell.event.db2.schema.ShellDb2SchemaClosedEvent;
import cn.oyzh.easyshell.event.db2.schema.ShellDb2SchemaDroppedEvent;
import cn.oyzh.easyshell.event.db2.sequence.ShellDb2SequenceDesignEvent;
import cn.oyzh.easyshell.event.db2.sequence.ShellDb2SequenceDroppedEvent;
import cn.oyzh.easyshell.event.db2.sequence.ShellDb2SequenceRenamedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableAlertedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableClearedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableDesignEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableDroppedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableOpenEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableRenamedEvent;
import cn.oyzh.easyshell.event.db2.table.ShellDb2TableTruncatedEvent;
import cn.oyzh.easyshell.event.db2.terminal.ShellDb2TerminalOpenEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewAlertedEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewDesignEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewDroppedEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewOpenEvent;
import cn.oyzh.easyshell.event.db2.view.ShellDb2ViewRenamedEvent;
import cn.oyzh.easyshell.query.db2.ShellDb2QueryUtil;
import cn.oyzh.easyshell.tabs.db.index.ShellIndexDesignTab;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.db2.function.ShellDb2FunctionDesignTab;
import cn.oyzh.easyshell.tabs.db2.home.ShellDb2HomeTab;
import cn.oyzh.easyshell.tabs.db2.procedure.ShellDb2ProcedureDesignTab;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.db2.sequence.ShellDb2SequenceDesignTab;
import cn.oyzh.easyshell.tabs.db2.table.ShellDb2TableDesignTab;

import cn.oyzh.easyshell.db.terminal.ShellTerminalTargets;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;
import cn.oyzh.easyshell.tabs.db2.view.ShellDb2ViewDesignTab;

import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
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
 * Db2数据库标签页容器，负责各类设计、查询、终端标签页的创建、切换与关闭
 *
 * @author oyzh
 * @since 2025-11-10
 */
public class ShellDb2TabPane extends RichTabPane implements FXEventListener {

    /**
     * 客户端属性
     */
    private SimpleObjectProperty<ShellDb2Client> clientProperty;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellDb2Client client) {
        this.clientProperty().set(client);
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellDb2Client getClient() {
        return this.clientProperty == null ? null : this.clientProperty.get();
    }

    /**
     * 客户端属性
     *
     * @return 结果
     */
    public SimpleObjectProperty<ShellDb2Client> clientProperty() {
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
    public ShellDb2HomeTab getHomeTab() {
        return super.getTab(ShellDb2HomeTab.class);
    }

    /**
     * 初始化主页tab
     */
    public void initHomeTab() {
        if (this.getHomeTab() == null) {
            super.addTab(new ShellDb2HomeTab());
        }
    }

    /**
     * 关闭主页tab
     */
    public void closeHomeTab() {
        super.closeTab(ShellDb2HomeTab.class);
    }

    /**
     * 获取函数tab
     *
     * @param dbItem       db节点
     * @param functionName 函数名称
     * @return 结果
     */
    private ShellDb2FunctionDesignTab getFunctionDesignTab(ShellDb2SchemaTreeItem dbItem, String functionName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDb2FunctionDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(functionName, tab1.functionName())) {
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
    private ShellDb2ProcedureDesignTab getProcedureDesignTab(ShellDb2SchemaTreeItem dbItem, String procedureName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDb2ProcedureDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(procedureName, tab1.procedureName())) {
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
    private ShellDb2SequenceDesignTab getSequenceDesignTab(ShellDb2SchemaTreeItem dbItem, String sequenceName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDb2SequenceDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(sequenceName, tab1.sequenceName())) {
                return tab1;
            }
        }
        return null;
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
     * 获取表记录tab
     *
     * @param dbItem    db节点
     * @param tableName 表名称
     * @return 结果
     */
    private ShellDBRecordTab getRecordTab(Object dbItem, String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBRecordTab tab1 && tab1.target() != null
                    && tab1.target().source() == dbItem && StringUtil.equals(tableName, tab1.target().objectName())) {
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
    private ShellDb2TableDesignTab getTableDesignTab(ShellDb2SchemaTreeItem dbItem, String tableName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDb2TableDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equalsIgnoreCase(tableName, tab1.tableName())) {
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
    private ShellDb2ViewDesignTab getViewDesignTab(ShellDb2SchemaTreeItem dbItem, String viewName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDb2ViewDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(viewName, tab1.viewName())) {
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
    private List<ShellDb2BaseTab> getBaseTabs(ShellDb2SchemaTreeItem dbItem) {
        List<ShellDb2BaseTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDb2BaseTab tab1 && tab1.dbItem() == dbItem) {
                list.add(tab1);
            }
        }
        return list;
    }

    /**
     * 获取索引tab列表
     *
     * @param dbItem 数据节点
     * @return tab列表
     */
    private List<ShellIndexDesignTab> getIndexTabs(ShellDb2SchemaTreeItem dbItem) {
        List<ShellIndexDesignTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellIndexDesignTab tab1 && tab1.target() == dbItem) {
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
    private void onTableOpen(ShellDb2TableOpenEvent event) {
        try {
            ShellDBRecordTab tab = this.getRecordTab(event.getDbItem(), event.tableName());
            if (tab == null) {
                tab = new ShellDBRecordTab();
                this.addTab(tab);
            }
            this.select(tab);
            tab.init(ShellRecordTargets.of(event.data()));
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
    private void onTableRenamed(ShellDb2TableRenamedEvent event) {
        try {
            ShellDBRecordTab tab1 = this.getRecordTab(event.getDbItem(), event.getNewTableName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellDb2TableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表清空事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableCleared(ShellDb2TableClearedEvent event) {
        try {
            ShellDBRecordTab tab = this.getRecordTab(event.getDbItem(), event.tableName());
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
    private void onTableTruncated(ShellDb2TableTruncatedEvent event) {
        try {
            ShellDBRecordTab tab = this.getRecordTab(event.getDbItem(), event.tableName());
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
    private void onTableDropped(ShellDb2TableDroppedEvent event) {
        try {
            ShellDBRecordTab tab1 = this.getRecordTab(event.getDbItem(), event.tableName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellDb2TableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshTables(this.getClient());
    }

    /**
     * 表变更事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTableAlerted(ShellDb2TableAlertedEvent event) {
        try {
            ShellDBRecordTab tab = this.getRecordTab(event.getDbItem(), event.data());
            if (tab != null) {
                tab.flush();
                tab.reload();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshTables(this.getClient());
    }

    /**
     * 视图打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewOpen(ShellDb2ViewOpenEvent event) {
        try {
            ShellDBRecordTab tab = this.getRecordTab(event.getDbItem(), event.viewName());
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
    private void onQueryAdd(ShellDb2QueryAddEvent event) {
        try {
            ShellDBQueryMainTab tab = new ShellDBQueryMainTab();
            this.addTab(tab);
            this.select(tab);
            ShellQuery query = new ShellQuery();
            tab.init(query, ShellQueryTargets.of(event.data()));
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
    private void onQueryDeleted(ShellDb2QueryDeletedEvent event) {
        try {
            ShellDBQueryMainTab tab = this.getQueryMainTab(event.queryId());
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
    private void onQueryOpen(ShellDb2QueryOpenEvent event) {
        try {
            ShellDBQueryMainTab tab = this.getQueryMainTab(event.queryId());
            if (tab == null) {
                tab = new ShellDBQueryMainTab();
                this.addTab(tab);
                tab.init(event.data(), ShellQueryTargets.of(event.getDbItem()));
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
    private void onQueryRenamed(ShellDb2QueryRenamedEvent event) {
        try {
            ShellDBQueryMainTab tab = this.getQueryMainTab(event.queryId());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 函数重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionRenamed(ShellDb2FunctionRenamedEvent event) {
        try {
            ShellDb2FunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshFunctions(this.getClient());
    }

    /**
     * 过程重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureRenamed(ShellDb2ProcedureRenamedEvent event) {
        try {
            ShellDb2ProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshProcedures(this.getClient());
    }

    /**
     * 数据库关闭事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSchemaClosed(ShellDb2SchemaClosedEvent event) {
        this.removeTab(this.getBaseTabs(event.data()));
        this.removeTab(this.getTriggerTabs(event.data()));
        this.removeTab(this.getTypeTabs(event.data()));
        this.removeTab(this.getIndexTabs(event.data()));
    }

    /**
     * 数据库删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onSchemaDropped(ShellDb2SchemaDroppedEvent event) {
        this.removeTab(this.getBaseTabs(event.data()));
        this.removeTab(this.getTriggerTabs(event.data()));
        this.removeTab(this.getTypeTabs(event.data()));
        this.removeTab(this.getIndexTabs(event.data()));
        ShellDb2QueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 函数设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDesign(ShellDb2FunctionDesignEvent event) {
        try {
            ShellDb2FunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
            if (tab == null) {
                tab = new ShellDb2FunctionDesignTab();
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
    private void onProcedureDesign(ShellDb2ProcedureDesignEvent event) {
        try {
            ShellDb2ProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
            if (tab == null) {
                tab = new ShellDb2ProcedureDesignTab();
                tab.init(event.data(), event.getDbItem());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 视图设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDesign(ShellDb2ViewDesignEvent event) {
        try {
            ShellDb2ViewDesignTab tab = this.getViewDesignTab(event.getDbItem(), event.viewName());
            if (tab == null) {
                tab = new ShellDb2ViewDesignTab();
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
    private void onTableDesign(ShellDb2TableDesignEvent event) {
        try {
            ShellDb2TableDesignTab tab = this.getTableDesignTab(event.getDbItem(), event.tableName());
            if (tab == null) {
                tab = new ShellDb2TableDesignTab();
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
    private void viewAlerted(ShellDb2ViewAlertedEvent event) {
        try {
            ShellDBRecordTab tab = this.getRecordTab(event.getDbItem(), event.data());
            if (tab != null) {
                tab.flush();
                tab.reload();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshViews(this.getClient());
    }

    /**
     * 视图重命名事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewRenamed(ShellDb2ViewRenamedEvent event) {
        try {
            ShellDBRecordTab tab1 = this.getRecordTab(event.getDbItem(), event.getNewViewName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellDb2ViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshViews(this.getClient());
    }

    /**
     * 索引设计事件
     *
     * @param event 事件
     */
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
     * 获取类型设计tab列表
     *
     * @param target 类型设计目标
     * @return tab列表
     */
    private List<ShellTypeDesignTab> getTypeTabs(ShellTypeTarget target) {
        List<ShellTypeDesignTab> list = new ArrayList<>();
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellTypeDesignTab tab1 && tab1.target() == target) {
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
    private void onTypeDesign(ShellTypeDesignEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.DB2) {
            return;
        }
        try {
            ShellTypeDesignTab tab = this.getTypeDesignTab(event.getTarget(), event.typeName());
            if (tab == null) {
                tab = new ShellTypeDesignTab();
                tab.init(event.data(), event.getTarget());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 获取类型设计tab
     *
     * @param target   类型设计目标
     * @param typeName 类型名称
     * @return 结果
     */
    private ShellTypeDesignTab getTypeDesignTab(ShellTypeTarget target, String typeName) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellTypeDesignTab tab1 && tab1.target() == target) {
                // 新建类型的名称为空，单独识别新建中的tab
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
     */
    @EventSubscribe
    private void onTypeRenamed(ShellTypeRenamedEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.DB2) {
            return;
        }
        try {
            ShellTypeDesignTab tab = this.getTypeDesignTab(event.getTarget(), event.typeName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    @EventSubscribe
    private void onTypeDropped(ShellTypeDroppedEvent event) {
        if (event.dialect() != DBDialect.DB2) {
            return;
        }
        try {
            ShellTypeDesignTab tab = this.getTypeDesignTab(event.getTarget(), event.typeName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 触发器设计事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTriggerDesign(ShellTriggerDesignEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.DB2) {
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
        if (event.dialect() != DBDialect.DB2) {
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
        if (event.dialect() != DBDialect.DB2) {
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
        if (event.dialect() != DBDialect.DB2) {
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
        if (event.dialect() != DBDialect.DB2) {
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
        ShellDb2QueryUtil.refreshIndex(this.getClient());
    }

    @EventSubscribe
    private void onIndexDropped(ShellIndexDroppedEvent event) {
        // 仅处理当前数据库类型的事件
        if (event.dialect() != DBDialect.DB2) {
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
        ShellDb2QueryUtil.refreshIndex(this.getClient());
    }

    /**
     * 视图删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onViewDropped(ShellDb2ViewDroppedEvent event) {
        try {
            ShellDBRecordTab tab1 = this.getRecordTab(event.getDbItem(), event.viewName());
            if (tab1 != null) {
                tab1.closeTab();
            }
            ShellDb2ViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
            if (tab2 != null) {
                tab2.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshViews(this.getClient());
    }

    /**
     * 函数删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onFunctionDropped(ShellDb2FunctionDroppedEvent event) {
        try {
            ShellDb2FunctionDesignTab tab1 = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
            if (tab1 != null) {
                tab1.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshFunctions(this.getClient());
    }

    /**
     * 过程删除事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onProcedureDropped(ShellDb2ProcedureDroppedEvent event) {
        try {
            ShellDb2ProcedureDesignTab tab1 = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
            if (tab1 != null) {
                tab1.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshProcedures(this.getClient());
    }

    /**
     * 终端打开事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTerminalOpen(ShellDb2TerminalOpenEvent event) {
        try {
            ShellDBTerminalTab tab = this.getTerminalTab(event.data());
            if (tab == null) {
                tab = new ShellDBTerminalTab();
                this.addTab(tab);
                tab.init(ShellTerminalTargets.of(event.data()));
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
    private ShellDBTerminalTab getTerminalTab(ShellDb2SchemaTreeItem dbItem) {
        for (Tab tab : this.getTabs()) {
            if (tab instanceof ShellDBTerminalTab tab1 && tab1.target() != null && tab1.target().source() == dbItem){
                return tab1;
            }
        }
        return null;
    }

    @EventSubscribe
    private void onSequenceRenamed(ShellDb2SequenceRenamedEvent event) {
        try {
            ShellDb2SequenceDesignTab tab = this.getSequenceDesignTab(event.getDbItem(), event.sequenceName());
            if (tab != null) {
                tab.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshSequences(this.getClient());
    }

    @EventSubscribe
    private void onSequenceDesign(ShellDb2SequenceDesignEvent event) {
        try {
            ShellDb2SequenceDesignTab tab = this.getSequenceDesignTab(event.getDbItem(), event.sequenceName());
            if (tab == null) {
                tab = new ShellDb2SequenceDesignTab();
                tab.init(event.data(), event.getDbItem());
                this.addTab(tab);
            }
            this.select(tab);
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    @EventSubscribe
    private void onSequenceDropped(ShellDb2SequenceDroppedEvent event) {
        try {
            ShellDb2SequenceDesignTab tab1 = this.getSequenceDesignTab(event.getDbItem(), event.sequenceName());
            if (tab1 != null) {
                tab1.closeTab();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        ShellDb2QueryUtil.refreshSequences(this.getClient());
    }
}
