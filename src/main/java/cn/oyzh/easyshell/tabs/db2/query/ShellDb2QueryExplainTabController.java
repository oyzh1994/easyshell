//package cn.oyzh.easyshell.tabs.db2.query;
//
//import cn.oyzh.common.util.TextUtil;
//import cn.oyzh.easyshell.db2.object.Db2Column;
//import cn.oyzh.easyshell.query.db2.ShellDb2ExplainResult;
//import cn.oyzh.easyshell.db2.object.Db2Record;
//import cn.oyzh.easyshell.fx.db.record.ShellDBRecordColumn;
//import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
//import cn.oyzh.fx.db.ui.DBStatusColumn;
//import cn.oyzh.fx.db.util.DBUtil;
//import cn.oyzh.fx.plus.tabs.gui.RichTabController;
//import cn.oyzh.fx.plus.controls.table.FXTableColumn;
//import cn.oyzh.fx.plus.controls.text.FXText;
//import cn.oyzh.fx.plus.information.MessageBox;
//import cn.oyzh.easyshell.util.ShellI18nHelper;
//import javafx.fxml.FXML;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * Db2SQL解释结果标签页控制器，负责解释结果列、记录与SQL信息的初始化展示
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2QueryExplainTabController extends RichTabController {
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
//    private ShellDBRecordTableView<Db2Record> recordTable;
//
//    /**
//     * 执行结果
//     */
//    private ShellDb2ExplainResult result;
//
//    /**
//     * 执行初始化
//     *
//     * @param result 执行结果
//     */
//    public void init(ShellDb2ExplainResult result ) {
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
//    private void initColumns(List<Db2Column> columns) {
//        // 数据列集合
//        List<FXTableColumn<Db2Record, Object>> columnList = new ArrayList<>();
//        DBStatusColumn<Db2Record> statusColumn = new DBStatusColumn<>();
//        columnList.add(statusColumn);
//        for (Db2Column column : columns) {
//            ShellDBRecordColumn<Db2Record> tableColumn = new ShellDBRecordColumn<>(column);
//            tableColumn.setRealWidth(DBUtil.suitableColumnWidth(column));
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
//    private void initRecords(List<Db2Record> records) {
//        this.recordTable.setItem(records);
//    }
//}
//
