//package cn.oyzh.easyshell.db2.event.sequence;
//
//import cn.oyzh.easyshell.db2.trees.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2序列已重命名事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2SequenceRenamedEvent extends Event<String> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellDb2SchemaTreeItem dbItem;
//
//    /**
//     * 新序列名称
//     */
//    private String newSequenceName;
//
//    public String getNewSequenceName() {
//        return newSequenceName;
//    }
//
//    public void setNewSequenceName(String newSequenceName) {
//        this.newSequenceName = newSequenceName;
//    }
//
//    /**
//     * 获取序列名称
//     *
//     * @return 序列名称
//     */
//    public String sequenceName() {
//        return this.data();
//    }
//
//    /**
//     * 获取模式名称
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        return this.dbItem.schema();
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
