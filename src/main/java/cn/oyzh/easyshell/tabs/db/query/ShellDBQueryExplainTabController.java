package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordColumn;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordStatusColumn;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * 统一数据库SQL解释结果标签页控制器，负责解释结果列、记录与SQL信息的初始化展示。
 * <p>
 * 各数据库共用此控制器，结果读取基于 {@link DBQueryResult} 基类完成。
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ShellDBQueryExplainTabController extends RichTabController {

    /**
     * sql组件
     */
    @FXML
    private FXText sql;

    /**
     * 耗时组件
     */
    @FXML
    private FXText used;

    /**
     * 计数组件
     */
    @FXML
    private FXText count;

    /**
     * 数据表单组件
     */
    @FXML
    private ShellDBRecordTableView<DBRecord> recordTable;

    /**
     * 执行结果
     */
    private DBQueryResult result;

    /**
     * 执行初始化
     *
     * @param result 执行结果
     */
    public void init(DBQueryResult result) {
        this.result = result;
        this.initDataList();
    }

    /**
     * 初始化数据列表
     */
    private void initDataList() {
        try {
            // 初始化字段
            this.initColumns(this.result.columnList());
            // 初始化数据
            this.initRecords(this.result.getRecords());
            // 初始化sql信息
            this.sql.text(TextUtil.toSingleLine(this.result.getContent()));
            this.used.text(ShellI18nHelper.queryTime(this.result.getUsedMs()));
            this.count.text(ShellI18nHelper.queryTotal(this.result.getCount()));
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 初始化列
     *
     * @param columns 列数据
     */
    private void initColumns(List<? extends DBColumn> columns) {
        // 数据列集合
        List<FXTableColumn<DBRecord, Object>> columnList = new ArrayList<>();
        ShellDBRecordStatusColumn statusColumn = new ShellDBRecordStatusColumn();
        columnList.add(statusColumn);
        for (DBColumn column : columns) {
            ShellDBRecordColumn<DBRecord> tableColumn = new ShellDBRecordColumn<>(column);
            tableColumn.setRealWidth(DBUtil.suitableColumnWidth(column));
            columnList.add(tableColumn);
        }
        this.recordTable.setColumn(columnList);
    }

    /**
     * 初始化记录
     *
     * @param records 数据
     */
    private void initRecords(List<? extends DBRecord> records) {
        this.recordTable.setItem(records);
    }
}
