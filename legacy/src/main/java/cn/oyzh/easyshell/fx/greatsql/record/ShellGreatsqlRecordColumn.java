//package cn.oyzh.easyshell.fx.greatsql.record;
//
//import cn.oyzh.easyshell.fx.record.ShellRecordColumn;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlRecord;
//import cn.oyzh.easyshell.popups.db.ShellDBFieldInfoPopupController;
//import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlNodeUtil;
//import cn.oyzh.fx.plus.mouse.MouseUtil;
//import cn.oyzh.fx.plus.window.PopupAdapter;
//import cn.oyzh.fx.plus.window.PopupManager;
//
///**
// * GreatSQL记录表格列。
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlRecordColumn extends ShellRecordColumn<GreatsqlRecord> {
//
//    /**
//     * 字段信息
//     */
//    private final GreatsqlColumn column;
//
//    /**
//     * 构造记录表格列
//     *
//     * @param column 字段信息
//     */
//    public ShellGreatsqlRecordColumn(GreatsqlColumn column) {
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
//        popup.setProp("tags", ShellGreatsqlNodeUtil.generateTags(this.column));
//        popup.showPopup(this.getGraphic(), MouseUtil.getMouseX(), MouseUtil.getMouseY());
//    }
//}
//