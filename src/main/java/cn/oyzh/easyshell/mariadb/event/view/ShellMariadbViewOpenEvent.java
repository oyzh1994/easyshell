//package cn.oyzh.easyshell.mariadb.event.view;
//
//import cn.oyzh.easyshell.mariadb.trees.database.ShellMariadbDatabaseTreeItem;
//import cn.oyzh.easyshell.mariadb.trees.view.ShellMariadbViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * MariaDB视图打开事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellMariadbViewOpenEvent extends Event<ShellMariadbViewTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellMariadbDatabaseTreeItem dbItem;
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
//    public ShellMariadbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellMariadbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
