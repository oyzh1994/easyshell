//package cn.oyzh.easyshell.fx.sqlserver.view;
//import java.util.Locale;
//
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * SqlServer视图检查选项下拉框
// * <p>
// * 对应CREATE VIEW语句中的WITH [ CASCADED | LOCAL ] CHECK OPTION，NONE表示不添加该子句。
// *
// * @author oyzh
// * @since 2024/08/07
// */
//public class SqlServerViewCheckOptionComboBox extends FXComboBox<String> {
//
//    {
//        this.addItem("NONE");
//        this.addItem("CASCADED");
//        this.addItem("LOCAL");
//    }
//
//    @Override
//    public void select(String obj) {
//        if (obj != null) {
//            super.select(obj.toUpperCase(Locale.ROOT));
//        } else {
//            super.clearSelection();
//        }
//    }
//}
