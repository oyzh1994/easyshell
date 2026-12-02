//package cn.oyzh.easyshell.event.db2.sequence;
//
//import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2序列设计事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2SequenceDesignEvent extends Event<Db2Sequence> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellDb2SchemaTreeItem dbItem;
//
//    /**
//     * 获取序列名称
//     *
//     * @return 序列名称
//     */
//    public String sequenceName() {
//        return this.data().getName();
//    }
//
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellDb2SchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
