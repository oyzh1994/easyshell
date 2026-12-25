//package cn.oyzh.easyshell.event.tidb.procedure;
//
//import cn.oyzh.easyshell.tidb.object.TidbProcedure;
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb存储过程设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbProcedureDesignEvent extends Event<TidbProcedure> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTidbDatabaseTreeItem dbItem;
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
//    public ShellTidbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTidbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
