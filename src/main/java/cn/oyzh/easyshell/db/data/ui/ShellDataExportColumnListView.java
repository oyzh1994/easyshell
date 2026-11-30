package cn.oyzh.easyshell.db.data.ui;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.list.FXListView;
import cn.oyzh.fx.plus.util.ListViewUtil;

import java.util.List;

/**
 * 数据导出字段列表视图
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDataExportColumnListView extends FXListView<FXCheckBox> {

    /**
     * 初始化
     *
     * @param table 导出对象
     */
    public void init(ShellDataExportTable table) {
        this.clearItems();
        if (table == null || CollectionUtil.isEmpty(table.getColumns())) {
            return;
        }
        List<DBColumn> columns = table.getColumns();
        List<Boolean> selected = table.getColumnSelected();
        for (int i = 0; i < columns.size(); i++) {
            DBColumn column = columns.get(i);
            int index = i;
            FXCheckBox checkBox = new FXCheckBox();
            checkBox.setSelected(selected.get(index));
            checkBox.setText(column.getName());
            checkBox.selectedChanged((observable, oldValue, newValue) -> selected.set(index, newValue));
            ListViewUtil.selectRowOnMouseClicked(checkBox);
            this.addItem(checkBox);
        }
    }
}
