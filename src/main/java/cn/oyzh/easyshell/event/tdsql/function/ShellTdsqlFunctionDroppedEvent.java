//package cn.oyzh.easyshell.event.tdsql.function;
//
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tdsql.function.ShellTdsqlFunctionTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql函数已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlFunctionDroppedEvent extends Event<ShellTdsqlFunctionTreeItem>   {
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
