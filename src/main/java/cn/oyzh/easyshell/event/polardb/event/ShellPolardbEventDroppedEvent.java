//package cn.oyzh.easyshell.event.polardb.event;
//
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.polardb.event.ShellPolardbEventTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB事件已删除事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbEventDroppedEvent extends Event<ShellPolardbEventTreeItem>   {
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
//    public ShellPolardbDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
