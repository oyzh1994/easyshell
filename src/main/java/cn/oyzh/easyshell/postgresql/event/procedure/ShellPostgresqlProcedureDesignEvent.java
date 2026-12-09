//package cn.oyzh.easyshell.postgresql.event.procedure;
//
//import cn.oyzh.easyshell.postgresql.object.PostgresqlProcedure;
//import cn.oyzh.easyshell.postgresql.trees.schema.ShellPostgresqlSchemaTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PostgreSQL存储过程设计事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellPostgresqlProcedureDesignEvent extends Event<PostgresqlProcedure> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellPostgresqlSchemaTreeItem dbItem;
//
//    /**
//     * 获取存储过程名称
//     *
//     * @return 存储过程名称
//     */
//    public String procedureName() {
//        return this.data().getName();
//    }
//
//    public ShellPostgresqlSchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellPostgresqlSchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
