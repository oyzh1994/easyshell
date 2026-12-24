//package cn.oyzh.easyshell.event.tdsql.view;
//
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tdsql.view.ShellTdsqlViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql视图打开事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlViewOpenEvent extends Event<ShellTdsqlViewTreeItem> {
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
//        return this.data().viewName();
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
