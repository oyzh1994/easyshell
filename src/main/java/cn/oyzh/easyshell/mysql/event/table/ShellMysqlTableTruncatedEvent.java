//package cn.oyzh.easyshell.mysql.event.table;
//
//import cn.oyzh.easyshell.mysql.trees.database.ShellMysqlDatabaseTreeItem;
//import cn.oyzh.easyshell.mysql.trees.table.ShellMysqlTableTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * mysql表已截断事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellMysqlTableTruncatedEvent extends Event<ShellMysqlTableTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellMysqlDatabaseTreeItem dbItem;
//
//    /**
//     * 获取表名称
//     *
//     * @return 表名称
//     */
//    public String tableName() {
//        return this.data().tableName();
//    }
//
//    /**
//     * 获取数据库名称
//     *
//     * @return 数据库名称
//     */
//    public String dbName() {
//        return this.dbItem.dbName();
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
