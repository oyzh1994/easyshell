//package cn.oyzh.easyshell.event.polardb.table;
//
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.polardb.table.ShellPolardbTableTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB表已截断事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbTableTruncatedEvent extends Event<ShellPolardbTableTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellPolardbDatabaseTreeItem dbItem;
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
//    public ShellPolardbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellPolardbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
