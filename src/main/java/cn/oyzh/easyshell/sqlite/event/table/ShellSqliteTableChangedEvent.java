// 已由 cn.oyzh.easyshell.event.db 统一事件体系取代，原文注释保留待清理。
//package cn.oyzh.easyshell.sqlite.event.table;
//
//import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
//import cn.oyzh.event.Event;
//
///**
// * SQLite 表结构变更事件。
// *
// * @since 2026-11-03
// */
//// 已由 db 层统一事件体系取代，原文注释保留待清理。
////public class ShellSqliteTableChangedEvent extends Event<String> {
//
////    private ShellSqliteClient client;
//
////    private String originalName;
//
////    /**
////     * 获取客户端
////     *
////     * @return 处理结果
////     */
////    public ShellSqliteClient client() {
////        return this.client;
////    }
//
////    /**
////     * 设置客户端
////     *
////     * @param client 客户端
////     */
////    public void setClient(ShellSqliteClient client) {
////        this.client = client;
////    }
//
////    /**
////     * 获取原始值名称
////     *
////     * @return 结果字符串
////     */
////    public String originalName() {
////        return this.originalName;
////    }
//
////    /**
////     * 设置原始值名称
////     *
////     * @param originalName 原始值名称
////     */
////    public void setOriginalName(String originalName) {
////        this.originalName = originalName;
////    }
//
////    /**
////     * 获取表名称
////     *
////     * @return 结果字符串
////     */
////    public String tableName() {
////        return this.data();
////    }
////}
//
