//package cn.oyzh.easyshell.event.greatsql.procedure;
//
//import cn.oyzh.easyshell.greatsql.object.GreatsqlProcedure;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql存储过程设计事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlProcedureDesignEvent extends Event<GreatsqlProcedure> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellGreatsqlDatabaseTreeItem dbItem;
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
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellGreatsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
