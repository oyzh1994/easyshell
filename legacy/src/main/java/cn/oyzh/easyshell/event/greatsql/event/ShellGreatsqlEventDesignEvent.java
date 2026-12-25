//package cn.oyzh.easyshell.event.greatsql.event;
//
//import cn.oyzh.easyshell.greatsql.object.GreatsqlEvent;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql事件设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlEventDesignEvent extends Event<GreatsqlEvent> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellGreatsqlDatabaseTreeItem dbItem;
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
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellGreatsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
