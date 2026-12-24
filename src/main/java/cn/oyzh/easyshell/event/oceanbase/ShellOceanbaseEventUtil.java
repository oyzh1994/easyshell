// 已由 cn.oyzh.easyshell.event.db 统一事件体系取代，原文注释保留待清理。
//package cn.oyzh.easyshell.event.oceanbase;
//
//import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaClosedEvent;
//import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaDroppedEvent;
//
///**
// * OceanBase事件工具
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseEventUtil {
//    /**
//     * 私有构造，禁止实例化
//     */
//    private ShellOceanbaseEventUtil() {
//    }
//
//    /**
//     * 表打开事件
//     *
//     * @param item   表节点
//     * @param dbItem 数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 表打开事件
//     *
//     * @param item   表节点
//     * @param dbItem 数据库节点
//     */
//    public static void tableOpen(ShellOceanbaseTableTreeItem item, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBTableOpenEvent event = new ShellDBTableOpenEvent();
//        event.data(item);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 表结构变更事件
//     *
//     * @param tableName 表名称
//     * @param dbItem    数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 表结构变更事件
//     *
//     * @param tableName 表名称
//     * @param dbItem    数据库节点
//     */
//    public static void tableAlerted(String tableName, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBTableAlertedEvent event = new ShellDBTableAlertedEvent();
//        event.data(tableName);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 表重命名事件
//     *
//     * @param tableName    表名称
//     * @param newTableName 新表名称
//     * @param dbItem       数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 表重命名事件
//     *
//     * @param tableName    表名称
//     * @param newTableName 新表名称
//     * @param dbItem       数据库节点
//     */
//    public static void tableRenamed(String tableName, String newTableName, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBTableRenamedEvent event = new ShellDBTableRenamedEvent();
//        event.setDbItem(dbItem);
//        event.data(tableName);
//        event.setNewTableName(newTableName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 视图重命名事件
//     *
//     * @param viewName    视图名称
//     * @param newViewName 新视图名称
//     * @param dbItem      数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 视图重命名事件
//     *
//     * @param viewName    视图名称
//     * @param newViewName 新视图名称
//     * @param dbItem      数据库节点
//     */
//    public static void viewRenamed(String viewName, String newViewName, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBViewRenamedEvent event = new ShellDBViewRenamedEvent();
//        event.setDbItem(dbItem);
//        event.data(viewName);
//        event.setNewViewName(newViewName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 事件重命名事件
//     *
//     * @param eventName    事件名称
//     * @param newEventName 新事件名称
//     * @param dbItem       数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 事件重命名事件
//     *
//     * @param eventName    事件名称
//     * @param newEventName 新事件名称
//     * @param dbItem       数据库节点
//     */
//    public static void eventRenamed(String eventName, String newEventName, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBEventRenamedEvent event = new ShellDBEventRenamedEvent();
//        event.setDbItem(dbItem);
//        event.data(eventName);
//        event.setNewEventName(newEventName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 函数重命名事件
//     *
//     * @param functionName    函数名称
//     * @param newFunctionName 新函数名称
//     * @param dbItem          数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 函数重命名事件
//     *
//     * @param functionName    函数名称
//     * @param newFunctionName 新函数名称
//     * @param dbItem          数据库节点
//     */
//    public static void functionRenamed(String functionName, String newFunctionName, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBFunctionRenamedEvent event = new ShellDBFunctionRenamedEvent();
//        event.setDbItem(dbItem);
//        event.data(functionName);
//        event.setNewFunctionName(newFunctionName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 存储过程重命名事件
//     *
//     * @param procedureName    存储过程名称
//     * @param newProcedureName 新存储过程名称
//     * @param dbItem           数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 存储过程重命名事件
//     *
//     * @param procedureName    存储过程名称
//     * @param newProcedureName 新存储过程名称
//     * @param dbItem           数据库节点
//     */
//    public static void procedureRenamed(String procedureName, String newProcedureName, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBProcedureRenamedEvent event = new ShellDBProcedureRenamedEvent();
//        event.setDbItem(dbItem);
//        event.data(procedureName);
//        event.setNewProcedureName(newProcedureName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 表清空事件
//     *
//     * @param tableItem 表节点
//     * @param dbItem    数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 表清空事件
//     *
//     * @param tableItem 表节点
//     * @param dbItem    数据库节点
//     */
//    public static void tableCleared(ShellOceanbaseTableTreeItem tableItem, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBTableClearedEvent event = new ShellDBTableClearedEvent();
//        event.setDbItem(dbItem);
//        event.data(tableItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 表截断事件
//     *
//     * @param tableItem 表节点
//     * @param dbItem    数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 表截断事件
//     *
//     * @param tableItem 表节点
//     * @param dbItem    数据库节点
//     */
//    public static void tableTruncated(ShellOceanbaseTableTreeItem tableItem, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBTableTruncatedEvent event = new ShellDBTableTruncatedEvent();
//        event.setDbItem(dbItem);
//        event.data(tableItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 表删除事件
//     *
//     * @param tableItem 表节点
//     * @param dbItem    数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 表删除事件
//     *
//     * @param tableItem 表节点
//     * @param dbItem    数据库节点
//     */
//    public static void tableDropped(ShellOceanbaseTableTreeItem tableItem, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBTableDroppedEvent event = new ShellDBTableDroppedEvent();
//        event.setDbItem(dbItem);
//        event.data(tableItem);
//        EventUtil.post(event);
//    }
//
//    // 旧实现：与 ShellDBSchemaEventUtil/ShellDBDatabaseEventUtil 的通用实现完全一致，已统一到 trees/db/scope 两个基类的默认回调，原文注释保留待清理
//    /**
//     * 数据库关闭事件
//     *
//     * @param dbItem 数据库节点
//     */
//    public static void databaseClosed(ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBSchemaClosedEvent event = new ShellDBSchemaClosedEvent();
//        event.data(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 数据库新增事件
//     *
//     * @param connectItem 连接节点
//     * @param database    数据库
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 数据库新增事件
//     *
//     * @param connectItem 连接节点
//     * @param database    数据库
//     */
//    public static void databaseAdded(ShellOceanbaseRootTreeItem connectItem, OceanbaseDatabase database) {
//        ShellDBSchemaAddedEvent event = new ShellDBSchemaAddedEvent();
//        event.data(database);
//        event.setConnectItem(connectItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 数据库更新事件
//     *
//     * @param connectItem 连接节点
//     * @param database    数据库
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 数据库更新事件
//     *
//     * @param connectItem 连接节点
//     * @param database    数据库
//     */
//    public static void databaseUpdated(ShellOceanbaseRootTreeItem connectItem, OceanbaseDatabase database) {
//        ShellDBSchemaUpdatedEvent event = new ShellDBSchemaUpdatedEvent();
//        event.data(database);
//        event.setConnectItem(connectItem);
//        EventUtil.post(event);
//    }
//
//    // 旧实现：与 ShellDBSchemaEventUtil/ShellDBDatabaseEventUtil 的通用实现完全一致，已统一到 trees/db/scope 两个基类的默认回调，原文注释保留待清理
//    /**
//     * 数据库删除事件
//     *
//     * @param dbItem 数据库节点
//     */
//    public static void databaseDropped(ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBSchemaDroppedEvent event = new ShellDBSchemaDroppedEvent();
//        event.data(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 查询新增事件
//     *
//     * @param item 数据库节点
//     */
//    public static void queryAdd(ShellOceanbaseDatabaseTreeItem item) {
//        ShellDBQueryAddEvent event = new ShellDBQueryAddEvent();
//        event.data(item);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 查询删除事件
//     *
//     * @param item 查询节点
//     */
//    public static void queryDeleted(ShellOceanbaseQueryTreeItem item) {
//        ShellDBQueryDeletedEvent event = new ShellDBQueryDeletedEvent();
//        event.data(item);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 查询打开事件
//     *
//     * @param query 查询
//     * @param item  数据库节点
//     */
//    public static void queryOpen(ShellQuery query, ShellOceanbaseDatabaseTreeItem item) {
//        ShellDBQueryOpenEvent event = new ShellDBQueryOpenEvent();
//        event.data(query);
//        event.setDbItem(item);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 查询重命名事件
//     *
//     * @param item      查询节点
//     * @param queryName 查询名称
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 查询重命名事件
//     *
//     * @param item      查询节点
//     * @param queryName 查询名称
//     */
//    public static void queryRenamed(ShellOceanbaseQueryTreeItem item, String queryName) {
//        ShellDBQueryRenamedEvent event = new ShellDBQueryRenamedEvent();
//        event.data(item);
//        event.setQueryName(queryName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 视图打开事件
//     *
//     * @param item   视图节点
//     * @param dbItem 数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 视图打开事件
//     *
//     * @param item   视图节点
//     * @param dbItem 数据库节点
//     */
//    public static void viewOpen(ShellOceanbaseViewTreeItem item, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBViewOpenEvent event = new ShellDBViewOpenEvent();
//        event.data(item);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 函数设计事件
//     *
//     * @param function 函数
//     * @param dbItem   数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 函数设计事件
//     *
//     * @param function 函数
//     * @param dbItem   数据库节点
//     */
//    public static void designFunction(OceanbaseFunction function, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBFunctionDesignEvent event = new ShellDBFunctionDesignEvent();
//        event.data(function);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 存储过程设计事件
//     *
//     * @param procedure 存储过程
//     * @param dbItem    数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 存储过程设计事件
//     *
//     * @param procedure 存储过程
//     * @param dbItem    数据库节点
//     */
//    public static void designProcedure(OceanbaseProcedure procedure, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBProcedureDesignEvent event = new ShellDBProcedureDesignEvent();
//        event.data(procedure);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 事件设计事件
//     *
//     * @param event  事件
//     * @param dbItem 数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 事件设计事件
//     *
//     * @param event  事件
//     * @param dbItem 数据库节点
//     */
//    public static void designEvent(OceanbaseEvent event, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBEventDesignEvent event1 = new ShellDBEventDesignEvent();
//        event1.data(event);
//        event1.setDbItem(dbItem);
//        EventUtil.post(event1);
//    }
//
//    /**
//     * 视图变更事件
//     *
//     * @param viewName 视图名称
//     * @param dbItem   数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 视图变更事件
//     *
//     * @param viewName 视图名称
//     * @param dbItem   数据库节点
//     */
//    public static void viewAlerted(String viewName, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBViewAlertedEvent event = new ShellDBViewAlertedEvent();
//        event.data(viewName);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 视图设计事件
//     *
//     * @param dbView 视图
//     * @param dbItem 数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 视图设计事件
//     *
//     * @param dbView 视图
//     * @param dbItem 数据库节点
//     */
//    public static void designView(OceanbaseView dbView, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBViewDesignEvent event = new ShellDBViewDesignEvent();
//        event.data(dbView);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 视图删除事件
//     *
//     * @param treeItem 视图节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 视图删除事件
//     *
//     * @param treeItem 视图节点
//     */
//    public static void dropView(ShellOceanbaseViewTreeItem treeItem) {
//        ShellDBViewDroppedEvent event = new ShellDBViewDroppedEvent();
//        event.data(treeItem);
//        EventUtil.postSync(event);
//    }
//
//    /**
//     * 函数删除事件
//     *
//     * @param treeItem 函数节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 函数删除事件
//     *
//     * @param treeItem 函数节点
//     */
//    public static void dropFunction(ShellOceanbaseFunctionTreeItem treeItem) {
//        ShellDBFunctionDroppedEvent event = new ShellDBFunctionDroppedEvent();
//        event.data(treeItem);
//        EventUtil.postSync(event);
//    }
//
//    /**
//     * 存储过程删除事件
//     *
//     * @param treeItem 存储过程节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 存储过程删除事件
//     *
//     * @param treeItem 存储过程节点
//     */
//    public static void dropProcedure(ShellOceanbaseProcedureTreeItem treeItem) {
//        ShellDBProcedureDroppedEvent event = new ShellDBProcedureDroppedEvent();
//        event.data(treeItem);
//        EventUtil.postSync(event);
//    }
//
//    /**
//     * 事件删除事件
//     *
//     * @param treeItem 事件节点
//     */
//    // 已由 db 层统一事件工具取代（父类统一调用），原文注释保留待清理。
//    /**
//     * 事件删除事件
//     *
//     * @param treeItem 事件节点
//     */
//    public static void dropEvent(ShellOceanbaseEventTreeItem treeItem) {
//        ShellDBEventDroppedEvent event = new ShellDBEventDroppedEvent();
//        event.data(treeItem);
//        EventUtil.postSync(event);
//    }
//
//    /**
//     * 表设计事件
//     *
//     * @param table  表
//     * @param dbItem 数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 表设计事件
//     *
//     * @param table  表
//     * @param dbItem 数据库节点
//     */
//    public static void designTable(OceanbaseTable table, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBTableDesignEvent event = new ShellDBTableDesignEvent();
//        event.data(table);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
//
//    //    public static void printSql(String sql, ShellConnect connect) {
//    //        ShellDBPrintSqlEvent event = new ShellDBPrintSqlEvent();
//    //        event.data(sql);
//    //        event.setConnect(connect);
//    //        EventUtil.post(event);
//    //    }
//
//    /**
//     * 终端打开事件
//     *
//     * @param dbItem 数据库节点
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 终端打开事件
//     *
//     * @param dbItem 数据库节点
//     */
//    public static void terminalOpen(ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellDBTerminalOpenEvent event = new ShellDBTerminalOpenEvent();
//        event.data(dbItem);
//        EventUtil.post(event);
//    }
//
//}
//
