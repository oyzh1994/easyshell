//package cn.oyzh.easyshell.event.tidb.function;
//
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tidb.function.ShellTidbFunctionTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb函数已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbFunctionDroppedEvent extends Event<ShellTidbFunctionTreeItem>   {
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
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
