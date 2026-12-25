//package cn.oyzh.easyshell.event.mariadb.procedure;
//
//import cn.oyzh.easyshell.trees.mariadb.database.ShellMariadbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * MariaDB存储过程已重命名事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellMariadbProcedureRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellMariadbDatabaseTreeItem dbItem;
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
//    public ShellMariadbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellMariadbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
