// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.data.oracle.ui;
//
//import cn.oyzh.easyshell.data.oracle.dto.ShellOracleDataExportTable;
//import cn.oyzh.fx.plus.controls.table.FXTableView;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * Oracle数据导出表表格视图
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellOracleDataExportTableTableView extends FXTableView<ShellOracleDataExportTable> {
//
//    /**
//     * 获取选中的表
//     *
//     * @return 选中的表列表
//     */
//    public List<ShellOracleDataExportTable> getSelectedTables() {
//        List<ShellOracleDataExportTable> exportTables = new ArrayList<>();
//        for (ShellOracleDataExportTable item : this.getItems()) {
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
//        for (ShellOracleDataExportTable item : this.getItems()) {
//            if (item.isSelected()) {
//                return true;
//            }
//        }
//        return false;
//    }
//}
//