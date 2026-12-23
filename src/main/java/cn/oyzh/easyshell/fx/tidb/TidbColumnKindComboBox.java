//package cn.oyzh.easyshell.fx.tidb;
//
//import cn.oyzh.easyshell.tidb.object.TidbColumn;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.i18n.I18nResourceBundle;
//import javafx.util.StringConverter;
//
///**
// * TiDB 字段种类下拉框。
// */
//public class DBColumnKindComboBox extends FXComboBox<String> {
//
//    {
//        this.addItem(TidbColumn.KIND_NORMAL);
//        this.addItem(TidbColumn.KIND_GENERATED);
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
//                    case TidbColumn.KIND_NORMAL ->
//                            I18nResourceBundle.i18nString("shell.sqlite.column.kind.normal");
//                    case TidbColumn.KIND_GENERATED ->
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