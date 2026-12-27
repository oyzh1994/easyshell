package cn.oyzh.easyshell.popups.db;

import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.PopupController;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.list.FXListView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.PopupAttribute;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.stage.WindowEvent;

import java.util.List;

/**
 * 数据枚举弹窗业务
 *
 * @author oyzh
 * @since 2025-11-06
 */
@PopupAttribute(
        value = FXConst.POPUP_PATH + "db/shellDBRecordEnumPopup.fxml"
)
/**
 * DB Record Enum Popup 控制器。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBRecordEnumPopupController extends PopupController {

    /**
     * 提交事件
     */
    private Runnable onSubmit;

    /**
     * 值组件
     */
    @FXML
    private FXListView<CheckBox> listView;

    /**
     * 提交
     */
    @FXML
    private void submit() {
        try {
            if (this.onSubmit != null) {
                this.onSubmit.run();
            }
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 关闭
     */
    @FXML
    private void close() {
        this.closeWindow();
    }

    @Override
    public void onWindowShowing(WindowEvent event) {
        super.onWindowShowing(event);
        this.onSubmit = this.getProp("onSubmit");
        List<String> values = this.getProp("values");
        List<String> allValues = this.getProp("allValues");
        for (String value : allValues) {
            FXCheckBox checkBox = new FXCheckBox(value);
            if (values.contains(value)) {
                checkBox.setSelected(true);
            }
            this.listView.addItem(checkBox);
        }
    }
}
