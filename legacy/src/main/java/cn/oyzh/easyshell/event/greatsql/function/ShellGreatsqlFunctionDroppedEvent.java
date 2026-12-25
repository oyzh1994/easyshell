//package cn.oyzh.easyshell.event.greatsql.function;
//
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.greatsql.function.ShellGreatsqlFunctionTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql函数已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlFunctionDroppedEvent extends Event<ShellGreatsqlFunctionTreeItem>   {
//
//    /**
//     * 获取函数名称
//     *
//     * @return 函数名称
//     */
//    public String functionName() {
//        return this.data().functionName();
//    }
//
//    /**
//     * 获取数据库节点
//     *
//     * @return 数据库节点
//     */
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
