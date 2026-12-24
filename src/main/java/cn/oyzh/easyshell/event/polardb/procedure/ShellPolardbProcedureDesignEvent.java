//package cn.oyzh.easyshell.event.polardb.procedure;
//
//import cn.oyzh.easyshell.polardb.object.PolardbProcedure;
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB存储过程设计事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbProcedureDesignEvent extends Event<PolardbProcedure> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellPolardbDatabaseTreeItem dbItem;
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
//    public ShellPolardbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellPolardbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
