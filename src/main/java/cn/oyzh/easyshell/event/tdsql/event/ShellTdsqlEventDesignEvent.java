//package cn.oyzh.easyshell.event.tdsql.event;
//
//import cn.oyzh.easyshell.tdsql.object.TdsqlEvent;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql事件设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlEventDesignEvent extends Event<TdsqlEvent> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
//
//    /**
//     * 获取事件名称
//     *
//     * @return 事件名称
//     */
//    public String eventName() {
//        return this.data().getName();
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
