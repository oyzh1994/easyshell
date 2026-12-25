//package cn.oyzh.easyshell.fx.tidb.record;
//
//import cn.oyzh.easyshell.fx.record.ShellRecordColumn;
//import cn.oyzh.easyshell.tidb.object.TidbColumn;
//import cn.oyzh.easyshell.tidb.object.TidbRecord;
//import cn.oyzh.easyshell.popups.db.ShellDBFieldInfoPopupController;
//import cn.oyzh.easyshell.util.tidb.ShellTidbNodeUtil;
//import cn.oyzh.fx.plus.mouse.MouseUtil;
//import cn.oyzh.fx.plus.window.PopupAdapter;
//import cn.oyzh.fx.plus.window.PopupManager;
//
///**
// * TiDB记录表格列。
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbRecordColumn extends ShellRecordColumn<TidbRecord> {
//
//    /**
//     * 字段信息
//     */
//    private final TidbColumn column;
//
//    /**
//     * 构造记录表格列
//     *
//     * @param column 字段信息
//     */
//    public ShellTidbRecordColumn(TidbColumn column) {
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
//        popup.setProp("tags", ShellTidbNodeUtil.generateTags(this.column));
//        popup.showPopup(this.getGraphic(), MouseUtil.getMouseX(), MouseUtil.getMouseY());
//    }
//}
//