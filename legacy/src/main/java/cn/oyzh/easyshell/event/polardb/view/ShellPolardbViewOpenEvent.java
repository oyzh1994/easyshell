//package cn.oyzh.easyshell.event.polardb.view;
//
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.polardb.view.ShellPolardbViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB视图打开事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbViewOpenEvent extends Event<ShellPolardbViewTreeItem> {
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
//        return this.data().viewName();
//    }
//
//    public ShellPolardbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellPolardbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
