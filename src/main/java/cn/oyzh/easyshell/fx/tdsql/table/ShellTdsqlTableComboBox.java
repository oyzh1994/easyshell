//package cn.oyzh.easyshell.fx.tdsql.table;
//
//import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
//import cn.oyzh.easyshell.tdsql.object.TdsqlTable;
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
//public class ShellTdsqlTableComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName 数据库名称
//     * @param client tdsql客户端
//     */
//    public void init(String dbName, ShellTdsqlClient client) {
//        this.init(dbName, null, client);
//    }
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName    数据库名称
//     * @param tableName 数据表名称
//     * @param client    tdsql客户端
//     */
//    public void init(String dbName, String tableName, ShellTdsqlClient client) {
//        List<TdsqlTable> list = client.selectTables(dbName);
//        this.setItem(list.parallelStream().map(TdsqlTable::getName).toList());
//        if (tableName != null) {
//            this.select(tableName);
//        } else {
//            this.clearChild();
//        }
//    }
//}
//