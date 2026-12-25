// 已由 cn.oyzh.easyshell.event.db.query 统一查询事件取代，原文注释保留待清理。
//package cn.oyzh.easyshell.event.sqlite.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
//import cn.oyzh.event.Event;
//
///**
// * SQLite 查询保存事件。
// *
// * @since 2026-11-03
// */
//public class ShellSqliteQueryChangedEvent extends Event<ShellQuery> {
//
//    private ShellSqliteClient client;
//
//    /**
//     * 获取客户端
//     *
//     * @return 处理结果
//     */
//    public ShellSqliteClient client() {
//        return this.client;
//    }
//
//    /**
//     * 设置客户端
//     *
//     * @param client 客户端
//     */
//    public void setClient(ShellSqliteClient client) {
//        this.client = client;
//    }
//}
//
