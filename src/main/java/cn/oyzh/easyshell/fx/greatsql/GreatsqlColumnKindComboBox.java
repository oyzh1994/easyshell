//package cn.oyzh.easyshell.fx.greatsql;
//
//import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.i18n.I18nResourceBundle;
//import javafx.util.StringConverter;
//
///**
// * GreatSQL 字段种类下拉框。
// */
//public class DBColumnKindComboBox extends FXComboBox<String> {
//
//    {
//        this.addItem(GreatsqlColumn.KIND_NORMAL);
//        this.addItem(GreatsqlColumn.KIND_GENERATED);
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
//                    case GreatsqlColumn.KIND_NORMAL ->
//                            I18nResourceBundle.i18nString("shell.sqlite.column.kind.normal");
//                    case GreatsqlColumn.KIND_GENERATED ->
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