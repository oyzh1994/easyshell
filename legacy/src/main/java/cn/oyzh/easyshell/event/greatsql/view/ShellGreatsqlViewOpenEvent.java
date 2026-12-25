//package cn.oyzh.easyshell.event.greatsql.view;
//
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.greatsql.view.ShellGreatsqlViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql视图打开事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlViewOpenEvent extends Event<ShellGreatsqlViewTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellGreatsqlDatabaseTreeItem dbItem;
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
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellGreatsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
