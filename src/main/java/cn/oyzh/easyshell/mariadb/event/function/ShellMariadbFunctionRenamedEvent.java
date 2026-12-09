//package cn.oyzh.easyshell.mariadb.event.function;
//
//import cn.oyzh.easyshell.mariadb.trees.database.ShellMariadbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * MariaDB函数已重命名事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellMariadbFunctionRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellMariadbDatabaseTreeItem dbItem;
//
//    /**
//     * 新函数名称
//     */
//    private String newFunctionName;
//
//    public String getNewFunctionName() {
//        return newFunctionName;
//    }
//
//    public void setNewFunctionName(String newFunctionName) {
//        this.newFunctionName = newFunctionName;
//    }
//
//    /**
//     * 获取函数名称
//     *
//     * @return 函数名称
//     */
//    public String functionName() {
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
