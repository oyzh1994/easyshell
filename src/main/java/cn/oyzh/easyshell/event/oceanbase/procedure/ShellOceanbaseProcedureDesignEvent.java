//package cn.oyzh.easyshell.event.oceanbase.procedure;
//
//import cn.oyzh.easyshell.oceanbase.object.OceanbaseProcedure;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase存储过程设计事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseProcedureDesignEvent extends Event<OceanbaseProcedure> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellOceanbaseDatabaseTreeItem dbItem;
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
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellOceanbaseDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
