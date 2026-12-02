//package cn.oyzh.easyshell.event.mariadb.table;
//
//import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * MariaDB表已重命名事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellMariadbTableRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellMariadbDatabaseTreeItem dbItem;
//
//    /**
//     * 新表名称
//     */
//    private String newTableName;
//
//    public String getNewTableName() {
//        return newTableName;
//    }
//
//    public void setNewTableName(String newTableName) {
//        this.newTableName = newTableName;
//    }
//
//    /**
//     * 获取表名称
//     *
//     * @return 表名称
//     */
//    public String tableName() {
//        return this.data();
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
//    public ShellMariadbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellMariadbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
