//package cn.oyzh.easyshell.oracle.event.procedure;
//
//import cn.oyzh.easyshell.oracle.object.OracleProcedure;
//import cn.oyzh.easyshell.oracle.trees.schema.ShellOracleSchemaTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Oracle存储过程设计事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellOracleProcedureDesignEvent extends Event<OracleProcedure> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellOracleSchemaTreeItem dbItem;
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
//    public ShellOracleSchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellOracleSchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
