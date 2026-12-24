//package cn.oyzh.easyshell.event.tdsql.procedure;
//
//import cn.oyzh.easyshell.tdsql.object.TdsqlProcedure;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql存储过程设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlProcedureDesignEvent extends Event<TdsqlProcedure> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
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
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellTdsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
