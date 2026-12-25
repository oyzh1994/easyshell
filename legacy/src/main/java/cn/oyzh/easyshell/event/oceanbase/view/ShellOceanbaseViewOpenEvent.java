//package cn.oyzh.easyshell.event.oceanbase.view;
//
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.view.ShellOceanbaseViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase视图打开事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseViewOpenEvent extends Event<ShellOceanbaseViewTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellOceanbaseDatabaseTreeItem dbItem;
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
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellOceanbaseDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
