//package cn.oyzh.easyshell.event.greatsql.event;
//
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.greatsql.event.ShellGreatsqlEventTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql事件已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlEventDroppedEvent extends Event<ShellGreatsqlEventTreeItem>   {
//
//    /**
//     * 获取事件名称
//     *
//     * @return 事件名称
//     */
//    public String eventName() {
//        return this.data().eventName();
//    }
//
//    /**
//     * 获取数据库节点
//     *
//     * @return 数据库节点
//     */
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
