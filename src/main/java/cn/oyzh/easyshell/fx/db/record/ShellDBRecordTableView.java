package cn.oyzh.easyshell.fx.db.record;

import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.plus.controls.table.FXTableRow;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.scene.control.SelectionMode;

/**
 * 统一记录表格视图。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBRecordTableView extends FXTableView<DBRecord> {

    @Override
    public void initNode() {
        this.setSelectionMode(SelectionMode.MULTIPLE);
        this.setRowFactory(param -> new FXTableRow<DBRecord>());
        super.destroyItemsOnRemoved();
        super.initNode();
    }
}
