//package cn.oyzh.easyshell.event.tidb.function;
//
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb函数已重命名事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbFunctionRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTidbDatabaseTreeItem dbItem;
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
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTidbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
