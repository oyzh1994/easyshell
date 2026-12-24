//package cn.oyzh.easyshell.fx.oceanbase;
//
//import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.i18n.I18nResourceBundle;
//import javafx.util.StringConverter;
//
///**
// * OceanBase 字段种类下拉框。
// */
//public class DBColumnKindComboBox extends FXComboBox<String> {
//
//    {
//        this.addItem(OceanbaseColumn.KIND_NORMAL);
//        this.addItem(OceanbaseColumn.KIND_GENERATED);
//    }
//
//    @Override
//    public void initNode() {
//        this.setConverter(new StringConverter<>() {
//            @Override
//            public String toString(String value) {
//                if (value == null) {
//                    return "";
//                }
//                return switch (value) {
//                    case OceanbaseColumn.KIND_NORMAL ->
//                            I18nResourceBundle.i18nString("shell.sqlite.column.kind.normal");
//                    case OceanbaseColumn.KIND_GENERATED ->
//                            I18nResourceBundle.i18nString("shell.sqlite.column.kind.generated");
//                    default -> value;
//                };
//            }
//
//            @Override
//            public String fromString(String value) {
//                return value;
//            }
//        });
//        super.initNode();
//    }
//}
//