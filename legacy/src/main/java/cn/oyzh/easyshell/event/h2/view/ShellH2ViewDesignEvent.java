// 已由 cn.oyzh.easyshell.event.db 统一事件体系取代，原文注释保留待清理。
//package cn.oyzh.easyshell.event.h2.view;
//
//import cn.oyzh.easyshell.h2.ShellH2Client;
//import cn.oyzh.event.Event;
//
///**
// * H2 视图设计器打开事件。
// *
// * @since 2026-11-29
// */
//// 已由 db 层统一事件体系取代，原文注释保留待清理。
////public class ShellH2ViewDesignEvent extends Event<String> {
//
////    private ShellH2Client client;
//
////    private String schema;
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
////     * 获取视图名称
////     *
////     * @return 结果字符串
////     */
////    public String viewName() {
////        return this.data();
////    }
////}
//
