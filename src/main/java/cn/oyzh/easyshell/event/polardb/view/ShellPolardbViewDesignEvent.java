//package cn.oyzh.easyshell.event.polardb.view;
//
//import cn.oyzh.easyshell.polardb.object.PolardbView;
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB视图设计事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbViewDesignEvent extends Event<PolardbView> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellPolardbDatabaseTreeItem dbItem;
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
//    public ShellPolardbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellPolardbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//
//}
