//package cn.oyzh.easyshell.event.polardb.function;
//
//import cn.oyzh.easyshell.polardb.object.PolardbFunction;
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB函数设计事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbFunctionDesignEvent extends Event<PolardbFunction> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellPolardbDatabaseTreeItem dbItem;
//
//    /**
//     * 获取函数名称
//     *
//     * @return 函数名称
//     */
//    public String functionName() {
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
//
//}
