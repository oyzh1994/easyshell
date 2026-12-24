//package cn.oyzh.easyshell.event.polardb.procedure;
//
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.polardb.procedure.ShellPolardbProcedureTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB存储过程已删除事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbProcedureDroppedEvent extends Event<ShellPolardbProcedureTreeItem>   {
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
//    public ShellPolardbDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
