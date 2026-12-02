// 已停用：对应弹窗已统一到 cn.oyzh.easyshell.popups.db 下的 ShellDB 弹窗控制器，原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.popups.postgresql;
//
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controller.PopupController;
//import cn.oyzh.fx.plus.controls.button.FXCheckBox;
//import cn.oyzh.fx.plus.controls.list.FXListView;
//import cn.oyzh.fx.plus.information.MessageBox;
//import cn.oyzh.fx.plus.window.PopupAdapter;
//import cn.oyzh.fx.plus.window.PopupAttribute;
//import javafx.fxml.FXML;
//import javafx.scene.control.CheckBox;
//import javafx.stage.WindowEvent;
//
//import java.util.List;
//
///**
// * 数据枚举弹窗业务
// *
// * @author oyzh
// * @since 2025-11-06
// */
//@PopupAttribute(
//        value = FXConst.POPUP_PATH + "postgresql/shellPostgresqlRecordEnumPopup.fxml"
//)
//public class ShellPostgresqlRecordEnumPopupController extends PopupController {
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
//    private FXListView<CheckBox> listView;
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
//    @Override
//    protected void bindListeners() {
//        super.bindListeners();
//    }
//
//    @Override
//    public void onWindowShowing(WindowEvent event) {
//        super.onWindowShowing(event);
//        this.onSubmit = this.getProp("onSubmit");
//        List<String> values = this.getProp("values");
//        List<String> allValues = this.getProp("allValues");
//        for (String value : allValues) {
//            FXCheckBox checkBox = new FXCheckBox(value);
//            if (values.contains(value)) {
//                checkBox.setSelected(true);
//            }
//            this.listView.addItem(checkBox);
//        }
//    }
//
//    @Override
//    public void onPopupInitialize(PopupAdapter window) {
//        super.onPopupInitialize(window);
//    }
//}
