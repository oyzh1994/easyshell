//package cn.oyzh.easyshell.event.polardb.event;
//
//import cn.oyzh.easyshell.polardb.object.PolardbEvent;
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * PolarDB事件设计事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbEventDesignEvent extends Event<PolardbEvent> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellPolardbDatabaseTreeItem dbItem;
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
//    public ShellPolardbDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellPolardbDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
