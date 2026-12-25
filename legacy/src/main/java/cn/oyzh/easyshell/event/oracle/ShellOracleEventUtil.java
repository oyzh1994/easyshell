// 已由 cn.oyzh.easyshell.event.db 统一事件体系取代，原文注释保留待清理。
//package cn.oyzh.easyshell.event.oracle;
//
//import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaClosedEvent;
//import cn.oyzh.easyshell.event.db.schema.ShellDBSchemaDroppedEvent;
//
///**
// * Oracle数据库事件工具类，用于发布Oracle相关事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellOracleEventUtil {
//    /**
//     * 私有构造，禁止实例化
//     */
//    private ShellOracleEventUtil() {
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
//    public static void tableOpen(ShellOracleTableTreeItem item, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void tableAlerted(String tableName, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void tableRenamed(String tableName, String newTableName, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void viewRenamed(String viewName, String newViewName, ShellOracleSchemaTreeItem dbItem) {
//        ShellDBViewRenamedEvent event = new ShellDBViewRenamedEvent();
//        event.setDbItem(dbItem);
//        event.data(viewName);
//        event.setNewViewName(newViewName);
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
//    public static void functionRenamed(String functionName, String newFunctionName, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void procedureRenamed(String procedureName, String newProcedureName, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void tableCleared(ShellOracleTableTreeItem tableItem, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void tableTruncated(ShellOracleTableTreeItem tableItem, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void tableDropped(ShellOracleTableTreeItem tableItem, ShellOracleSchemaTreeItem dbItem) {
//        ShellDBTableDroppedEvent event = new ShellDBTableDroppedEvent();
//        event.setDbItem(dbItem);
//        event.data(tableItem);
//        EventUtil.post(event);
//    }
//
//    // 旧实现：与 ShellDBSchemaEventUtil/ShellDBDatabaseEventUtil 的通用实现完全一致，已统一到 trees/db/scope 两个基类的默认回调，原文注释保留待清理
//    /**
//     * 模式关闭事件
//     *
//     * @param dbItem 数据库节点
//     */
//    public static void schemaClosed(ShellOracleSchemaTreeItem dbItem) {
//        ShellDBSchemaClosedEvent event = new ShellDBSchemaClosedEvent();
//        event.data(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 模式新增事件
//     *
//     * @param connectItem 连接节点
//     * @param schema      模式
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 模式新增事件
//     *
//     * @param connectItem 连接节点
//     * @param schema      模式
//     */
//    public static void schemaAdded(ShellOracleRootTreeItem connectItem, OracleSchema schema) {
//        ShellDBSchemaAddedEvent event = new ShellDBSchemaAddedEvent();
//        event.data(schema);
//        event.setConnectItem(connectItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 模式更新事件
//     *
//     * @param connectItem 连接节点
//     * @param schema      模式
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 模式更新事件
//     *
//     * @param connectItem 连接节点
//     * @param schema      模式
//     */
//    public static void schemaUpdated(ShellOracleRootTreeItem connectItem, OracleSchema schema) {
//        ShellDBSchemaUpdatedEvent event = new ShellDBSchemaUpdatedEvent();
//        event.data(schema);
//        event.setConnectItem(connectItem);
//        EventUtil.post(event);
//    }
//
//    // 旧实现：与 ShellDBSchemaEventUtil/ShellDBDatabaseEventUtil 的通用实现完全一致，已统一到 trees/db/scope 两个基类的默认回调，原文注释保留待清理
//    /**
//     * 模式删除事件
//     *
//     * @param dbItem 数据库节点
//     */
//    public static void schemaDropped(ShellOracleSchemaTreeItem dbItem) {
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
//    public static void queryAdd(ShellOracleSchemaTreeItem item) {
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
//    public static void queryDeleted(ShellOracleQueryTreeItem item) {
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
//    public static void queryOpen(ShellQuery query, ShellOracleSchemaTreeItem item) {
//        ShellDBQueryOpenEvent event = new ShellDBQueryOpenEvent();
//        event.data(query);
//        event.setDbItem(item);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 查询重命名事件
//     *
//     * @param item    查询阶段
//     * @param queryName 查询名称
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 查询重命名事件
//     *
//     * @param item    查询阶段
//     * @param queryName 查询名称
//     */
//    public static void queryRenamed(ShellOracleQueryTreeItem item, String queryName) {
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
//    public static void viewOpen(ShellOracleViewTreeItem item, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void designFunction(OracleFunction function, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void designProcedure(OracleProcedure procedure, ShellOracleSchemaTreeItem dbItem) {
//        ShellDBProcedureDesignEvent event = new ShellDBProcedureDesignEvent();
//        event.data(procedure);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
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
//    public static void viewAlerted(String viewName, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void designView(OracleView dbView, ShellOracleSchemaTreeItem dbItem) {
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
//    public static void dropView(ShellOracleViewTreeItem treeItem) {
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
//    public static void dropFunction(ShellOracleFunctionTreeItem treeItem) {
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
//    public static void dropProcedure(ShellOracleProcedureTreeItem treeItem) {
//        ShellDBProcedureDroppedEvent event = new ShellDBProcedureDroppedEvent();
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
//    public static void designTable(OracleTable table, ShellOracleSchemaTreeItem dbItem) {
//        ShellDBTableDesignEvent event = new ShellDBTableDesignEvent();
//        event.data(table);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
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
//    public static void terminalOpen(ShellOracleSchemaTreeItem dbItem) {
//        ShellDBTerminalOpenEvent event = new ShellDBTerminalOpenEvent();
//        event.data(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 执行designSequence处理
//     *
//     * @param sequence 参数
//     * @param dbItem 数据库Item
//     */
//    // 已由 db 层统一事件工具取代（父类/调用方统一调用），原文注释保留待清理。
//    /**
//     * 执行designSequence处理
//     *
//     * @param sequence 参数
//     * @param dbItem 数据库Item
//     */
//    public static void designSequence(OracleSequence sequence, ShellOracleSchemaTreeItem dbItem) {
//        ShellDBSequenceDesignEvent event = new ShellDBSequenceDesignEvent();
//        event.data(sequence);
//        event.setDbItem(dbItem);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 执行dropSequence处理
//     *
//     * @param treeItem 树Item
//     */
//    // 已由 ShellDBSequenceEventUtil（父类统一调用）取代，原文注释保留待清理。
//    /**
//     * 执行dropSequence处理
//     *
//     * @param treeItem 树Item
//     */
//    public static void dropSequence(ShellOracleSequenceTreeItem treeItem) {
//        ShellDBSequenceDroppedEvent event = new ShellDBSequenceDroppedEvent();
//        event.data(treeItem);
//        EventUtil.postSync(event);
//    }
//
//    /**
//     * 执行sequenceRenamed处理
//     *
//     * @param oldSequenceName 旧Sequence名称
//     * @param newSequenceName newSequence名称
//     * @param dbItem 数据库Item
//     */
//    // 已由 ShellDBSequenceEventUtil（父类统一调用）取代，原文注释保留待清理。
//    /**
//     * 执行sequenceRenamed处理
//     *
//     * @param oldSequenceName 旧Sequence名称
//     * @param newSequenceName newSequence名称
//     * @param dbItem 数据库Item
//     */
//    public static void sequenceRenamed(String oldSequenceName, String newSequenceName, ShellOracleSchemaTreeItem dbItem) {
//        ShellDBSequenceRenamedEvent event = new ShellDBSequenceRenamedEvent();
//        event.setDbItem(dbItem);
//        event.data(oldSequenceName);
//        event.setNewSequenceName(newSequenceName);
//        EventUtil.post(event);
//    }
//}
//
