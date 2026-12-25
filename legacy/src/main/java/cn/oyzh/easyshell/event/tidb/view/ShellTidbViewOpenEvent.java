//package cn.oyzh.easyshell.event.tidb.view;
//
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tidb.view.ShellTidbViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb视图打开事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbViewOpenEvent extends Event<ShellTidbViewTreeItem> {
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
//        return this.data().viewName();
//    }
//
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTidbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
