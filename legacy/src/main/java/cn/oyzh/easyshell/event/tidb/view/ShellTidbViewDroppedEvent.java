//package cn.oyzh.easyshell.event.tidb.view;
//
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tidb.view.ShellTidbViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb视图已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbViewDroppedEvent extends Event<ShellTidbViewTreeItem>   {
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
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
