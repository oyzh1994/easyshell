//package cn.oyzh.easyshell.postgresql.event.procedure;
//
//import cn.oyzh.easyshell.postgresql.trees.function.ShellPostgresqlFunctionTreeItem;
//import cn.oyzh.easyshell.postgresql.trees.procedure.ShellPostgresqlProcedureTreeItem;
//import cn.oyzh.easyshell.postgresql.trees.schema.ShellPostgresqlSchemaTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PostgreSQL存储过程已删除事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellPostgresqlProcedureDroppedEvent extends Event<ShellPostgresqlProcedureTreeItem>   {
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
//    public ShellPostgresqlSchemaTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
