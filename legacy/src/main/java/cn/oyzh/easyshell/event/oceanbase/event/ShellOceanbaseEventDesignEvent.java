//package cn.oyzh.easyshell.event.oceanbase.event;
//
//import cn.oyzh.easyshell.oceanbase.object.OceanbaseEvent;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * OceanBase事件设计事件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseEventDesignEvent extends Event<OceanbaseEvent> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellOceanbaseDatabaseTreeItem dbItem;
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
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellOceanbaseDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
