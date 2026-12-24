//package cn.oyzh.easyshell.event.greatsql.view;
//
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.greatsql.view.ShellGreatsqlViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql视图已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlViewDroppedEvent extends Event<ShellGreatsqlViewTreeItem>   {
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
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
