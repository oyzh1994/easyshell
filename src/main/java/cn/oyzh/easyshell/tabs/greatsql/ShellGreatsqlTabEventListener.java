//package cn.oyzh.easyshell.tabs.greatsql;
//
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
//import cn.oyzh.easyshell.event.greatsql.database.ShellGreatsqlDatabaseClosedEvent;
//import cn.oyzh.easyshell.event.greatsql.database.ShellGreatsqlDatabaseDroppedEvent;
//import cn.oyzh.easyshell.event.greatsql.event.ShellGreatsqlEventDesignEvent;
//import cn.oyzh.easyshell.event.greatsql.event.ShellGreatsqlEventDroppedEvent;
//import cn.oyzh.easyshell.event.greatsql.event.ShellGreatsqlEventRenamedEvent;
//import cn.oyzh.easyshell.event.greatsql.terminal.ShellGreatsqlTerminalOpenEvent;
//import cn.oyzh.easyshell.event.greatsql.function.ShellGreatsqlFunctionDesignEvent;
//import cn.oyzh.easyshell.event.greatsql.function.ShellGreatsqlFunctionDroppedEvent;
//import cn.oyzh.easyshell.event.greatsql.function.ShellGreatsqlFunctionRenamedEvent;
//import cn.oyzh.easyshell.event.greatsql.procedure.ShellGreatsqlProcedureDesignEvent;
//import cn.oyzh.easyshell.event.greatsql.procedure.ShellGreatsqlProcedureDroppedEvent;
//import cn.oyzh.easyshell.event.greatsql.procedure.ShellGreatsqlProcedureRenamedEvent;
//import cn.oyzh.easyshell.event.greatsql.query.ShellGreatsqlQueryAddEvent;
//import cn.oyzh.easyshell.event.greatsql.query.ShellGreatsqlQueryDeletedEvent;
//import cn.oyzh.easyshell.event.greatsql.query.ShellGreatsqlQueryOpenEvent;
//import cn.oyzh.easyshell.event.greatsql.query.ShellGreatsqlQueryRenamedEvent;
//import cn.oyzh.easyshell.event.greatsql.table.ShellGreatsqlTableAlertedEvent;
//import cn.oyzh.easyshell.event.greatsql.table.ShellGreatsqlTableClearedEvent;
//import cn.oyzh.easyshell.event.greatsql.table.ShellGreatsqlTableDesignEvent;
//import cn.oyzh.easyshell.event.greatsql.table.ShellGreatsqlTableDroppedEvent;
//import cn.oyzh.easyshell.event.greatsql.table.ShellGreatsqlTableOpenEvent;
//import cn.oyzh.easyshell.event.greatsql.table.ShellGreatsqlTableRenamedEvent;
//import cn.oyzh.easyshell.event.greatsql.table.ShellGreatsqlTableTruncatedEvent;
//import cn.oyzh.easyshell.event.greatsql.view.ShellGreatsqlViewAlertedEvent;
//import cn.oyzh.easyshell.event.greatsql.view.ShellGreatsqlViewDesignEvent;
//import cn.oyzh.easyshell.event.greatsql.view.ShellGreatsqlViewDroppedEvent;
//import cn.oyzh.easyshell.event.greatsql.view.ShellGreatsqlViewOpenEvent;
//import cn.oyzh.easyshell.event.greatsql.view.ShellGreatsqlViewRenamedEvent;
//import cn.oyzh.easyshell.tabs.greatsql.event.ShellGreatsqlEventDesignTab;
//import cn.oyzh.easyshell.tabs.greatsql.function.ShellGreatsqlFunctionDesignTab;
//import cn.oyzh.easyshell.tabs.greatsql.terminal.ShellGreatsqlTerminalTab;
//import cn.oyzh.easyshell.tabs.greatsql.procedure.ShellGreatsqlProcedureDesignTab;
//import cn.oyzh.easyshell.tabs.greatsql.query.ShellGreatsqlQueryMainTab;
//import cn.oyzh.easyshell.tabs.greatsql.table.ShellGreatsqlTableDesignTab;
//import cn.oyzh.easyshell.tabs.greatsql.table.ShellGreatsqlTableRecordTab;
//import cn.oyzh.easyshell.tabs.greatsql.view.ShellGreatsqlViewDesignTab;
//import cn.oyzh.easyshell.tabs.greatsql.view.ShellGreatsqlViewRecordTab;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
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
//public class ShellGreatsqlTabEventListener implements EventListener {
//
//    private final FXTabPane tabPane;
//
//    public ShellGreatsqlTabEventListener(FXTabPane tabPane) {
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
//    private ShellGreatsqlEventDesignTab getEventDesignTab(ShellGreatsqlDatabaseTreeItem dbItem, String eventName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlEventDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(eventName, tab1.eventName())) {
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
//    private ShellGreatsqlFunctionDesignTab getFunctionDesignTab(ShellGreatsqlDatabaseTreeItem dbItem, String functionName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlFunctionDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(functionName, tab1.functionName())) {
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
//    private ShellGreatsqlProcedureDesignTab getProcedureDesignTab(ShellGreatsqlDatabaseTreeItem dbItem, String procedureName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlProcedureDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(procedureName, tab1.procedureName())) {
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
//    private ShellGreatsqlTableRecordTab getTableRecordTab(ShellGreatsqlDatabaseTreeItem dbItem, String tableName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlTableRecordTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(tableName, tab1.tableName())) {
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
//    private ShellGreatsqlTableDesignTab getTableDesignTab(ShellGreatsqlDatabaseTreeItem dbItem, String tableName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlTableDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equalsIgnoreCase(tableName, tab1.tableName())) {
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
//    private ShellGreatsqlViewRecordTab getViewRecordTab(ShellGreatsqlDatabaseTreeItem dbItem, String viewName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlViewRecordTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(viewName, tab1.viewName())) {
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
//    private ShellGreatsqlViewDesignTab getViewDesignTab(ShellGreatsqlDatabaseTreeItem dbItem, String viewName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlViewDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(viewName, tab1.viewName())) {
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
//    // public List<ShellGreatsqlBaseTab> getBaseTabs() {
//    //     List<ShellGreatsqlBaseTab> list = new ArrayList<>();
//    //     for (Tab tab : this.getTabs()) {
//    //         if (tab instanceof ShellGreatsqlBaseTab tab1) {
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
//    private List<ShellGreatsqlBaseTab> getBaseTabs(ShellGreatsqlDatabaseTreeItem dbItem) {
//        List<ShellGreatsqlBaseTab> list = new ArrayList<>();
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlBaseTab tab1 && tab1.dbItem() == dbItem) {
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
//    private ShellGreatsqlQueryMainTab getGreatsqlQueryMainTab(String queryId) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlQueryMainTab tab1 && StringUtil.equals(tab1.queryId(), queryId)) {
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
//    private void onTableOpen(ShellGreatsqlTableOpenEvent event) {
//        try {
//            ShellGreatsqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
//            if (tab == null) {
//                tab = new ShellGreatsqlTableRecordTab();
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
//    private void onTableRenamed(ShellGreatsqlTableRenamedEvent event) {
//        try {
//            ShellGreatsqlTableRecordTab tab1 = this.getTableRecordTab(event.getDbItem(), event.getNewTableName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellGreatsqlTableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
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
//    private void onTableCleared(ShellGreatsqlTableClearedEvent event) {
//        try {
//            ShellGreatsqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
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
//    private void onTableTruncated(ShellGreatsqlTableTruncatedEvent event) {
//        try {
//            ShellGreatsqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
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
//    private void onTableDropped(ShellGreatsqlTableDroppedEvent event) {
//        try {
//            ShellGreatsqlTableRecordTab tab1 = this.getTableRecordTab(event.getDbItem(), event.tableName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellGreatsqlTableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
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
//    // private void onTableFiltered(GreatsqlTableFilteredEvent event) {
//    //     try {
//    //         ShellGreatsqlTableRecordTab tableTab = this.getTableRecordTab(event.getDbItem(), event.tableName());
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
//    private void onTableAlerted(ShellGreatsqlTableAlertedEvent event) {
//        try {
//            ShellGreatsqlTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.data());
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
//    private void onViewOpen(ShellGreatsqlViewOpenEvent event) {
//        try {
//            ShellGreatsqlViewRecordTab tab = this.getViewRecordTab(event.getDbItem(), event.viewName());
//            if (tab == null) {
//                tab = new ShellGreatsqlViewRecordTab();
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
//    // private void onViewFiltered(GreatsqlViewFilteredEvent event) {
//    //     try {
//    //         ShellGreatsqlViewRecordTab viewRecordTab = this.getViewRecordTab(event.getDbItem(), event.viewName());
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
//    private void onQueryAdd(ShellGreatsqlQueryAddEvent event) {
//        try {
//            ShellGreatsqlQueryMainTab tab = new ShellGreatsqlQueryMainTab();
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
//    private void onQueryDeleted(ShellGreatsqlQueryDeletedEvent event) {
//        try {
//            ShellGreatsqlQueryMainTab tab = this.getGreatsqlQueryMainTab(event.queryId());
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
//    private void onQueryOpen(ShellGreatsqlQueryOpenEvent event) {
//        try {
//            ShellGreatsqlQueryMainTab tab = this.getGreatsqlQueryMainTab(event.queryId());
//            if (tab == null) {
//                tab = new ShellGreatsqlQueryMainTab();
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
//    private void onQueryRenamed(ShellGreatsqlQueryRenamedEvent event) {
//        try {
//            ShellGreatsqlQueryMainTab tab = this.getGreatsqlQueryMainTab(event.data());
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
//    private void onEventRenamed(ShellGreatsqlEventRenamedEvent event) {
//        try {
//            ShellGreatsqlEventDesignTab tab = this.getEventDesignTab(event.getDbItem(), event.eventName());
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
//    private void onFunctionRenamed(ShellGreatsqlFunctionRenamedEvent event) {
//        try {
//            ShellGreatsqlFunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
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
//    private void onProcedureRenamed(ShellGreatsqlProcedureRenamedEvent event) {
//        try {
//            ShellGreatsqlProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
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
//    private void onDatabaseClosed(ShellGreatsqlDatabaseClosedEvent event) {
//        this.removeTab(this.getBaseTabs(event.data()));
//    }
//
//    /**
//     * 数据库删除事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onDatabaseDropped(ShellGreatsqlDatabaseDroppedEvent event) {
//        this.removeTab(this.getBaseTabs(event.data()));
//    }
//
//    /**
//     * 函数设计事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onFunctionDesign(ShellGreatsqlFunctionDesignEvent event) {
//        try {
//            ShellGreatsqlFunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
//            if (tab == null) {
//                tab = new ShellGreatsqlFunctionDesignTab();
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
//    private void onProcedureDesign(ShellGreatsqlProcedureDesignEvent event) {
//        try {
//            ShellGreatsqlProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
//            if (tab == null) {
//                tab = new ShellGreatsqlProcedureDesignTab();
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
//    private void onEventDesign(ShellGreatsqlEventDesignEvent event) {
//        try {
//            ShellGreatsqlEventDesignTab tab = this.getEventDesignTab(event.getDbItem(), event.eventName());
//            if (tab == null) {
//                tab = new ShellGreatsqlEventDesignTab();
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
//    private void onViewDesign(ShellGreatsqlViewDesignEvent event) {
//        try {
//            ShellGreatsqlViewDesignTab tab = this.getViewDesignTab(event.getDbItem(), event.viewName());
//            if (tab == null) {
//                tab = new ShellGreatsqlViewDesignTab();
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
//    private void onTableDesign(ShellGreatsqlTableDesignEvent event) {
//        try {
//            ShellGreatsqlTableDesignTab tab = this.getTableDesignTab(event.getDbItem(), event.tableName());
//            if (tab == null) {
//                tab = new ShellGreatsqlTableDesignTab();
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
//    private void viewAlerted(ShellGreatsqlViewAlertedEvent event) {
//        try {
//            ShellGreatsqlViewRecordTab tab = this.getViewRecordTab(event.getDbItem(), event.data());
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
//    private void onViewRenamed(ShellGreatsqlViewRenamedEvent event) {
//        try {
//            ShellGreatsqlViewRecordTab tab1 = this.getViewRecordTab(event.getDbItem(), event.getNewViewName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellGreatsqlViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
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
//    private void onViewDropped(ShellGreatsqlViewDroppedEvent event) {
//        try {
//            ShellGreatsqlViewRecordTab tab1 = this.getViewRecordTab(event.getDbItem(), event.viewName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellGreatsqlViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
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
//    private void onEventDropped(ShellGreatsqlEventDroppedEvent event) {
//        try {
//            ShellGreatsqlEventDesignTab tab1 = this.getEventDesignTab(event.getDbItem(), event.eventName());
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
//    private void onFunctionDropped(ShellGreatsqlFunctionDroppedEvent event) {
//        try {
//            ShellGreatsqlFunctionDesignTab tab1 = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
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
//    private void onProcedureDropped(ShellGreatsqlProcedureDroppedEvent event) {
//        try {
//            ShellGreatsqlProcedureDesignTab tab1 = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    @EventSubscribe
//    private void onTerminalOpen(ShellGreatsqlTerminalOpenEvent event) {
//        try {
//            ShellGreatsqlTerminalTab tab = this.getTerminalTab(event.data(), event.getDbName());
//            if (tab == null) {
//                tab = new ShellGreatsqlTerminalTab();
//                this.addTab(tab);
//            }
//            this.select(tab);
//            tab.init(event.data(), event.getDbName());
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    private ShellGreatsqlTerminalTab getTerminalTab(ShellGreatsqlClient client, String dbName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellGreatsqlTerminalTab tab1 && tab1.client() == client && StringUtil.equals(dbName, tab1.dbName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//}
