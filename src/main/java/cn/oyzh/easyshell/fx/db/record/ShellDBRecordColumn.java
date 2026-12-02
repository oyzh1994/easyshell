package cn.oyzh.easyshell.fx.db.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.easyshell.fx.record.ShellRecordColumn;
import cn.oyzh.easyshell.popups.db.ShellDBFieldInfoPopupController;
import cn.oyzh.easyshell.util.dameng.ShellDamengNodeUtil;
import cn.oyzh.easyshell.util.db.ShellDBNodeUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.mouse.MouseUtil;
import cn.oyzh.fx.plus.window.PopupAdapter;
import cn.oyzh.fx.plus.window.PopupManager;

/**
 * 统一记录表格列。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBRecordColumn<R extends DBRecord> extends ShellRecordColumn<R> {

    /**
     * 字段信息
     */
    private final DBColumn column;

//    /**
//     * 记录页目标
//     */
//    private final ShellRecordTarget target;

    /**
     * 构造记录表格列
     *
     * @param column 字段信息
     */
    public ShellDBRecordColumn(DBColumn column) {
//    public ShellDBRecordColumn(DBColumn column, ShellRecordTarget target) {
        super(column.getName(),
                typeText(column.getType(), column.getSize(), column.supportSize()),
                ShellRecordTargets.columnComment(column),
                column.isPrimaryKey());
        this.column = column;
//        this.target = target;
        this.setCellValueFactory(p -> p.getValue().getProperty(column.getName()));
        this.setPrefWidth(DBUtil.suitableColumnWidth(column));
    }

    @Override
    protected void showColumnInfo() {
//        if (this.target != null) {
//            this.target.showColumnInfo(this.column);
//        }
        PopupAdapter popup = PopupManager.parsePopup(ShellDBFieldInfoPopupController.class);
        popup.setProp("column", this.column);
        popup.setProp("tags", ShellDBNodeUtil.generateTags(this.column));
        popup.showPopup(this.getGraphic(), MouseUtil.getMouseX(), MouseUtil.getMouseY());
    }
}
