// 已由 cn.oyzh.easyshell.event.db 统一事件体系取代，原文注释保留待清理。
//package cn.oyzh.easyshell.event.h2.table;
//
//import cn.oyzh.easyshell.h2.ShellH2Client;
//import cn.oyzh.event.Event;
//
///**
// * H2 表结构变更事件。
// *
// * @since 2026-11-29
// */
//// 已由 db 层统一事件体系取代，原文注释保留待清理。
////public class ShellH2TableChangedEvent extends Event<String> {
//
////    private ShellH2Client client;
//
////    private String schema;
//
////    private String originalName;
//
////    /**
////     * 获取客户端
////     *
////     * @return 处理结果
////     */
////    public ShellH2Client client() {
////        return this.client;
////    }
//
////    /**
////     * 设置客户端
////     *
////     * @param client 客户端
////     */
////    public void setClient(ShellH2Client client) {
////        this.client = client;
////    }
//
////    /**
////     * 获取Schema
////     *
////     * @return 获取到的Schema
////     */
////    public String getSchema() {
////        return this.schema;
////    }
//
////    /**
////     * 设置Schema
////     *
////     * @param schema 参数
////     */
////    public void setSchema(String schema) {
////        this.schema = schema;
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
