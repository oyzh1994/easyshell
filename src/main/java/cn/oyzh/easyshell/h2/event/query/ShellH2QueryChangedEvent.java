// 已由 cn.oyzh.easyshell.event.db.query 统一查询事件取代，原文注释保留待清理。
//package cn.oyzh.easyshell.h2.event.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.h2.ShellH2Client;
//import cn.oyzh.event.Event;
//
///**
// * H2 查询保存事件。
// *
// * @since 2026-11-29
// */
//public class ShellH2QueryChangedEvent extends Event<ShellQuery> {
//
//    private ShellH2Client client;
//
//    /**
//     * 获取客户端
//     *
//     * @return 处理结果
//     */
//    public ShellH2Client client() {
//        return this.client;
//    }
//
//    /**
//     * 设置客户端
//     *
//     * @param client 客户端
//     */
//    public void setClient(ShellH2Client client) {
//        this.client = client;
//    }
//}
//
