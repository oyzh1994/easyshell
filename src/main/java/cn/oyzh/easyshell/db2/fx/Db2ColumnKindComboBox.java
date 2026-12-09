//package cn.oyzh.easyshell.db2.fx;
//
//import cn.oyzh.easyshell.db2.object.Db2Column;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.i18n.I18nResourceBundle;
//import javafx.util.StringConverter;
//
///**
// * Db2字段种类下拉框。
// */
//public class ShellDBColumnKindComboBox extends FXComboBox<String> {
//
//    {
//        this.addItem(Db2Column.KIND_NORMAL);
//        this.addItem(Db2Column.KIND_GENERATED);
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
//                    case Db2Column.KIND_NORMAL ->
//                            I18nResourceBundle.i18nString("shell.sqlite.column.kind.normal");
//                    case Db2Column.KIND_GENERATED ->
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