// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.dameng.data.ui;
//
//import cn.oyzh.easyshell.dameng.data.dto.ShellDamengDataExportTable;
//import cn.oyzh.fx.plus.controls.table.FXTableView;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * Dameng数据导出表表格视图
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDamengDataExportTableTableView extends FXTableView<ShellDamengDataExportTable> {
//
//    /**
//     * 获取选中的表
//     *
//     * @return 选中的表列表
//     */
//    public List<ShellDamengDataExportTable> getSelectedTables() {
//        List<ShellDamengDataExportTable> exportTables = new ArrayList<>();
//        for (ShellDamengDataExportTable item : this.getItems()) {
//            if (item.isSelected()) {
//                exportTables.add(item);
//            }
//        }
//        return exportTables;
//    }
//
//    /**
//     * 是否有选中的表
//     *
//     * @return 结果
//     */
//    public boolean hasSelectedTable() {
//        for (ShellDamengDataExportTable item : this.getItems()) {
//            if (item.isSelected()) {
//                return true;
//            }
//        }
//        return false;
//    }
//}
//