//package cn.oyzh.easyshell.event.tidb.query;
//
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tidb.query.ShellTidbQueryTreeItem;
//import cn.oyzh.event.Event;
//import cn.oyzh.event.EventFormatter;
//import cn.oyzh.easyshell.util.ShellI18nHelper;
//
///**
// * tidb查询已重命名事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbQueryRenamedEvent extends Event<ShellTidbQueryTreeItem> implements EventFormatter {
//
//    /**
//     * 查询名称
//     */
//    private String queryName;
//
//    public String getQueryName() {
//        return queryName;
//    }
//
//    public void setQueryName(String queryName) {
//        this.queryName = queryName;
//    }
//
//    public String newQueryName() {
//        return this.data().queryName();
//    }
//
//    public String queryId() {
//        return this.data().value().getUid();
//    }
//
//    /**
//     * 获取数据库名称
//     *
//     * @return 数据库名称
//     */
//    public String dbName() {
//        return this.data().dbName();
//    }
//
//    @Override
//    public String eventFormat() {
//return ShellI18nHelper.eventQueryRenamed(this.getQueryName(), this.newQueryName());
//    }
//}
