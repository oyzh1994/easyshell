//package cn.oyzh.easyshell.event.tdsql.table;
//
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tdsql.table.ShellTdsqlTableTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql表已截断事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlTableTruncatedEvent extends Event<ShellTdsqlTableTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTdsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
