//package cn.oyzh.easyshell.fx.db2.record;
//
//import cn.oyzh.easyshell.fx.record.ShellRecordColumn;
//import cn.oyzh.easyshell.db2.object.Db2Column;
//import cn.oyzh.easyshell.db2.object.Db2Record;
//import cn.oyzh.easyshell.popups.db.ShellDBFieldInfoPopupController;
//import cn.oyzh.easyshell.util.db2.ShellDb2NodeUtil;
//import cn.oyzh.fx.plus.mouse.MouseUtil;
//import cn.oyzh.fx.plus.window.PopupAdapter;
//import cn.oyzh.fx.plus.window.PopupManager;
//
///**
// * Db2记录表格列。
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2RecordColumn extends ShellRecordColumn<Db2Record> {
//
//    /**
//     * 字段信息
//     */
//    private final Db2Column column;
//
//    /**
//     * 构造记录表格列
//     *
//     * @param column 字段信息
//     */
//    public ShellDb2RecordColumn(Db2Column column) {
//        super(column.getName(),
//                typeText(column.getType(), column.getSize(), column.supportSize()),
//                column.getComment(),
//                column.isPrimaryKey());
//        this.column = column;
//        this.setCellValueFactory(p -> p.getValue().getProperty(column.getName()));
//    }
//
//    @Override
//    protected void showColumnInfo() {
//        PopupAdapter popup = PopupManager.parsePopup(ShellDBFieldInfoPopupController.class);
//        popup.setProp("column", this.column);
//        popup.setProp("tags", ShellDb2NodeUtil.generateTags(this.column));
//        popup.showPopup(this.getGraphic(), MouseUtil.getMouseX(), MouseUtil.getMouseY());
//    }
//}
//