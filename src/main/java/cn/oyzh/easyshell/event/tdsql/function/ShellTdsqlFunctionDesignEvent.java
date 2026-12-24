//package cn.oyzh.easyshell.event.tdsql.function;
//
//import cn.oyzh.easyshell.tdsql.object.TdsqlFunction;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql函数设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlFunctionDesignEvent extends Event<TdsqlFunction> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTdsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//
//}
