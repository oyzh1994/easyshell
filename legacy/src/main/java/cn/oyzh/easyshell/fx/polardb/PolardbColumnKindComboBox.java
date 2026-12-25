//package cn.oyzh.easyshell.fx.polardb;
//
//import cn.oyzh.easyshell.polardb.object.PolardbColumn;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.i18n.I18nResourceBundle;
//import javafx.util.StringConverter;
//
///**
// * PolarDB 字段种类下拉框。
// */
//public class DBColumnKindComboBox extends FXComboBox<String> {
//
//    {
//        this.addItem(PolardbColumn.KIND_NORMAL);
//        this.addItem(PolardbColumn.KIND_GENERATED);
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
//                    case PolardbColumn.KIND_NORMAL ->
//                            I18nResourceBundle.i18nString("shell.sqlite.column.kind.normal");
//                    case PolardbColumn.KIND_GENERATED ->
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