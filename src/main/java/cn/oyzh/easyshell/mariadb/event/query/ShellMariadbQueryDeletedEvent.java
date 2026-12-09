//package cn.oyzh.easyshell.mariadb.event.query;
//
//import cn.oyzh.easyshell.mariadb.trees.query.ShellMariadbQueryTreeItem;
//import cn.oyzh.event.Event;
//import cn.oyzh.event.EventFormatter;
//import cn.oyzh.easyshell.util.ShellI18nHelper;
//
///**
// * MariaDB查询已删除事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellMariadbQueryDeletedEvent extends Event<ShellMariadbQueryTreeItem> implements EventFormatter {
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
