//package cn.oyzh.easyshell.fx.tdsql.table;
//
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.tdsql.object.TdsqlColumn;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//import cn.oyzh.fx.plus.converter.SimpleStringConverter;
//
//import java.util.List;
//
///**
// * db字段类型选择框
// *
// * @author oyzh
// * @since 2024/01/16
// */
//public class ShellTdsqlColumnComboBox extends FXComboBox<TdsqlColumn> {
//
//    public ShellTdsqlColumnComboBox() {
//
//    }
//
//    public ShellTdsqlColumnComboBox(List<TdsqlColumn> columns) {
//        this.addItems(columns);
//    }
//
//    public void select(String colName) {
//        for (TdsqlColumn object : this.getItems()) {
//            if (StringUtil.equalsIgnoreCase(colName, object.getName())) {
//                this.select(object);
//                break;
//            }
//        }
//    }
//
//    public String getColumnName() {
//        return this.getSelectedItem().getName();
//    }
//
//    @Override
//    public void initNode() {
//        this.setConverter(new SimpleStringConverter<>() {
//            @Override
//            public String toString(TdsqlColumn o) {
//                if (o == null) {
//                    return "";
//                }
//                return o.getName();
//            }
//        });
//        super.initNode();
//    }
//}
