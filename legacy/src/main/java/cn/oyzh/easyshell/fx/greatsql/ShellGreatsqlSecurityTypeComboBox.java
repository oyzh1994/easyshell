//package cn.oyzh.easyshell.fx.greatsql;
//
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * GreatSQL安全类型下拉框
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlSecurityTypeComboBox extends FXComboBox<String> {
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