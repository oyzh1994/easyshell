//package cn.oyzh.easyshell.fx.polardb;
//
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * PolarDB安全类型下拉框
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbSecurityTypeComboBox extends FXComboBox<String> {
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