//package cn.oyzh.easyshell.mysql.event.table;
//
//import cn.oyzh.easyshell.mysql.object.MysqlTable;
//import cn.oyzh.easyshell.mysql.trees.database.ShellMysqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * mysql表设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellMysqlTableDesignEvent extends Event<MysqlTable> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellMysqlDatabaseTreeItem dbItem;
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
//
//    /**
//     * 获取表名称
//     *
//     * @return 表名称
//     */
//    public String tableName() {
//        return this.data().getName();
//    }
//}
