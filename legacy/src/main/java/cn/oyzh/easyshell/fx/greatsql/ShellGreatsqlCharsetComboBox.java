//package cn.oyzh.easyshell.fx.greatsql;
//
//import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * GreatSQL字符集下拉框
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlCharsetComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化字符集列表
//     *
//     * @param client GreatSQL客户端
//     */
//    public void init(ShellGreatsqlClient client) {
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