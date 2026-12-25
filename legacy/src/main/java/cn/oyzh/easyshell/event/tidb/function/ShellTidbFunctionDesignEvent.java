//package cn.oyzh.easyshell.event.tidb.function;
//
//import cn.oyzh.easyshell.tidb.object.TidbFunction;
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb函数设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbFunctionDesignEvent extends Event<TidbFunction> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTidbDatabaseTreeItem dbItem;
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
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTidbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//
//}
