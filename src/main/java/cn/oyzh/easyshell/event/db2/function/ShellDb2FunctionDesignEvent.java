//package cn.oyzh.easyshell.event.db2.function;
//
//import cn.oyzh.easyshell.db2.function.Db2Function;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * Db2函数设计事件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2FunctionDesignEvent extends Event<Db2Function> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellDb2SchemaTreeItem dbItem;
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
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellDb2SchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//
//}
