//package cn.oyzh.easyshell.event.oceanbase.event;
//
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.event.ShellOceanbaseEventTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase事件已删除事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseEventDroppedEvent extends Event<ShellOceanbaseEventTreeItem>   {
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
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
