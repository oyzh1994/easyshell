//package cn.oyzh.easyshell.tabs.polardb.query;
//
//import cn.oyzh.common.util.TextUtil;
//import cn.oyzh.easyshell.fx.db.record.ShellDBRecordColumn;
//import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
//import cn.oyzh.easyshell.polardb.object.PolardbColumn;
//import cn.oyzh.easyshell.polardb.object.PolardbRecord;
//import cn.oyzh.easyshell.query.polardb.ShellPolardbExplainResult;
//import cn.oyzh.fx.db.ui.DBStatusColumn;
//import cn.oyzh.fx.db.util.DBUtil;
//import cn.oyzh.fx.plus.tabs.gui.RichTabController;
//import cn.oyzh.fx.plus.controls.table.FXTableColumn;
//import cn.oyzh.fx.plus.controls.text.FXText;
//import cn.oyzh.fx.plus.information.MessageBox;
//import cn.oyzh.easyshell.util.ShellI18nHelper;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.fxml.FXML;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * PolarDB 查询执行计划标签页控制器
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbQueryExplainTabController extends RichTabController {
//
//    /**
//     * sql组件
//     */
//    @FXML
//    private FXText sql;
//
//    /**
//     * 耗时组件
//     */
//    @FXML
//    private FXText used;
//
//    /**
//     * 计数组件
//     */
//    @FXML
//    private FXText count;
//
//    /**
//     * 数据表单组件
//     */
//    @FXML
//    private ShellDBRecordTableView<PolardbRecord> recordTable;
//
//    /**
//     * 执行结果
//     */
//    private ShellPolardbExplainResult result;
//
//    /**
//     * 执行初始化
//     *
//     * @param result 执行结果
//     */
//    public void init(ShellPolardbExplainResult result) {
//        this.result = result;
//        this.initDataList();
//    }
//
//    /**
//     * 初始化数据列表
//     */
//    private void initDataList() {
//        try {
//            // 初始化字段
//            this.initColumns(this.result.columnList());
//            // 初始化数据
//            this.initRecords(this.result.getRecords());
//            // 初始化sql信息
//            this.sql.text(TextUtil.toSingleLine(this.result.getContent()));
//            this.used.text(ShellI18nHelper.queryTime(this.result.getUsedMs()));
//            this.count.text(ShellI18nHelper.queryTotal(this.result.getCount()));
//        } catch (Exception ex) {
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }
//
//    /**
//     * 初始化列
//     *
//     * @param columns 列数据
//     */
//    private void initColumns(List<PolardbColumn> columns) {
//        // 数据列集合
//        List<FXTableColumn<PolardbRecord, Object>> columnList = new ArrayList<>();
//        DBStatusColumn<PolardbRecord> statusColumn = new DBStatusColumn<>();
//        columnList.add(statusColumn);
//        for (PolardbColumn column : columns) {
//            ShellDBRecordColumn<PolardbRecord> tableColumn = new ShellDBRecordColumn<>(column);
//            tableColumn.setPrefWidth(DBUtil.suitableColumnWidth(column));
//            columnList.add(tableColumn);
//        }
//        this.recordTable.getColumns().setAll(columnList);
//    }
//
//    /**
//     * 初始化记录
//     *
//     * @param records 数据
//     */
//    private void initRecords(List<PolardbRecord> records) {
//        this.recordTable.setItem(records);
//    }
//}
//
