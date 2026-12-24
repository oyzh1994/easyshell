//package cn.oyzh.easyshell.fx.oceanbase;
//
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * OceanBase安全类型下拉框
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseSecurityTypeComboBox extends FXComboBox<String> {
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