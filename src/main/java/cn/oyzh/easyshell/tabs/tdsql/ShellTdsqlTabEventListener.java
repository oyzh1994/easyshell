//package cn.oyzh.easyshell.tabs.tdsql;
//
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
//import cn.oyzh.easyshell.event.tdsql.database.ShellTdsqlDatabaseClosedEvent;
//import cn.oyzh.easyshell.event.tdsql.database.ShellTdsqlDatabaseDroppedEvent;
//import cn.oyzh.easyshell.event.tdsql.event.ShellTdsqlEventDesignEvent;
//import cn.oyzh.easyshell.event.tdsql.event.ShellTdsqlEventDroppedEvent;
//import cn.oyzh.easyshell.event.tdsql.event.ShellTdsqlEventRenamedEvent;
//import cn.oyzh.easyshell.event.tdsql.terminal.ShellTdsqlTerminalOpenEvent;
//import cn.oyzh.easyshell.event.tdsql.function.ShellTdsqlFunctionDesignEvent;
//import cn.oyzh.easyshell.event.tdsql.function.ShellTdsqlFunctionDroppedEvent;
//import cn.oyzh.easyshell.event.tdsql.function.ShellTdsqlFunctionRenamedEvent;
//import cn.oyzh.easyshell.event.tdsql.procedure.ShellTdsqlProcedureDesignEvent;
//import cn.oyzh.easyshell.event.tdsql.procedure.ShellTdsqlProcedureDroppedEvent;
//import cn.oyzh.easyshell.event.tdsql.procedure.ShellTdsqlProcedureRenamedEvent;
//import cn.oyzh.easyshell.event.tdsql.query.ShellTdsqlQueryAddEvent;
//import cn.oyzh.easyshell.event.tdsql.query.ShellTdsqlQueryDeletedEvent;
//import cn.oyzh.easyshell.event.tdsql.query.ShellTdsqlQueryOpenEvent;
//import cn.oyzh.easyshell.event.tdsql.query.ShellTdsqlQueryRenamedEvent;
//import cn.oyzh.easyshell.event.tdsql.table.ShellTdsqlTableAlertedEvent;
//import cn.oyzh.easyshell.event.tdsql.table.ShellTdsqlTableClearedEvent;
//import cn.oyzh.easyshell.event.tdsql.table.ShellTdsqlTableDesignEvent;
//import cn.oyzh.easyshell.event.tdsql.table.ShellTdsqlTableDroppedEvent;
//import cn.oyzh.easyshell.event.tdsql.table.ShellTdsqlTableOpenEvent;
//import cn.oyzh.easyshell.event.tdsql.table.ShellTdsqlTableRenamedEvent;
//import cn.oyzh.easyshell.event.tdsql.table.ShellTdsqlTableTruncatedEvent;
//import cn.oyzh.easyshell.event.tdsql.view.ShellTdsqlViewAlertedEvent;
//import cn.oyzh.easyshell.event.tdsql.view.ShellTdsqlViewDesignEvent;
//import cn.oyzh.easyshell.event.tdsql.view.ShellTdsqlViewDroppedEvent;
//import cn.oyzh.easyshell.event.tdsql.view.ShellTdsqlViewOpenEvent;
//import cn.oyzh.easyshell.event.tdsql.view.ShellTdsqlViewRenamedEvent;
//import cn.oyzh.easyshell.tabs.tdsql.event.ShellTdsqlEventDesignTab;
//import cn.oyzh.easyshell.tabs.tdsql.function.ShellTdsqlFunctionDesignTab;
//import cn.oyzh.easyshell.tabs.tdsql.terminal.ShellTdsqlTerminalTab;
//import cn.oyzh.easyshell.tabs.tdsql.procedure.ShellTdsqlProcedureDesignTab;
//import cn.oyzh.easyshell.tabs.tdsql.query.ShellTdsqlQueryMainTab;
//import cn.oyzh.easyshell.tabs.tdsql.table.ShellTdsqlTableDesignTab;
//import cn.oyzh.easyshell.tabs.tdsql.table.ShellTdsqlTableRecordTab;
//import cn.oyzh.easyshell.tabs.tdsql.view.ShellTdsqlViewDesignTab;
//import cn.oyzh.easyshell.tabs.tdsql.view.ShellTdsqlViewRecordTab;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.event.EventListener;
//import cn.oyzh.event.EventSubscribe;
//import cn.oyzh.fx.plus.controls.tab.FXTabPane;
//import cn.oyzh.fx.plus.information.MessageBox;
//import javafx.scene.control.Tab;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * @author oyzh
// * @since 2024-09-12
// */
//public class ShellTdsqlTabEventListener implements EventListener {
//
//    private final FXTabPane tabPane;
//
//    public ShellTdsqlTabEventListener(FXTabPane tabPane) {
//        this.tabPane = tabPane;
//    }
//
//    private List<Tab> getTabs() {
//        return this.tabPane.getTabs();
//    }
//
//    private void addTab(Tab tab) {
//        this.tabPane.addTab(tab);
//    }
//
//    private void select(Tab tab) {
//        this.tabPane.select(tab);
//    }
//
//    private void removeTab(Tab tab) {
//        this.tabPane.removeTab(tab);
//    }
//
//    private void removeTab(List<? extends Tab> tab) {
//        this.tabPane.removeTab(tab);
//    }
//
//    /**
//     * 获取事件tab
//     *
//     * @param dbItem    db节点
//     * @param eventName 事件名称
//     * @return 结果
//     */
//    private ShellTdsqlEventDesignTab getEventDesignTab(ShellTdsqlDatabaseTreeItem dbItem, String eventName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlEventDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(eventName, tab1.eventName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取函数tab
//     *
//     * @param dbItem       db节点
//     * @param functionName 函数名称
//     * @return 结果
//     */
//    private ShellTdsqlFunctionDesignTab getFunctionDesignTab(ShellTdsqlDatabaseTreeItem dbItem, String functionName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlFunctionDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(functionName, tab1.functionName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取过程tab
//     *
//     * @param dbItem        db节点
//     * @param procedureName 过程名称
//     * @return 结果
//     */
//    private ShellTdsqlProcedureDesignTab getProcedureDesignTab(ShellTdsqlDatabaseTreeItem dbItem, String procedureName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlProcedureDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(procedureName, tab1.procedureName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取表记录tab
//     *
//     * @param dbItem    db节点
//     * @param tableName 表名称
//     * @return 结果
//     */
//    private ShellTdsqlTableRecordTab getTableRecordTab(ShellTdsqlDatabaseTreeItem dbItem, String tableName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlTableRecordTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(tableName, tab1.tableName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取表设计tab
//     *
//     * @param dbItem    db节点
//     * @param tableName 表名称
//     * @return 结果
//     */
//    private ShellTdsqlTableDesignTab getTableDesignTab(ShellTdsqlDatabaseTreeItem dbItem, String tableName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlTableDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equalsIgnoreCase(tableName, tab1.tableName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取视图记录tab
//     *
//     * @param dbItem   db节点
//     * @param viewName 视图名称
//     * @return 结果
//     */
//    private ShellTdsqlViewRecordTab getViewRecordTab(ShellTdsqlDatabaseTreeItem dbItem, String viewName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlViewRecordTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(viewName, tab1.viewName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取设计记录tab
//     *
//     * @param dbItem   db节点
//     * @param viewName 视图名称
//     * @return 结果
//     */
//    private ShellTdsqlViewDesignTab getViewDesignTab(ShellTdsqlDatabaseTreeItem dbItem, String viewName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlViewDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(viewName, tab1.viewName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//
//    // /**
//    //  * 获取tab列表
//    //  *
//    //  * @return tab列表
//    //  */
//    // public List<ShellTdsqlBaseTab> getBaseTabs() {
//    //     List<ShellTdsqlBaseTab> list = new ArrayList<>();
//    //     for (Tab tab : this.getTabs()) {
//    //         if (tab instanceof ShellTdsqlBaseTab tab1) {
//    //             list.add(tab1);
//    //         }
//    //     }
//    //     return list;
//    // }
//
//    /**
//     * 获取tab列表
//     *
//     * @param dbItem 数据节点
//     * @return tab列表
//     */
//    private List<ShellTdsqlBaseTab> getBaseTabs(ShellTdsqlDatabaseTreeItem dbItem) {
//        List<ShellTdsqlBaseTab> list = new ArrayList<>();
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlBaseTab tab1 && tab1.dbItem() == dbItem) {
//                list.add(tab1);
//            }
//        }
//        return list;
//    }
//
//    /**
//     * 获取查询tab
//     *
//     * @param queryId 数据id
//     * @return 结果
//     */
//    private ShellTdsqlQueryMainTab getTdsqlQueryMainTab(String queryId) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlQueryMainTab tab1 && StringUtil.equals(tab1.queryId(), queryId)) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 表打开事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onTableOpen(ShellTdsqlTableOpenEvent event) {
//        try {
//            ShellTdsqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
//            if (tab == null) {
//                tab = new ShellTdsqlTableRecordTab();
//                this.addTab(tab);
//            }
//            this.select(tab);
//            tab.init(event.data());
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 表重命名事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onTableRenamed(ShellTdsqlTableRenamedEvent event) {
//        try {
//            ShellTdsqlTableRecordTab tab1 = this.getTableRecordTab(event.getDbItem(), event.getNewTableName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellTdsqlTableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
//            if (tab2 != null) {
//                tab2.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 表清空事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onTableCleared(ShellTdsqlTableClearedEvent event) {
//        try {
//            ShellTdsqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
//            if (tab != null) {
//                tab.reload();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 表截断事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onTableTruncated(ShellTdsqlTableTruncatedEvent event) {
//        try {
//            ShellTdsqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
//            if (tab != null) {
//                tab.reload();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 表删除事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onTableDropped(ShellTdsqlTableDroppedEvent event) {
//        try {
//            ShellTdsqlTableRecordTab tab1 = this.getTableRecordTab(event.getDbItem(), event.tableName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellTdsqlTableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
//            if (tab2 != null) {
//                tab2.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    // /**
//    //  * 表过滤事件
//    //  *
//    //  * @param event 事件
//    //  */
//    // @EventSubscribe
//    // private void onTableFiltered(TdsqlTableFilteredEvent event) {
//    //     try {
//    //         ShellTdsqlTableRecordTab tableTab = this.getTableRecordTab(event.getDbItem(), event.tableName());
//    //         if (tableTab != null) {
//    //             tableTab.setFilters(event.getFilters());
//    //             tableTab.reload();
//    //         }
//    //     } catch (Exception ex) {
//    //         ex.printStackTrace();
//    //     }
//    // }
//
//    /**
//     * 表变更事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onTableAlerted(ShellTdsqlTableAlertedEvent event) {
//        try {
//            ShellTdsqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.data());
//            if (tab != null) {
//                tab.flush();
//                tab.reload();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 视图打开事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onViewOpen(ShellTdsqlViewOpenEvent event) {
//        try {
//            ShellTdsqlViewRecordTab tab = this.getViewRecordTab(event.getDbItem(), event.viewName());
//            if (tab == null) {
//                tab = new ShellTdsqlViewRecordTab();
//                this.addTab(tab);
//            }
//            this.select(tab);
//            tab.init(event.data());
//        } catch (Exception ex) {
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }
//
//    // /**
//    //  * 视图过滤事件
//    //  *
//    //  * @param event 事件
//    //  */
//    // @EventSubscribe
//    // private void onViewFiltered(TdsqlViewFilteredEvent event) {
//    //     try {
//    //         ShellTdsqlViewRecordTab viewRecordTab = this.getViewRecordTab(event.getDbItem(), event.viewName());
//    //         if (viewRecordTab != null) {
//    //             viewRecordTab.setFilters(event.getFilters());
//    //             viewRecordTab.reload();
//    //         }
//    //     } catch (Exception ex) {
//    //         ex.printStackTrace();
//    //     }
//    // }
//
//    /**
//     * 查询新增事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onQueryAdd(ShellTdsqlQueryAddEvent event) {
//        try {
//            ShellTdsqlQueryMainTab tab = new ShellTdsqlQueryMainTab();
//            this.addTab(tab);
//            this.select(tab);
//            ShellQuery query = new ShellQuery();
//            tab.init(query, event.data());
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 查询删除事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onQueryDeleted(ShellTdsqlQueryDeletedEvent event) {
//        try {
//            ShellTdsqlQueryMainTab tab = this.getTdsqlQueryMainTab(event.queryId());
//            if (tab != null) {
//                this.removeTab(tab);
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 查询打开事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onQueryOpen(ShellTdsqlQueryOpenEvent event) {
//        try {
//            ShellTdsqlQueryMainTab tab = this.getTdsqlQueryMainTab(event.queryId());
//            if (tab == null) {
//                tab = new ShellTdsqlQueryMainTab();
//                tab.init(event.data(), event.getDbItem());
//                this.addTab(tab);
//            }
//            this.select(tab);
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 查询重命名事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onQueryRenamed(ShellTdsqlQueryRenamedEvent event) {
//        try {
//            ShellTdsqlQueryMainTab tab = this.getTdsqlQueryMainTab(event.data());
//            if (tab != null) {
//                tab.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 事件重命名事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onEventRenamed(ShellTdsqlEventRenamedEvent event) {
//        try {
//            ShellTdsqlEventDesignTab tab = this.getEventDesignTab(event.getDbItem(), event.eventName());
//            if (tab != null) {
//                tab.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 函数重命名事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onFunctionRenamed(ShellTdsqlFunctionRenamedEvent event) {
//        try {
//            ShellTdsqlFunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
//            if (tab != null) {
//                tab.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 过程重命名事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onProcedureRenamed(ShellTdsqlProcedureRenamedEvent event) {
//        try {
//            ShellTdsqlProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
//            if (tab != null) {
//                tab.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 数据库关闭事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onDatabaseClosed(ShellTdsqlDatabaseClosedEvent event) {
//        this.removeTab(this.getBaseTabs(event.data()));
//    }
//
//    /**
//     * 数据库删除事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onDatabaseDropped(ShellTdsqlDatabaseDroppedEvent event) {
//        this.removeTab(this.getBaseTabs(event.data()));
//    }
//
//    /**
//     * 函数设计事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onFunctionDesign(ShellTdsqlFunctionDesignEvent event) {
//        try {
//            ShellTdsqlFunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
//            if (tab == null) {
//                tab = new ShellTdsqlFunctionDesignTab();
//                tab.init(event.data(), event.getDbItem());
//                this.addTab(tab);
//            }
//            this.select(tab);
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 过程设计事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onProcedureDesign(ShellTdsqlProcedureDesignEvent event) {
//        try {
//            ShellTdsqlProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
//            if (tab == null) {
//                tab = new ShellTdsqlProcedureDesignTab();
//                tab.init(event.data(), event.getDbItem());
//                this.addTab(tab);
//            }
//            this.select(tab);
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 事件设计事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onEventDesign(ShellTdsqlEventDesignEvent event) {
//        try {
//            ShellTdsqlEventDesignTab tab = this.getEventDesignTab(event.getDbItem(), event.eventName());
//            if (tab == null) {
//                tab = new ShellTdsqlEventDesignTab();
//                tab.init(event.data(), event.getDbItem());
//                this.addTab(tab);
//            }
//            this.select(tab);
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 视图设计事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onViewDesign(ShellTdsqlViewDesignEvent event) {
//        try {
//            ShellTdsqlViewDesignTab tab = this.getViewDesignTab(event.getDbItem(), event.viewName());
//            if (tab == null) {
//                tab = new ShellTdsqlViewDesignTab();
//                tab.init(event.data(), event.getDbItem());
//                this.addTab(tab);
//            }
//            this.select(tab);
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 表设计事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onTableDesign(ShellTdsqlTableDesignEvent event) {
//        try {
//            ShellTdsqlTableDesignTab tab = this.getTableDesignTab(event.getDbItem(), event.tableName());
//            if (tab == null) {
//                tab = new ShellTdsqlTableDesignTab();
//                tab.init(event.data(), event.getDbItem());
//                this.addTab(tab);
//            }
//            this.select(tab);
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 视图变更事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void viewAlerted(ShellTdsqlViewAlertedEvent event) {
//        try {
//            ShellTdsqlViewRecordTab tab = this.getViewRecordTab(event.getDbItem(), event.data());
//            if (tab != null) {
//                tab.flush();
//                tab.reload();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 视图重命名事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onViewRenamed(ShellTdsqlViewRenamedEvent event) {
//        try {
//            ShellTdsqlViewRecordTab tab1 = this.getViewRecordTab(event.getDbItem(), event.getNewViewName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellTdsqlViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
//            if (tab2 != null) {
//                tab2.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 视图删除事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onViewDropped(ShellTdsqlViewDroppedEvent event) {
//        try {
//            ShellTdsqlViewRecordTab tab1 = this.getViewRecordTab(event.getDbItem(), event.viewName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellTdsqlViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
//            if (tab2 != null) {
//                tab2.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 事件删除事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onEventDropped(ShellTdsqlEventDroppedEvent event) {
//        try {
//            ShellTdsqlEventDesignTab tab1 = this.getEventDesignTab(event.getDbItem(), event.eventName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 函数删除事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onFunctionDropped(ShellTdsqlFunctionDroppedEvent event) {
//        try {
//            ShellTdsqlFunctionDesignTab tab1 = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 过程删除事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onProcedureDropped(ShellTdsqlProcedureDroppedEvent event) {
//        try {
//            ShellTdsqlProcedureDesignTab tab1 = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    @EventSubscribe
//    private void onTerminalOpen(ShellTdsqlTerminalOpenEvent event) {
//        try {
//            ShellTdsqlTerminalTab tab = this.getTerminalTab(event.data(), event.getDbName());
//            if (tab == null) {
//                tab = new ShellTdsqlTerminalTab();
//                this.addTab(tab);
//            }
//            this.select(tab);
//            tab.init(event.data(), event.getDbName());
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    private ShellTdsqlTerminalTab getTerminalTab(ShellTdsqlClient client, String dbName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTdsqlTerminalTab tab1 && tab1.client() == client && StringUtil.equals(dbName, tab1.dbName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//}
