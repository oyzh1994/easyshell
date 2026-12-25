//package cn.oyzh.easyshell.event.tidb.procedure;
//
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tidb.procedure.ShellTidbProcedureTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb存储过程已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbProcedureDroppedEvent extends Event<ShellTidbProcedureTreeItem>   {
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
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
