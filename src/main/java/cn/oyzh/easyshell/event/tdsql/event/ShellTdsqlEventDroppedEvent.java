//package cn.oyzh.easyshell.event.tdsql.event;
//
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tdsql.event.ShellTdsqlEventTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql事件已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlEventDroppedEvent extends Event<ShellTdsqlEventTreeItem>   {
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
