//package cn.oyzh.easyshell.event.oceanbase.table;
//
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.table.ShellOceanbaseTableTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase表已截断事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseTableTruncatedEvent extends Event<ShellOceanbaseTableTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellOceanbaseDatabaseTreeItem dbItem;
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
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellOceanbaseDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
