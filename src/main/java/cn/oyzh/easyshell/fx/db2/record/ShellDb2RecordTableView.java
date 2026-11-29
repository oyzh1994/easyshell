package cn.oyzh.easyshell.fx.db2.record;

import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.db2.record.Db2RecordProperty;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.scene.control.SelectionMode;

/**
 * Db2记录表格视图
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2RecordTableView extends FXTableView<Db2Record> {

    {
        this.setRowFactory(param -> new ShellDb2RecordTableRow());
    }

    /**
     * 是否存在记录属性
     *
     * @param recordProperty 记录属性
     * @return 结果
     */
    public boolean hasProperty(Db2RecordProperty recordProperty) {
        if (recordProperty != null) {
            for (Db2Record record : this.getItems()) {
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
    public boolean hasRecord(Db2Record record) {
        if (record != null) {
            return this.getItems().contains(record);
        }
        return false;
    }

    @Override
    public void initNode() {
        this.setSelectionMode(SelectionMode.MULTIPLE);
        this.setRowFactory(param -> new ShellDb2RecordTableRow());
        // 监听移除
        super.destroyItemsOnRemoved();
        //        super.fakerMultipleSelection();
        super.initNode();
    }
}
