//package cn.oyzh.easyshell.event.tidb.view;
//
//import cn.oyzh.easyshell.tidb.object.TidbView;
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb视图设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbViewDesignEvent extends Event<TidbView> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTidbDatabaseTreeItem dbItem;
//
//    /**
//     * 获取视图名称
//     *
//     * @return 视图名称
//     */
//    public String viewName() {
//        return this.data().getName();
//    }
//
//    /**
//     * 获取数据库名称
//     *
//     * @return 数据库名称
//     */
//    public String dbName() {
//        return this.dbItem.dbName();
//    }
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTidbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//
//}
