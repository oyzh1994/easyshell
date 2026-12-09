// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.db2.data.ui;
//
//import cn.oyzh.easyshell.db2.data.dto.ShellDb2DataExportTable;
//import cn.oyzh.fx.plus.controls.table.FXTableView;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * Db2数据导出表表格视图
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2DataExportTableTableView extends FXTableView<ShellDb2DataExportTable> {
//
//    /**
//     * 获取选中的表
//     *
//     * @return 选中的表列表
//     */
//    public List<ShellDb2DataExportTable> getSelectedTables() {
//        List<ShellDb2DataExportTable> exportTables = new ArrayList<>();
//        for (ShellDb2DataExportTable item : this.getItems()) {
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
//        for (ShellDb2DataExportTable item : this.getItems()) {
//            if (item.isSelected()) {
//                return true;
//            }
//        }
//        return false;
//    }
//}
//