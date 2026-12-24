//package cn.oyzh.easyshell.event.tdsql.view;
//
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql视图已重命名事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlViewRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
//
//    /**
//     * 新视图名称
//     */
//    private String newViewName;
//
//    public String getNewViewName() {
//        return newViewName;
//    }
//
//    public void setNewViewName(String newViewName) {
//        this.newViewName = newViewName;
//    }
//
//    /**
//     * 获取视图名称
//     *
//     * @return 视图名称
//     */
//    public String viewName() {
//        return this.data();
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
//
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTdsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
