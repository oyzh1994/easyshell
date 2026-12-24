//package cn.oyzh.easyshell.event.tdsql.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * tdsql查询打开事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlQueryOpenEvent extends Event<ShellQuery> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
//
//    /**
//     * 获取查询id
//     *
//     * @return 查询id
//     */
//    public String queryId() {
//        return this.data().getUid();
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
