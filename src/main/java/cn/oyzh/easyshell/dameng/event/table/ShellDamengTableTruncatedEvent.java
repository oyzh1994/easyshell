//package cn.oyzh.easyshell.dameng.event.table;
//
//import cn.oyzh.easyshell.dameng.trees.schema.ShellDamengSchemaTreeItem;
//import cn.oyzh.easyshell.dameng.trees.table.ShellDamengTableTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * 达梦表已截断事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDamengTableTruncatedEvent extends Event<ShellDamengTableTreeItem> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellDamengSchemaTreeItem dbItem;
//
//    /**
//     * 获取表名称
//     *
//     * @return 表名称
//     */
//    public String tableName() {
//        return this.data().tableName();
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
//    public ShellDamengSchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellDamengSchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
