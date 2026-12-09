//package cn.oyzh.easyshell.mysql.event.event;
//
//import cn.oyzh.easyshell.mysql.object.MysqlEvent;
//import cn.oyzh.easyshell.mysql.trees.database.ShellMysqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * mysql事件设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellMysqlEventDesignEvent extends Event<MysqlEvent> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellMysqlDatabaseTreeItem dbItem;
//
//    /**
//     * 获取事件名称
//     *
//     * @return 事件名称
//     */
//    public String eventName() {
//        return this.data().getName();
//    }
//
//    public ShellMysqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellMysqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
