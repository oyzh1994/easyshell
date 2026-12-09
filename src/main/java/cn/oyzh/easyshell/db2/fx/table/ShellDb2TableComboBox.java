//package cn.oyzh.easyshell.db2.fx.table;
//
//import cn.oyzh.easyshell.db2.ShellDb2Client;
//import cn.oyzh.easyshell.db2.object.Db2Table;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * Db2数据表下拉选择框
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2TableComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据表下拉选项
//     *
//     * @param schema 模式名
//     * @param client Db2客户端
//     */
//    public void init(String schema, ShellDb2Client client) {
//        this.init(schema, null, client);
//    }
//
//    /**
//     * 初始化数据表下拉选项并选中指定数据表
//     *
//     * @param schema    模式名
//     * @param tableName 数据表名
//     * @param client    Db2客户端
//     */
//    public void init(String schema, String tableName, ShellDb2Client client) {
//        List<Db2Table> list = client.selectTables(schema);
//        this.setItem(list.parallelStream().map(Db2Table::getName).toList());
//        if (tableName != null) {
//            this.select(tableName);
//        }
//    }
//}
//