//package cn.oyzh.easyshell.fx.greatsql.table;
//
//import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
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
//public class ShellGreatsqlTableComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName 数据库名称
//     * @param client greatsql客户端
//     */
//    public void init(String dbName, ShellGreatsqlClient client) {
//        this.init(dbName, null, client);
//    }
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName    数据库名称
//     * @param tableName 数据表名称
//     * @param client    greatsql客户端
//     */
//    public void init(String dbName, String tableName, ShellGreatsqlClient client) {
//        List<GreatsqlTable> list = client.selectTables(dbName);
//        this.setItem(list.parallelStream().map(GreatsqlTable::getName).toList());
//        if (tableName != null) {
//            this.select(tableName);
//        } else {
//            this.clearChild();
//        }
//    }
//}
//