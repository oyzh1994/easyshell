package cn.oyzh.easyshell.fx.derby;

import cn.oyzh.easyshell.fx.db.record.ShellDBRecordColumn;
import cn.oyzh.fx.db.record.DBRecordTableRow;
import cn.oyzh.easyshell.query.derby.ShellDerbyExecuteResult;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyRecord;
import cn.oyzh.fx.db.ui.DBStatusColumn;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.collections.FXCollections;
import javafx.scene.control.SelectionMode;

import java.util.ArrayList;
import java.util.List;

/**
 * Derby 查询结果表格。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class DerbyResultTableView extends FXTableView<DerbyRecord> {

    /**
     * 当前字段列表
     */
    private List<DerbyColumn> columns = List.of();

    /**
     * 设置查询结果。
     *
     * @param result 查询结果
     */
    public void setResult(ShellDerbyExecuteResult result) {
        this.setResult(result == null ? List.of() : result.getColumns(),
                result == null ? List.of() : result.getRecords());
    }

    /**
     * 设置字段和记录。
     *
     * @param columns 字段列表
     * @param records 记录列表
     */
    public void setResult(List<DerbyColumn> columns, List<DerbyRecord> records) {
        this.columns = columns == null ? List.of() : columns;
        List<FXTableColumn<DerbyRecord, Object>> columnList = new ArrayList<>();
        columnList.add(new DBStatusColumn<>());
        for (DerbyColumn column : this.columns) {
            ShellDBRecordColumn<DerbyRecord> tableColumn = new ShellDBRecordColumn<>(column);
            tableColumn.setPrefWidth(DBUtil.suitableColumnWidth(column));
            columnList.add(tableColumn);
        }
        this.getColumns().setAll(columnList);
        this.setItems(FXCollections.observableArrayList(records == null ? List.of() : records));
    }

    /**
     * 获取DerbyColumns
     *
     * @return 获取到的DerbyColumns
     */
    public List<DerbyColumn> getDerbyColumns() {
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
