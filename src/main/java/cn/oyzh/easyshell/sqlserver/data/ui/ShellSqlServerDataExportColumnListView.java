// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.sqlserver.data.ui;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.easyshell.sqlserver.data.dto.ShellSqlServerDataExportColumn;
//import cn.oyzh.fx.plus.controls.button.FXCheckBox;
//import cn.oyzh.fx.plus.controls.list.FXListView;
//import cn.oyzh.fx.plus.util.ListViewUtil;
//
//import java.util.List;
//
///**
// * SqlServer数据导出字段列表视图
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellSqlServerDataExportColumnListView extends FXListView<FXCheckBox> {
//
//    /**
//     * 初始化
//     *
//     * @param columns 字段列表
//     */
//    public void init(List<ShellSqlServerDataExportColumn> columns) {
//        this.clearItems();
//        if (CollectionUtil.isNotEmpty(columns)) {
//            for (ShellSqlServerDataExportColumn column : columns) {
//                FXCheckBox checkBox = new FXCheckBox();
//                checkBox.setSelected(column.isSelected());
//                checkBox.setText(column.getName());
//                checkBox.selectedChanged((observable, oldValue, newValue) -> column.setSelected(newValue));
//                ListViewUtil.selectRowOnMouseClicked(checkBox);
//                this.addItem(checkBox);
//            }
//        }
//    }
//}
//