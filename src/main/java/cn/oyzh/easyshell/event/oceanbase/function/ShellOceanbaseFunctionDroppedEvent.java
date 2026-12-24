//package cn.oyzh.easyshell.event.oceanbase.function;
//
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.function.ShellOceanbaseFunctionTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase函数已删除事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseFunctionDroppedEvent extends Event<ShellOceanbaseFunctionTreeItem>   {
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
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
