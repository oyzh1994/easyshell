//package cn.oyzh.easyshell.event.polardb.function;
//
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.polardb.function.ShellPolardbFunctionTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB函数已删除事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbFunctionDroppedEvent extends Event<ShellPolardbFunctionTreeItem>   {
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
//    public ShellPolardbDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
