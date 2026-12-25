//package cn.oyzh.easyshell.event.polardb.procedure;
//
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB存储过程已重命名事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbProcedureRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellPolardbDatabaseTreeItem dbItem;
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
//    public ShellPolardbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellPolardbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
