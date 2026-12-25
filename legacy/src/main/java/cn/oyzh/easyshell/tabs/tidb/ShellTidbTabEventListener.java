//package cn.oyzh.easyshell.tabs.tidb;
//
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.tidb.ShellTidbClient;
//import cn.oyzh.easyshell.event.tidb.database.ShellTidbDatabaseClosedEvent;
//import cn.oyzh.easyshell.event.tidb.database.ShellTidbDatabaseDroppedEvent;
//import cn.oyzh.easyshell.event.tidb.event.ShellTidbEventDesignEvent;
//import cn.oyzh.easyshell.event.tidb.event.ShellTidbEventDroppedEvent;
//import cn.oyzh.easyshell.event.tidb.event.ShellTidbEventRenamedEvent;
//import cn.oyzh.easyshell.event.tidb.terminal.ShellTidbTerminalOpenEvent;
//import cn.oyzh.easyshell.event.tidb.function.ShellTidbFunctionDesignEvent;
//import cn.oyzh.easyshell.event.tidb.function.ShellTidbFunctionDroppedEvent;
//import cn.oyzh.easyshell.event.tidb.function.ShellTidbFunctionRenamedEvent;
//import cn.oyzh.easyshell.event.tidb.procedure.ShellTidbProcedureDesignEvent;
//import cn.oyzh.easyshell.event.tidb.procedure.ShellTidbProcedureDroppedEvent;
//import cn.oyzh.easyshell.event.tidb.procedure.ShellTidbProcedureRenamedEvent;
//import cn.oyzh.easyshell.event.tidb.query.ShellTidbQueryAddEvent;
//import cn.oyzh.easyshell.event.tidb.query.ShellTidbQueryDeletedEvent;
//import cn.oyzh.easyshell.event.tidb.query.ShellTidbQueryOpenEvent;
//import cn.oyzh.easyshell.event.tidb.query.ShellTidbQueryRenamedEvent;
//import cn.oyzh.easyshell.event.tidb.table.ShellTidbTableAlertedEvent;
//import cn.oyzh.easyshell.event.tidb.table.ShellTidbTableClearedEvent;
//import cn.oyzh.easyshell.event.tidb.table.ShellTidbTableDesignEvent;
//import cn.oyzh.easyshell.event.tidb.table.ShellTidbTableDroppedEvent;
//import cn.oyzh.easyshell.event.tidb.table.ShellTidbTableOpenEvent;
//import cn.oyzh.easyshell.event.tidb.table.ShellTidbTableRenamedEvent;
//import cn.oyzh.easyshell.event.tidb.table.ShellTidbTableTruncatedEvent;
//import cn.oyzh.easyshell.event.tidb.view.ShellTidbViewAlertedEvent;
//import cn.oyzh.easyshell.event.tidb.view.ShellTidbViewDesignEvent;
//import cn.oyzh.easyshell.event.tidb.view.ShellTidbViewDroppedEvent;
//import cn.oyzh.easyshell.event.tidb.view.ShellTidbViewOpenEvent;
//import cn.oyzh.easyshell.event.tidb.view.ShellTidbViewRenamedEvent;
//import cn.oyzh.easyshell.tabs.tidb.event.ShellTidbEventDesignTab;
//import cn.oyzh.easyshell.tabs.tidb.function.ShellTidbFunctionDesignTab;
//import cn.oyzh.easyshell.tabs.tidb.terminal.ShellTidbTerminalTab;
//import cn.oyzh.easyshell.tabs.tidb.procedure.ShellTidbProcedureDesignTab;
//import cn.oyzh.easyshell.tabs.tidb.query.ShellTidbQueryMainTab;
//import cn.oyzh.easyshell.tabs.tidb.table.ShellTidbTableDesignTab;
//import cn.oyzh.easyshell.tabs.tidb.table.ShellTidbTableRecordTab;
//import cn.oyzh.easyshell.tabs.tidb.view.ShellTidbViewDesignTab;
//import cn.oyzh.easyshell.tabs.tidb.view.ShellTidbViewRecordTab;
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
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
//public class ShellTidbTabEventListener implements EventListener {
//
//    private final FXTabPane tabPane;
//
//    public ShellTidbTabEventListener(FXTabPane tabPane) {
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
//    private ShellTidbEventDesignTab getEventDesignTab(ShellTidbDatabaseTreeItem dbItem, String eventName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbEventDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(eventName, tab1.eventName())) {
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
//    private ShellTidbFunctionDesignTab getFunctionDesignTab(ShellTidbDatabaseTreeItem dbItem, String functionName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbFunctionDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(functionName, tab1.functionName())) {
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
//    private ShellTidbProcedureDesignTab getProcedureDesignTab(ShellTidbDatabaseTreeItem dbItem, String procedureName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbProcedureDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(procedureName, tab1.procedureName())) {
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
//    private ShellTidbTableRecordTab getTableRecordTab(ShellTidbDatabaseTreeItem dbItem, String tableName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbTableRecordTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(tableName, tab1.tableName())) {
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
//    private ShellTidbTableDesignTab getTableDesignTab(ShellTidbDatabaseTreeItem dbItem, String tableName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbTableDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equalsIgnoreCase(tableName, tab1.tableName())) {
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
//    private ShellTidbViewRecordTab getViewRecordTab(ShellTidbDatabaseTreeItem dbItem, String viewName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbViewRecordTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(viewName, tab1.viewName())) {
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
//    private ShellTidbViewDesignTab getViewDesignTab(ShellTidbDatabaseTreeItem dbItem, String viewName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbViewDesignTab tab1 && tab1.dbItem() == dbItem && StringUtil.equals(viewName, tab1.viewName())) {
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
//    // public List<ShellTidbBaseTab> getBaseTabs() {
//    //     List<ShellTidbBaseTab> list = new ArrayList<>();
//    //     for (Tab tab : this.getTabs()) {
//    //         if (tab instanceof ShellTidbBaseTab tab1) {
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
//    private List<ShellTidbBaseTab> getBaseTabs(ShellTidbDatabaseTreeItem dbItem) {
//        List<ShellTidbBaseTab> list = new ArrayList<>();
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbBaseTab tab1 && tab1.dbItem() == dbItem) {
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
//    private ShellTidbQueryMainTab getTidbQueryMainTab(String queryId) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbQueryMainTab tab1 && StringUtil.equals(tab1.queryId(), queryId)) {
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
//    private void onTableOpen(ShellTidbTableOpenEvent event) {
//        try {
//            ShellTidbTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
//            if (tab == null) {
//                tab = new ShellTidbTableRecordTab();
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
//    private void onTableRenamed(ShellTidbTableRenamedEvent event) {
//        try {
//            ShellTidbTableRecordTab tab1 = this.getTableRecordTab(event.getDbItem(), event.getNewTableName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellTidbTableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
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
//    private void onTableCleared(ShellTidbTableClearedEvent event) {
//        try {
//            ShellTidbTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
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
//    private void onTableTruncated(ShellTidbTableTruncatedEvent event) {
//        try {
//            ShellTidbTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.tableName());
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
//    private void onTableDropped(ShellTidbTableDroppedEvent event) {
//        try {
//            ShellTidbTableRecordTab tab1 = this.getTableRecordTab(event.getDbItem(), event.tableName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellTidbTableDesignTab tab2 = this.getTableDesignTab(event.getDbItem(), event.tableName());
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
//    // private void onTableFiltered(TidbTableFilteredEvent event) {
//    //     try {
//    //         ShellTidbTableRecordTab tableTab = this.getTableRecordTab(event.getDbItem(), event.tableName());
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
//    private void onTableAlerted(ShellTidbTableAlertedEvent event) {
//        try {
//            ShellTidbTableRecordTab tab = this.getTableRecordTab(event.getDbItem(), event.data());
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
//    private void onViewOpen(ShellTidbViewOpenEvent event) {
//        try {
//            ShellTidbViewRecordTab tab = this.getViewRecordTab(event.getDbItem(), event.viewName());
//            if (tab == null) {
//                tab = new ShellTidbViewRecordTab();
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
//    // private void onViewFiltered(TidbViewFilteredEvent event) {
//    //     try {
//    //         ShellTidbViewRecordTab viewRecordTab = this.getViewRecordTab(event.getDbItem(), event.viewName());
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
//    private void onQueryAdd(ShellTidbQueryAddEvent event) {
//        try {
//            ShellTidbQueryMainTab tab = new ShellTidbQueryMainTab();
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
//    private void onQueryDeleted(ShellTidbQueryDeletedEvent event) {
//        try {
//            ShellTidbQueryMainTab tab = this.getTidbQueryMainTab(event.queryId());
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
//    private void onQueryOpen(ShellTidbQueryOpenEvent event) {
//        try {
//            ShellTidbQueryMainTab tab = this.getTidbQueryMainTab(event.queryId());
//            if (tab == null) {
//                tab = new ShellTidbQueryMainTab();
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
//    private void onQueryRenamed(ShellTidbQueryRenamedEvent event) {
//        try {
//            ShellTidbQueryMainTab tab = this.getTidbQueryMainTab(event.data());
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
//    private void onEventRenamed(ShellTidbEventRenamedEvent event) {
//        try {
//            ShellTidbEventDesignTab tab = this.getEventDesignTab(event.getDbItem(), event.eventName());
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
//    private void onFunctionRenamed(ShellTidbFunctionRenamedEvent event) {
//        try {
//            ShellTidbFunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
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
//    private void onProcedureRenamed(ShellTidbProcedureRenamedEvent event) {
//        try {
//            ShellTidbProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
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
//    private void onDatabaseClosed(ShellTidbDatabaseClosedEvent event) {
//        this.removeTab(this.getBaseTabs(event.data()));
//    }
//
//    /**
//     * 数据库删除事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onDatabaseDropped(ShellTidbDatabaseDroppedEvent event) {
//        this.removeTab(this.getBaseTabs(event.data()));
//    }
//
//    /**
//     * 函数设计事件
//     *
//     * @param event 事件
//     */
//    @EventSubscribe
//    private void onFunctionDesign(ShellTidbFunctionDesignEvent event) {
//        try {
//            ShellTidbFunctionDesignTab tab = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
//            if (tab == null) {
//                tab = new ShellTidbFunctionDesignTab();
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
//    private void onProcedureDesign(ShellTidbProcedureDesignEvent event) {
//        try {
//            ShellTidbProcedureDesignTab tab = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
//            if (tab == null) {
//                tab = new ShellTidbProcedureDesignTab();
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
//    private void onEventDesign(ShellTidbEventDesignEvent event) {
//        try {
//            ShellTidbEventDesignTab tab = this.getEventDesignTab(event.getDbItem(), event.eventName());
//            if (tab == null) {
//                tab = new ShellTidbEventDesignTab();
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
//    private void onViewDesign(ShellTidbViewDesignEvent event) {
//        try {
//            ShellTidbViewDesignTab tab = this.getViewDesignTab(event.getDbItem(), event.viewName());
//            if (tab == null) {
//                tab = new ShellTidbViewDesignTab();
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
//    private void onTableDesign(ShellTidbTableDesignEvent event) {
//        try {
//            ShellTidbTableDesignTab tab = this.getTableDesignTab(event.getDbItem(), event.tableName());
//            if (tab == null) {
//                tab = new ShellTidbTableDesignTab();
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
//    private void viewAlerted(ShellTidbViewAlertedEvent event) {
//        try {
//            ShellTidbViewRecordTab tab = this.getViewRecordTab(event.getDbItem(), event.data());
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
//    private void onViewRenamed(ShellTidbViewRenamedEvent event) {
//        try {
//            ShellTidbViewRecordTab tab1 = this.getViewRecordTab(event.getDbItem(), event.getNewViewName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellTidbViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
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
//    private void onViewDropped(ShellTidbViewDroppedEvent event) {
//        try {
//            ShellTidbViewRecordTab tab1 = this.getViewRecordTab(event.getDbItem(), event.viewName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//            ShellTidbViewDesignTab tab2 = this.getViewDesignTab(event.getDbItem(), event.viewName());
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
//    private void onEventDropped(ShellTidbEventDroppedEvent event) {
//        try {
//            ShellTidbEventDesignTab tab1 = this.getEventDesignTab(event.getDbItem(), event.eventName());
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
//    private void onFunctionDropped(ShellTidbFunctionDroppedEvent event) {
//        try {
//            ShellTidbFunctionDesignTab tab1 = this.getFunctionDesignTab(event.getDbItem(), event.functionName());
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
//    private void onProcedureDropped(ShellTidbProcedureDroppedEvent event) {
//        try {
//            ShellTidbProcedureDesignTab tab1 = this.getProcedureDesignTab(event.getDbItem(), event.procedureName());
//            if (tab1 != null) {
//                tab1.closeTab();
//            }
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    @EventSubscribe
//    private void onTerminalOpen(ShellTidbTerminalOpenEvent event) {
//        try {
//            ShellTidbTerminalTab tab = this.getTerminalTab(event.data(), event.getDbName());
//            if (tab == null) {
//                tab = new ShellTidbTerminalTab();
//                this.addTab(tab);
//            }
//            this.select(tab);
//            tab.init(event.data(), event.getDbName());
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    private ShellTidbTerminalTab getTerminalTab(ShellTidbClient client, String dbName) {
//        for (Tab tab : this.getTabs()) {
//            if (tab instanceof ShellTidbTerminalTab tab1 && tab1.client() == client && StringUtil.equals(dbName, tab1.dbName())) {
//                return tab1;
//            }
//        }
//        return null;
//    }
//}
