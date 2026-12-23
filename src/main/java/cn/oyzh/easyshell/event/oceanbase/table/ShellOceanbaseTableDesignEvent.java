//package cn.oyzh.easyshell.event.oceanbase.table;
//
//import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase表设计事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseTableDesignEvent extends Event<OceanbaseTable> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellOceanbaseDatabaseTreeItem dbItem;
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
