//package cn.oyzh.easyshell.db2.fx.table;
//
//import cn.oyzh.easyshell.db2.ShellDb2Client;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * Db2表空间下拉选择框
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2TableSpaceComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化表空间下拉选项
//     *
//     * @param client Db2客户端
//     */
//    public void init(ShellDb2Client client) {
//        this.clearItems();
//        for (String tableSpace : client.tableSpaces()) {
//            this.addItem(tableSpace);
//        }
//    }
//}
//