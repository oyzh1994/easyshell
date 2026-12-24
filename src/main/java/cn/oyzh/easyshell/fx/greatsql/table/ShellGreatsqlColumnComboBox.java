//package cn.oyzh.easyshell.fx.greatsql.table;
//
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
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
//public class ShellGreatsqlColumnComboBox extends FXComboBox<GreatsqlColumn> {
//
//    public ShellGreatsqlColumnComboBox() {
//
//    }
//
//    public ShellGreatsqlColumnComboBox(List<GreatsqlColumn> columns) {
//        this.addItems(columns);
//    }
//
//    public void select(String colName) {
//        for (GreatsqlColumn object : this.getItems()) {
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
//            public String toString(GreatsqlColumn o) {
//                if (o == null) {
//                    return "";
//                }
//                return o.getName();
//            }
//        });
//        super.initNode();
//    }
//}
