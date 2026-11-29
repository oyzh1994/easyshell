//package cn.oyzh.easyshell.data.db2.ui;
//
//import cn.oyzh.easyshell.data.db2.dto.ShellDb2DataImportFile;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.fx.plus.converter.SimpleStringConverter;
//
///**
// * @author oyzh
// * @since 2024/8/27
// */
//public class ShellDataImportTableComboBox extends FXComboBox<ShellDb2DataImportFile> {
//
//    {
//        this.setConverter(new SimpleStringConverter<>() {
//            @Override
//            public String toString(ShellDb2DataImportFile object) {
//                if (object != null) {
//                    return object.getTableName();
//                }
//                return null;
//            }
//        });
//    }
//
//    public String getSelectedTableName() {
//        return this.getSelectedItem().getTableName();
//    }
//}
