// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.sqlite.data.ui;
//
//import cn.oyzh.easyshell.sqlite.data.dto.SQLiteDataExportTable;
//import cn.oyzh.fx.plus.controls.table.FXTableView;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * SQLite 数据导出表选择表格。
// *
// * @since 2026-11-02
// */
//public class SQLiteDataExportTableTableView extends FXTableView<SQLiteDataExportTable> {
//
//    public List<SQLiteDataExportTable> getSelectedTables() {
//        List<SQLiteDataExportTable> tables = new ArrayList<>();
//        for (SQLiteDataExportTable table : this.getItems()) {
//            if (table.isSelected()) {
//                tables.add(table);
//            }
//        }
//        return tables;
//    }
//
//    public boolean hasSelectedTable() {
//        return !this.getSelectedTables().isEmpty();
//    }
//}
//