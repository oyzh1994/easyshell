//package cn.oyzh.easyshell.event.oceanbase.view;
//
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.view.ShellOceanbaseViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase视图已删除事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseViewDroppedEvent extends Event<ShellOceanbaseViewTreeItem>   {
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
//    /**
//     * 获取数据库节点
//     *
//     * @return 数据库节点
//     */
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
