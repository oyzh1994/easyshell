//package cn.oyzh.easyshell.event.db2.query;
//
//import cn.oyzh.easyshell.trees.db2.query.ShellDb2QueryTreeItem;
//import cn.oyzh.event.Event;
//import cn.oyzh.event.EventFormatter;
//import cn.oyzh.easyshell.util.ShellI18nHelper;
//
///**
// * Db2查询已删除事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2QueryDeletedEvent extends Event<ShellDb2QueryTreeItem> implements EventFormatter {
//
//    /**
//     * 获取查询id
//     *
//     * @return 查询id
//     */
//    public String queryId() {
//        return this.data().value().getUid();
//    }
//
//    @Override
//    public String eventFormat() {
//return ShellI18nHelper.eventQueryDeleted(this.data().queryName());
//    }
//}
