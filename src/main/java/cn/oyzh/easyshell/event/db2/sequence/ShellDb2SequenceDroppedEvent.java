//package cn.oyzh.easyshell.event.db2.sequence;
//
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.easyshell.trees.db2.sequence.ShellDb2SequenceTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2序列已删除事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2SequenceDroppedEvent extends Event<ShellDb2SequenceTreeItem>   {
//
//    /**
//     * 获取序列名称
//     *
//     * @return 序列名称
//     */
//    public String sequenceName() {
//        return this.data().sequenceName();
//    }
//
//    /**
//     * 获取数据库节点
//     *
//     * @return 数据库节点
//     */
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return this.data().dbItem();
//    }
//}
