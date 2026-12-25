//package cn.oyzh.easyshell.event.oceanbase.procedure;
//
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.procedure.ShellOceanbaseProcedureTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase存储过程已删除事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseProcedureDroppedEvent extends Event<ShellOceanbaseProcedureTreeItem>   {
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
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
