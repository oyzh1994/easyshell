//package cn.oyzh.easyshell.fx.tidb.table;
//
//import cn.oyzh.easyshell.tidb.ShellTidbClient;
//import cn.oyzh.easyshell.tidb.object.TidbTable;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * 数据表选择框
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbTableComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName 数据库名称
//     * @param client tidb客户端
//     */
//    public void init(String dbName, ShellTidbClient client) {
//        this.init(dbName, null, client);
//    }
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName    数据库名称
//     * @param tableName 数据表名称
//     * @param client    tidb客户端
//     */
//    public void init(String dbName, String tableName, ShellTidbClient client) {
//        List<TidbTable> list = client.selectTables(dbName);
//        this.setItem(list.parallelStream().map(TidbTable::getName).toList());
//        if (tableName != null) {
//            this.select(tableName);
//        } else {
//            this.clearChild();
//        }
//    }
//}
//