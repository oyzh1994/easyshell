//package cn.oyzh.easyshell.fx.tidb.table;
//
//import cn.oyzh.easyshell.tidb.condition.TidbCondition;
//import cn.oyzh.easyshell.tidb.condition.TidbConditionUtil;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.fx.plus.converter.SimpleStringConverter;
//
///**
// * @author oyzh
// * @since 2024/06/26
// */
//public class ShellTidbConditionComboBox extends FXComboBox<TidbCondition> {
//
//    @Override
//    public void initNode() {
//        this.setConverter(new SimpleStringConverter<>() {
//            @Override
//            public String toString(TidbCondition o) {
//                if (o == null) {
//                    return "";
//                }
//                return o.getName();
//            }
//        });
//        this.addItem(TidbConditionUtil.conditions());
//        super.initNode();
//    }
//}
