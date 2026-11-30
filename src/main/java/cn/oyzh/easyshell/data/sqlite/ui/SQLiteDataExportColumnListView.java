// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.data.sqlite.ui;
//
//import cn.oyzh.easyshell.data.sqlite.dto.SQLiteDataExportColumn;
//import cn.oyzh.fx.plus.controls.button.FXCheckBox;
//import cn.oyzh.fx.plus.controls.list.FXListView;
//import cn.oyzh.fx.plus.util.ListViewUtil;
//
//import java.util.List;
//
///**
// * SQLite 数据导出字段选择列表。
// *
// * @since 2026-11-02
// */
//public class SQLiteDataExportColumnListView extends FXListView<FXCheckBox> {
//
//    public void init(List<SQLiteDataExportColumn> columns) {
//        this.clearItems();
//        if (columns != null) {
//            for (SQLiteDataExportColumn column : columns) {
//                FXCheckBox checkBox = new FXCheckBox();
//                checkBox.setSelected(column.isSelected());
//                checkBox.setText(column.getName());
//                checkBox.selectedChanged((observable, oldValue, newValue) ->
//                        column.setSelected(Boolean.TRUE.equals(newValue)));
//                ListViewUtil.selectRowOnMouseClicked(checkBox);
//                this.addItem(checkBox);
//            }
//        }
//    }
//}
//