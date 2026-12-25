//package cn.oyzh.easyshell.event.greatsql.view;
//
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql视图已重命名事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlViewRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellGreatsqlDatabaseTreeItem dbItem;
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
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellGreatsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
