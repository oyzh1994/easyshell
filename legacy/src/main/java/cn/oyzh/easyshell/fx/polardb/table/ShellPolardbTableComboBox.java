//package cn.oyzh.easyshell.fx.polardb.table;
//
//import cn.oyzh.easyshell.polardb.ShellPolardbClient;
//import cn.oyzh.easyshell.polardb.object.PolardbTable;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * 数据表选择框
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbTableComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName 数据库名称
//     * @param client PolarDB客户端
//     */
//    public void init(String dbName, ShellPolardbClient client) {
//        this.init(dbName, null, client);
//    }
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName    数据库名称
//     * @param tableName 数据表名称
//     * @param client    PolarDB客户端
//     */
//    public void init(String dbName, String tableName, ShellPolardbClient client) {
//        List<PolardbTable> list = client.selectTables(dbName);
//        this.setItem(list.parallelStream().map(PolardbTable::getName).toList());
//        if (tableName != null) {
//            this.select(tableName);
//        } else {
//            this.clearChild();
//        }
//    }
//}
//