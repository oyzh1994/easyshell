//package cn.oyzh.easyshell.event.polardb.view;
//
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.polardb.view.ShellPolardbViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB视图已删除事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbViewDroppedEvent extends Event<ShellPolardbViewTreeItem>   {
//
//    /**
//     * 获取视图名称
//     *
//     * @return 视图名称
//     */
//    public String viewName() {
//        return this.data().viewName();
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
