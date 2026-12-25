//package cn.oyzh.easyshell.event.greatsql.procedure;
//
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.greatsql.procedure.ShellGreatsqlProcedureTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql存储过程已删除事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlProcedureDroppedEvent extends Event<ShellGreatsqlProcedureTreeItem>   {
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
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
