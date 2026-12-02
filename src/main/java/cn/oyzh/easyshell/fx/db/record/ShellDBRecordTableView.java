package cn.oyzh.easyshell.fx.db.record;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.ui.DBStatusColumn;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.controls.table.FXTableRow;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.scene.control.SelectionMode;

import java.util.ArrayList;
import java.util.List;

/**
 * 统一记录表格视图。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBRecordTableView<R extends DBRecord> extends FXTableView<R> {

    /**
     * 设置记录列
     *
     * @param columns 字段列表
     */
    public void setRecordColumns(List<? extends DBColumn> columns) {
        List<FXTableColumn<R, Object>> columnList = new ArrayList<>();
        columnList.add((FXTableColumn<R, Object>) (FXTableColumn) new DBStatusColumn<>());
        for (DBColumn column : columns) {
            ShellDBRecordColumn<R> tableColumn = new ShellDBRecordColumn<>(column);
            tableColumn.setPrefWidth(DBUtil.suitableColumnWidth(column));
            columnList.add(tableColumn);
        }
        this.setColumn(columnList);
    }

    /**
     * 是否存在记录属性
     *
     * @param recordProperty 记录属性
     * @return 结果
     */
    public boolean hasProperty(DBRecordProperty recordProperty) {
        if (recordProperty != null) {
            for (R record : this.getItems()) {
                if (record.hasProperty(recordProperty)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 是否存在记录
     *
     * @param record 记录
     * @return 结果
     */
    public boolean hasRecord(R record) {
        if (record != null) {
            return this.getItems().contains(record);
        }
        return false;
    }

    @Override
    public void initNode() {
        this.setSelectionMode(SelectionMode.MULTIPLE);
        this.setRowFactory(param -> new ShellDBRecordTableRow<>());
        super.destroyItemsOnRemoved();
        super.initNode();
    }
}
