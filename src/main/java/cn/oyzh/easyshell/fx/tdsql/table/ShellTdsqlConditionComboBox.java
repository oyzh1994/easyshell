//package cn.oyzh.easyshell.fx.tdsql.table;
//
//import cn.oyzh.easyshell.tdsql.condition.TdsqlCondition;
//import cn.oyzh.easyshell.tdsql.condition.TdsqlConditionUtil;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.fx.plus.converter.SimpleStringConverter;
//
///**
// * @author oyzh
// * @since 2024/06/26
// */
//public class ShellTdsqlConditionComboBox extends FXComboBox<TdsqlCondition> {
//
//    @Override
//    public void initNode() {
//        this.setConverter(new SimpleStringConverter<>() {
//            @Override
//            public String toString(TdsqlCondition o) {
//                if (o == null) {
//                    return "";
//                }
//                return o.getName();
//            }
//        });
//        this.addItem(TdsqlConditionUtil.conditions());
//        super.initNode();
//    }
//}
