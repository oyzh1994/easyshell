//package cn.oyzh.easyshell.fx.oceanbase.table;
//
//import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
//import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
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
//public class ShellOceanbaseTableComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName 数据库名称
//     * @param client OceanBase客户端
//     */
//    public void init(String dbName, ShellOceanbaseClient client) {
//        this.init(dbName, null, client);
//    }
//
//    /**
//     * 初始化数据表选择框
//     *
//     * @param dbName    数据库名称
//     * @param tableName 数据表名称
//     * @param client    OceanBase客户端
//     */
//    public void init(String dbName, String tableName, ShellOceanbaseClient client) {
//        List<OceanbaseTable> list = client.selectTables(dbName);
//        this.setItem(list.parallelStream().map(OceanbaseTable::getName).toList());
//        if (tableName != null) {
//            this.select(tableName);
//        } else {
//            this.clearChild();
//        }
//    }
//}
//