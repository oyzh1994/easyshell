//package cn.oyzh.easyshell.event.db2.procedure;
//
//import cn.oyzh.easyshell.trees.db2.function.ShellDb2FunctionTreeItem;
//import cn.oyzh.easyshell.trees.db2.procedure.ShellDb2ProcedureTreeItem;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2存储过程已删除事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2ProcedureDroppedEvent extends Event<ShellDb2ProcedureTreeItem>   {
//
//    /**
//     * 获取存储过程名称
//     *
//     * @return 存储过程名称
//     */
//    public String procedureName() {
//        return this.data().procedureName();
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
