//package cn.oyzh.easyshell.postgresql.event.view;
//
//import cn.oyzh.easyshell.postgresql.trees.schema.ShellPostgresqlSchemaTreeItem;
//import cn.oyzh.easyshell.postgresql.trees.view.ShellPostgresqlViewTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PostgreSQL视图打开事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellPostgresqlViewOpenEvent extends Event<ShellPostgresqlViewTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellPostgresqlSchemaTreeItem dbItem;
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
//    public ShellPostgresqlSchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellPostgresqlSchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
