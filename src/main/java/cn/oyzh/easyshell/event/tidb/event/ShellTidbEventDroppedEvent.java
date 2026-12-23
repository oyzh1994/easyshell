//package cn.oyzh.easyshell.event.tidb.event;
//
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tidb.event.ShellTidbEventTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb事件已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbEventDroppedEvent extends Event<ShellTidbEventTreeItem>   {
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
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
