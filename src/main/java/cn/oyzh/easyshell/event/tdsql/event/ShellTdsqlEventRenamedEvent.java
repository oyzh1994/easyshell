//package cn.oyzh.easyshell.event.tdsql.event;
//
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql事件已重命名事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlEventRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTdsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
