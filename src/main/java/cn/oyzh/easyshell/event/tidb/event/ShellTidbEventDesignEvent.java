//package cn.oyzh.easyshell.event.tidb.event;
//
//import cn.oyzh.easyshell.tidb.object.TidbEvent;
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tidb事件设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbEventDesignEvent extends Event<TidbEvent> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTidbDatabaseTreeItem dbItem;
//
//    /**
//     * 获取事件名称
//     *
//     * @return 事件名称
//     */
//    public String eventName() {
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
