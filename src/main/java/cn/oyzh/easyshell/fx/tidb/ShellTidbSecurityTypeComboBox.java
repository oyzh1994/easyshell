//package cn.oyzh.easyshell.fx.tidb;
//
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * TiDB安全类型下拉框
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbSecurityTypeComboBox extends FXComboBox<String> {
//
//    {
//        this.addItem("DEFINER");
//        this.addItem("INVOKER");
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