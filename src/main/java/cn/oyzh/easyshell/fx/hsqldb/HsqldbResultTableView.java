package cn.oyzh.easyshell.fx.hsqldb;

import cn.oyzh.easyshell.fx.db.record.ShellDBRecordColumn;
import cn.oyzh.fx.db.record.DBRecordTableRow;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbExecuteResult;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecord;
import cn.oyzh.fx.db.ui.DBStatusColumn;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.collections.FXCollections;
import javafx.scene.control.SelectionMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Hsqldb 查询结果表格。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbResultTableView extends FXTableView<HsqldbRecord> {

    /**
     * 当前字段列表
     */
    private List<HsqldbColumn> columns = List.of();

    /**
     * 设置查询结果。
     *
     * @param result 查询结果
     */
    public void setResult(ShellHsqldbExecuteResult result) {
        this.setResult(result == null ? List.of() : result.getColumns(),
                result == null ? List.of() : result.getRecords());
    }

    /**
     * 设置字段和记录。
     *
     * @param columns 字段列表
     * @param records 记录列表
     */
    public void setResult(List<HsqldbColumn> columns, List<HsqldbRecord> records) {
        this.columns = columns == null ? List.of() : columns;
        List<FXTableColumn<HsqldbRecord, Object>> columnList = new ArrayList<>();
        columnList.add(new DBStatusColumn<>());
        for (HsqldbColumn column : this.columns) {
            ShellDBRecordColumn<HsqldbRecord> tableColumn = new ShellDBRecordColumn<>(column);
            tableColumn.setPrefWidth(DBUtil.suitableColumnWidth(column));
            columnList.add(tableColumn);
        }
        this.getColumns().setAll(columnList);
        this.setItems(FXCollections.observableArrayList(records == null ? List.of() : records));
    }

    /**
     * 获取HsqldbColumns
     *
     * @return 获取到的HsqldbColumns
     */
    public List<HsqldbColumn> getHsqldbColumns() {
        return this.columns;
    }

    @Override
    public void initNode() {
        this.setSelectionMode(SelectionMode.MULTIPLE);
        this.setRowFactory(param -> new DBRecordTableRow<>());
        super.destroyItemsOnRemoved();
        super.initNode();
    }
}
