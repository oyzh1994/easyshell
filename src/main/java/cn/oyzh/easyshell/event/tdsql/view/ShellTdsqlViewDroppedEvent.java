//package cn.oyzh.easyshell.event.tdsql.view;
//
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tdsql.view.ShellTdsqlViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql视图已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlViewDroppedEvent extends Event<ShellTdsqlViewTreeItem>   {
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
