//package cn.oyzh.easyshell.event.tdsql.procedure;
//
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tdsql.procedure.ShellTdsqlProcedureTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql存储过程已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlProcedureDroppedEvent extends Event<ShellTdsqlProcedureTreeItem>   {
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
