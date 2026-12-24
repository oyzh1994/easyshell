//package cn.oyzh.easyshell.fx.tdsql;
//
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * TDSQL安全类型下拉框
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlSecurityTypeComboBox extends FXComboBox<String> {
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