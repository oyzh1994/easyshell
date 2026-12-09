// 已由 cn.oyzh.easyshell.event.db.query 统一查询事件取代，原文注释保留待清理。
//package cn.oyzh.easyshell.sqlite.event.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
//import cn.oyzh.event.Event;
//
///**
// * SQLite 查询删除事件。
// *
// * @since 2026-11-03
// */
//public class ShellSqliteQueryDeletedEvent extends Event<ShellQuery> {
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
//
//    /**
//     * 查询标识
//     *
//     * @return 结果字符串
//     */
//    public String queryId() {
//        return this.data().getUid();
//    }
//}
//
