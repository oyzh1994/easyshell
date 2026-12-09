//package cn.oyzh.easyshell.db2.event.view;
//
//import cn.oyzh.easyshell.db2.trees.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.easyshell.db2.trees.view.ShellDb2ViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2视图打开事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2ViewOpenEvent extends Event<ShellDb2ViewTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellDb2SchemaTreeItem dbItem;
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
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellDb2SchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
