//package cn.oyzh.easyshell.event.tdsql.procedure;
//
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql存储过程已重命名事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlProcedureRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
//
//    /**
//     * 新存储过程名称
//     */
//    private String newProcedureName;
//
//    public String getNewProcedureName() {
//        return newProcedureName;
//    }
//
//    public void setNewProcedureName(String newProcedureName) {
//        this.newProcedureName = newProcedureName;
//    }
//
//    /**
//     * 获取存储过程名称
//     *
//     * @return 存储过程名称
//     */
//    public String procedureName() {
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTdsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
