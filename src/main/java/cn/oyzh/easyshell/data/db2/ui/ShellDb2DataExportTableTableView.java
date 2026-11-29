package cn.oyzh.easyshell.data.db2.ui;

import cn.oyzh.easyshell.data.db2.dto.ShellDb2DataExportTable;
import cn.oyzh.fx.plus.controls.table.FXTableView;

import java.util.ArrayList;
import java.util.List;

/**
 * Db2数据导出表表格视图
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2DataExportTableTableView extends FXTableView<ShellDb2DataExportTable> {

    /**
     * 获取选中的表
     *
     * @return 选中的表列表
     */
    public List<ShellDb2DataExportTable> getSelectedTables() {
        List<ShellDb2DataExportTable> exportTables = new ArrayList<>();
        for (ShellDb2DataExportTable item : this.getItems()) {
            if (item.isSelected()) {
                exportTables.add(item);
            }
        }
        return exportTables;
    }

    /**
     * 是否有选中的表
     *
     * @return 结果
     */
    public boolean hasSelectedTable() {
        for (ShellDb2DataExportTable item : this.getItems()) {
            if (item.isSelected()) {
                return true;
            }
        }
        return false;
    }
}
