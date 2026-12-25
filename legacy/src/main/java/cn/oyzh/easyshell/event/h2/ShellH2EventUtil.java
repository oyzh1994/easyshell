// 已由 cn.oyzh.easyshell.event.db 统一事件体系取代，原文注释保留待清理。
//package cn.oyzh.easyshell.event.h2;
//
//import cn.oyzh.easyshell.h2.ShellH2Client;
//import cn.oyzh.event.EventUtil;
//
///**
// * H2 事件工具。
// *
// * @since 2026-11-29
// */
// 已由 db 层统一事件体系取代，原文注释保留待清理。
//public final class ShellH2EventUtil {
//
//    /**
//     * 构造ShellH2EventUtil实例
//     */
//    private ShellH2EventUtil() {
//    }
//
//    /**
//     * 执行表Open处理
//     *
//     * @param client 客户端
//     * @param tableName 表名称
//     */
//    public static void tableOpen(ShellH2Client client, String tableName) {
//        tableOpen(client, client.schema(), tableName);
//    }
//
//    /**
//     * 执行表Open处理
//     *
//     * @param client 客户端
//     * @param schema 参数
//     * @param tableName 表名称
//     */
//    public static void tableOpen(ShellH2Client client, String schema, String tableName) {
//        ShellH2TableOpenEvent event = new ShellH2TableOpenEvent();
//        event.setClient(client);
//        event.setSchema(schema);
//        event.data(tableName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 执行design表处理
//     *
//     * @param client 客户端
//     * @param tableName 表名称
//     */
//    public static void designTable(ShellH2Client client, String tableName) {
//        designTable(client, client.schema(), tableName);
//    }
//
//    /**
//     * 执行design表处理
//     *
//     * @param client 客户端
//     * @param schema 参数
//     * @param tableName 表名称
//     */
//    public static void designTable(ShellH2Client client, String schema, String tableName) {
//        ShellH2TableDesignEvent event = new ShellH2TableDesignEvent();
//        event.setClient(client);
//        event.setSchema(schema);
//        event.data(tableName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 执行表Changed处理
//     *
//     * @param client 客户端
//     * @param originalName 原始值名称
//     * @param tableName 表名称
//     */
//    public static void tableChanged(ShellH2Client client, String originalName, String tableName) {
//        tableChanged(client, client.schema(), originalName, tableName);
//    }
//
//    /**
//     * 执行表Changed处理
//     *
//     * @param client 客户端
//     * @param schema 参数
//     * @param originalName 原始值名称
//     * @param tableName 表名称
//     */
//    public static void tableChanged(ShellH2Client client, String schema,
//                                    String originalName, String tableName) {
//        ShellH2TableChangedEvent event = new ShellH2TableChangedEvent();
//        event.setClient(client);
//        event.setSchema(schema);
//        event.setOriginalName(originalName);
//        event.data(tableName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 执行视图Open处理
//     *
//     * @param client 客户端
//     * @param viewName 视图名称
//     */
//    public static void viewOpen(ShellH2Client client, String viewName) {
//        viewOpen(client, client.schema(), viewName);
//    }
//
//    /**
//     * 执行视图Open处理
//     *
//     * @param client 客户端
//     * @param schema 参数
//     * @param viewName 视图名称
//     */
//    public static void viewOpen(ShellH2Client client, String schema, String viewName) {
//        ShellH2ViewOpenEvent event = new ShellH2ViewOpenEvent();
//        event.setClient(client);
//        event.setSchema(schema);
//        event.data(viewName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 执行design视图处理
//     *
//     * @param client 客户端
//     * @param viewName 视图名称
//     */
//    public static void designView(ShellH2Client client, String viewName) {
//        designView(client, client.schema(), viewName);
//    }
//
//    /**
//     * 执行design视图处理
//     *
//     * @param client 客户端
//     * @param schema 参数
//     * @param viewName 视图名称
//     */
//    public static void designView(ShellH2Client client, String schema, String viewName) {
//        ShellH2ViewDesignEvent event = new ShellH2ViewDesignEvent();
//        event.setClient(client);
//        event.setSchema(schema);
//        event.data(viewName);
//        EventUtil.post(event);
//    }
//
//    /**
//     * 执行视图Changed处理
//     *
//     * @param client 客户端
//     * @param originalName 原始值名称
//     * @param viewName 视图名称
//     */
//    public static void viewChanged(ShellH2Client client, String originalName, String viewName) {
//        viewChanged(client, client.schema(), originalName, viewName);
//    }
//
//    /**
//     * 执行视图Changed处理
//     *
//     * @param client 客户端
//     * @param schema 参数
//     * @param originalName 原始值名称
//     * @param viewName 视图名称
//     */
//    public static void viewChanged(ShellH2Client client, String schema,
//                                   String originalName, String viewName) {
//        ShellH2ViewChangedEvent event = new ShellH2ViewChangedEvent();
//        event.setClient(client);
//        event.setSchema(schema);
//        event.setOriginalName(originalName);
//        event.data(viewName);
//        EventUtil.post(event);
//    }
//
////    public static void queryOpen(ShellH2Client client, ShellQuery query) {
////        ShellH2QueryOpenEvent event = new ShellH2QueryOpenEvent();
////        event.setClient(client);
////        event.data(query == null ? new ShellQuery() : query);
////        EventUtil.post(event);
////    }
////
////    public static void queryChanged(ShellH2Client client, ShellQuery query) {
////        ShellH2QueryChangedEvent event = new ShellH2QueryChangedEvent();
////        event.setClient(client);
////        event.data(query);
////        EventUtil.post(event);
////    }
////
////    public static void queryDeleted(ShellH2Client client, ShellQuery query) {
////        ShellH2QueryDeletedEvent event = new ShellH2QueryDeletedEvent();
////        event.setClient(client);
////        event.data(query);
////        EventUtil.post(event);
////    }
////
////    public static void queryRenamed(ShellH2Client client, ShellQuery query, String oldName) {
////        ShellH2QueryRenamedEvent event = new ShellH2QueryRenamedEvent();
////        event.setClient(client);
////        event.setOldName(oldName);
////        event.data(query);
////        EventUtil.post(event);
////    }
//
//    /**
//     * 执行终端Open处理
//     *
//     * @param client 客户端
//     */
//    public static void terminalOpen(ShellH2Client client) {
//        terminalOpen(client, client.schema());
//    }
//
//    /**
//     * 执行终端Open处理
//     *
//     * @param client 客户端
//     * @param schema 参数
//     */
//    public static void terminalOpen(ShellH2Client client, String schema) {
//        ShellH2TerminalOpenEvent event = new ShellH2TerminalOpenEvent();
//        event.data(client);
//        event.setSchema(schema);
//        EventUtil.post(event);
//    }
//}
//
