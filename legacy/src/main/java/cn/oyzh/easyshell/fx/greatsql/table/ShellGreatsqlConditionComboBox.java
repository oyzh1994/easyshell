//package cn.oyzh.easyshell.fx.greatsql.table;
//
//import cn.oyzh.easyshell.greatsql.condition.GreatsqlCondition;
//import cn.oyzh.easyshell.greatsql.condition.GreatsqlConditionUtil;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.fx.plus.converter.SimpleStringConverter;
//
///**
// * @author oyzh
// * @since 2024/06/26
// */
//public class ShellGreatsqlConditionComboBox extends FXComboBox<GreatsqlCondition> {
//
//    @Override
//    public void initNode() {
//        this.setConverter(new SimpleStringConverter<>() {
//            @Override
//            public String toString(GreatsqlCondition o) {
//                if (o == null) {
//                    return "";
//                }
//                return o.getName();
//            }
//        });
//        this.addItem(GreatsqlConditionUtil.conditions());
//        super.initNode();
//    }
//}
