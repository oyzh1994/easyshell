//package cn.oyzh.easyshell.fx.polardb;
//
//import cn.oyzh.easyshell.polardb.ShellPolardbClient;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * PolarDB字符集下拉框
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbCharsetComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化字符集列表
//     *
//     * @param client PolarDB客户端
//     */
//    public void init(ShellPolardbClient client) {
//        this.clearItems();
//        // 空数据
//        this.addItem("");
//        // 正常数据
//        for (String charset : client.charsets()) {
//            this.addItem(charset.toUpperCase());
//        }
//    }
//
//    @Override
//    public void select(String obj) {
//        if (obj != null) {
//            super.select(obj.toUpperCase());
//        } else {
//            super.clearSelection();
//        }
//    }
//}
//