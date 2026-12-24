//package cn.oyzh.easyshell.event.greatsql.function;
//
//import cn.oyzh.easyshell.greatsql.object.GreatsqlFunction;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql函数设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlFunctionDesignEvent extends Event<GreatsqlFunction> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellGreatsqlDatabaseTreeItem dbItem;
//
//    /**
//     * 获取函数名称
//     *
//     * @return 函数名称
//     */
//    public String functionName() {
//        return this.data().getName();
//    }
//
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellGreatsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//
//}
