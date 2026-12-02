//package cn.oyzh.easyshell.event.db2.procedure;
//
//import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2存储过程设计事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2ProcedureDesignEvent extends Event<Db2Procedure> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellDb2SchemaTreeItem dbItem;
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
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellDb2SchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
