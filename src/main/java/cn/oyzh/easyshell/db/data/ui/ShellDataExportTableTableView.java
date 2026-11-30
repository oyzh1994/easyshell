package cn.oyzh.easyshell.db.data.ui;

import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.fx.plus.controls.table.FXTableView;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据导出对象表格视图
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDataExportTableTableView extends FXTableView<ShellDataExportTable> {

    /**
     * 获取选中的对象
     *
     * @return 选中的对象列表
     */
    public List<ShellDataExportTable> getSelectedTables() {
        List<ShellDataExportTable> exportTables = new ArrayList<>();
        for (ShellDataExportTable item : this.getItems()) {
            if (item.isSelected()) {
                exportTables.add(item);
            }
        }
        return exportTables;
    }

    /**
     * 是否有选中的对象
     *
     * @return 结果
     */
    public boolean hasSelectedTable() {
        for (ShellDataExportTable item : this.getItems()) {
            if (item.isSelected()) {
                return true;
            }
        }
        return false;
    }
}
