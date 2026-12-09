//package cn.oyzh.easyshell.db2.event.table;
//
//import cn.oyzh.easyshell.db2.trees.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.easyshell.db2.trees.table.ShellDb2TableTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2表已重命名事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2TableRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellDb2SchemaTreeItem dbItem;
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
//     * 获取模式名称
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        return this.dbItem.schema();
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
