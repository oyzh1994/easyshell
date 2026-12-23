//package cn.oyzh.easyshell.event.tidb.event;
//
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb事件已重命名事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbEventRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTidbDatabaseTreeItem dbItem;
//
//    /**
//     * 新事件名称
//     */
//    private String newEventName;
//
//    public String getNewEventName() {
//        return newEventName;
//    }
//
//    public void setNewEventName(String newEventName) {
//        this.newEventName = newEventName;
//    }
//
//    /**
//     * 获取事件名称
//     *
//     * @return 事件名称
//     */
//    public String eventName() {
//        return this.data();
//    }
//
//    /**
//     * 获取数据库名称
//     *
//     * @return 数据库名称
//     */
//    public String dbName() {
//        return this.dbItem.dbName();
//    }
//
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTidbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
