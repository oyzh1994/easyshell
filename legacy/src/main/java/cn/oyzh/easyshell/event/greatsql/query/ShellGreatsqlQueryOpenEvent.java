//package cn.oyzh.easyshell.event.greatsql.query;
//
//import cn.oyzh.easyshell.domain.ShellQuery;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.event.Event;
//
///**
// * greatsql查询打开事件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlQueryOpenEvent extends Event<ShellQuery> {
//
//    /**
//     * 数据库节点
//     */
//    private ShellGreatsqlDatabaseTreeItem dbItem;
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
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    public void setDbItem(ShellGreatsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//    }
//}
