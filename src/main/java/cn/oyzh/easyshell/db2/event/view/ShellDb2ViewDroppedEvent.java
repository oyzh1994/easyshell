//package cn.oyzh.easyshell.db2.event.view;
//
//import cn.oyzh.easyshell.db2.trees.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.easyshell.db2.trees.view.ShellDb2ViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2视图已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2ViewDroppedEvent extends Event<ShellDb2ViewTreeItem>   {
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
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
