//package cn.oyzh.easyshell.data.db2.ui;
//
//import cn.oyzh.easyshell.data.db2.dto.ShellDb2DataExportTable;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.fx.plus.converter.SimpleStringConverter;
//
///**
// * @author oyzh
// * @since 2024/8/27
// */
//public class ShellDb2DataExportTableComboBox extends FXComboBox<ShellDb2DataExportTable> {
//
//    @Override
//   public void initNode(){
//        this.setConverter(new SimpleStringConverter<>() {
//            @Override
//            public String toString(ShellDb2DataExportTable object) {
//                if (object != null) {
//                    return object.getName();
//                }
//                return null;
//            }
//        });
//        super.initNode();
//    }
//}
