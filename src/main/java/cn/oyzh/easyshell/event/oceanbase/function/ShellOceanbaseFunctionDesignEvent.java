//package cn.oyzh.easyshell.event.oceanbase.function;
//
//import cn.oyzh.easyshell.oceanbase.object.OceanbaseFunction;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase函数设计事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseFunctionDesignEvent extends Event<OceanbaseFunction> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellOceanbaseDatabaseTreeItem dbItem;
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
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellOceanbaseDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//
//}
