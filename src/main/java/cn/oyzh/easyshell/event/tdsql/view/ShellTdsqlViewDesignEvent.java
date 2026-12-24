//package cn.oyzh.easyshell.event.tdsql.view;
//
//import cn.oyzh.easyshell.tdsql.object.TdsqlView;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql视图设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlViewDesignEvent extends Event<TdsqlView> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTdsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//
//}
