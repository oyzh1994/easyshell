// 已停用：对应弹窗已统一到 cn.oyzh.easyshell.popups.db 下的 ShellDB 弹窗控制器，原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.popups.postgresql;
//
//import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
//import cn.oyzh.easyshell.fx.postgresql.table.ShellPostgresqlColumnListView;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controller.PopupController;
//import cn.oyzh.fx.plus.information.MessageBox;
//import cn.oyzh.fx.plus.util.ListViewUtil;
//import cn.oyzh.fx.plus.window.PopupAttribute;
//import javafx.fxml.FXML;
//import javafx.stage.WindowEvent;
//
//import java.util.List;
//
///**
// * 字段列表弹窗业务
// *
// * @author oyzh
// * @since 2025-11-06
// */
//@PopupAttribute(
//        value = FXConst.POPUP_PATH + "postgresql/shellPostgresqlColumnFieldPopup.fxml"
//)
//public class ShellPostgresqlColumnFieldPopupController extends PopupController {
//
//    /**
//     * 提交事件
//     */
//    private Runnable onSubmit;
//
//    /**
//     * 值组件
//     */
//    @FXML
//    private ShellPostgresqlColumnListView listView;
//
//    /**
//     * 提交
//     */
//    @FXML
//    private void submit() {
//        try {
//            if (this.onSubmit != null) {
//                this.onSubmit.run();
//            }
//            this.closeWindow();
//        } catch (Exception ex) {
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }
//
//    /**
//     * 关闭
//     */
//    @FXML
//    private void close() {
//        this.closeWindow();
//    }
//
//    /**
//     * 上移行
//     */
//    @FXML
//    private void moveUpRow() {
//        ListViewUtil.moveUp(this.listView);
//    }
//
//    /**
//     * 下移行
//     */
//    @FXML
//    private void moveDownRow() {
//        ListViewUtil.moveDown(this.listView);
//    }
//
//    @Override
//    public void onWindowShowing(WindowEvent event) {
//        super.onWindowShowing(event);
//        this.onSubmit = this.getProp("onSubmit");
//        List<PostgresqlColumn> columns = this.getProp("columns");
//        List<String> selectedColumns = this.getProp("selectedColumns");
//        this.listView.init(columns);
//        this.listView.select(selectedColumns);
//    }
//}
