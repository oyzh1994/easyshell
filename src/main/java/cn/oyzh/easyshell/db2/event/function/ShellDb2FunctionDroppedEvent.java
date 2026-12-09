//package cn.oyzh.easyshell.db2.event.function;
//
//import cn.oyzh.easyshell.db2.trees.function.ShellDb2FunctionTreeItem;
//import cn.oyzh.easyshell.db2.trees.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2函数已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2FunctionDroppedEvent extends Event<ShellDb2FunctionTreeItem>   {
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
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
