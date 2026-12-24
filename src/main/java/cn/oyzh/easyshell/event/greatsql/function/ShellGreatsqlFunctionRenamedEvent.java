//package cn.oyzh.easyshell.event.greatsql.function;
//
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql函数已重命名事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlFunctionRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellGreatsqlDatabaseTreeItem dbItem;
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
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellGreatsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
