package cn.oyzh.easyshell.popups.connect;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.PopupController;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.list.FXListView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.ListViewUtil;
import cn.oyzh.fx.plus.window.PopupAdapter;
import cn.oyzh.fx.plus.window.PopupAttribute;
import javafx.fxml.FXML;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.stage.WindowEvent;
import javafx.util.Callback;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 连接多选弹窗：参考数据库 SET 字段下拉复选框，勾选多个连接后回填。
 *
 * @author oyzh
 * @since 2026-12-18
 */
@PopupAttribute(
        value = FXConst.POPUP_PATH + "connect/shellConnectMultiSelectPopup.fxml"
)
/**
 * Connect Multi Select Popup 控制器。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellConnectMultiSelectPopupController extends PopupController {

    /**
     * 提交回调
     */
    private Consumer<List<ShellConnect>> onSubmit;

    /**
     * 全选复选框
     */
    @FXML
    private FXCheckBox selectAllCheck;

    /**
     * 复选项列表
     */
    @FXML
    private FXListView<FXCheckBox> listView;

    /**
     * 正在批量更新选中状态
     */
    private boolean updating;

    /**
     * 提交
     */
    @FXML
    private void submit() {
        try {
            List<ShellConnect> values = new ArrayList<>();
            for (FXCheckBox checkBox : this.listView.getItems()) {
                if (checkBox.isSelected() && checkBox.getUserData() instanceof ShellConnect connect) {
                    values.add(connect);
                }
            }
            if (this.onSubmit != null) {
                this.onSubmit.accept(values);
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

    /**
     * 刷新全选状态
     */
    private void refreshSelectAllState() {
        if (this.selectAllCheck == null || this.updating) {
            return;
        }
        boolean all = !this.listView.getItems().isEmpty();
        for (FXCheckBox checkBox : this.listView.getItems()) {
            if (!checkBox.isSelected()) {
                all = false;
                break;
            }
        }
        this.updating = true;
        try {
            this.selectAllCheck.setSelected(all);
        } finally {
            this.updating = false;
        }
    }

    /**
     * 连接展示文本
     *
     * @param connect 连接
     * @return 展示文本
     */
    private static String displayText(ShellConnect connect) {
        String name = StringUtil.isBlank(connect.getName()) ? connect.getId() : connect.getName();
        if (name == null) {
            name = "";
        }
        return StringUtil.isBlank(connect.getHost()) ? name : name + " (" + connect.getHost() + ")";
    }

    /**
     * 判断连接是否已选
     *
     * @param source   已选连接
     * @param selected 已选连接列表
     * @return 已选返回 true
     */
    private static boolean isSelected(ShellConnect source, List<ShellConnect> selected) {
        if (source == null || selected == null) {
            return false;
        }
        for (ShellConnect item : selected) {
            if (item == null) {
                continue;
            }
            if (source == item) {
                return true;
            }
            if (StringUtil.isNotBlank(source.getId()) && StringUtil.isNotBlank(item.getId())) {
                if (StringUtil.equals(source.getId(), item.getId())) {
                    return true;
                }
            } else if (StringUtil.equals(source.getName(), item.getName())
                    && StringUtil.equals(source.getHost(), item.getHost())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onWindowShowing(WindowEvent event) {
        super.onWindowShowing(event);
        this.onSubmit = this.getProp("onSubmit");
        this.listView.clearItems();
        List<ShellConnect> items = this.getProp("items");
        List<ShellConnect> selectedItems = this.getProp("selectedItems");
        if (items != null) {
            for (ShellConnect item : items) {
                if (item == null) {
                    continue;
                }
                FXCheckBox checkBox = new FXCheckBox(displayText(item), isSelected(item, selectedItems));
                checkBox.setUserData(item);
                checkBox.setPrefHeight(22);
                checkBox.selectedProperty().addListener((observable, oldValue, newValue) -> {
                    if (!this.updating) {
                        this.refreshSelectAllState();
                    }
                });
                this.listView.addItem(checkBox);
            }
        }
        if (this.selectAllCheck != null) {
            this.selectAllCheck.setSelected(!this.listView.getItems().isEmpty());
            this.selectAllCheck.selectedProperty().addListener((observable, oldValue, newValue) -> {
                if (this.updating) {
                    return;
                }
                this.updating = true;
                try {
                    for (FXCheckBox checkBox : this.listView.getItems()) {
                        checkBox.setSelected(Boolean.TRUE.equals(newValue));
                    }
                } finally {
                    this.updating = false;
                }
            });
        }
        this.refreshSelectAllState();
    }

    @Override
    public void onPopupInitialize(PopupAdapter window) {
        super.onPopupInitialize(window);
        // 列表项与全选行保持相同的行高、左缩进与垂直居中
        this.listView.setFixedCellSize(25);
        this.listView.setCellFactory(new Callback<>() {
            @Override
            public ListCell<FXCheckBox> call(ListView<FXCheckBox> param) {
                ListCell<FXCheckBox> cell = new ListCell<>() {
                    @Override
                    protected void updateItem(FXCheckBox item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || item == null) {
                            this.setGraphic(null);
                        } else {
                            this.setGraphic(item);
                            ListViewUtil.highlightCell(this);
                        }
                    }
                };
                cell.setPrefHeight(25);
                // 内联样式优先于列表默认样式，确保与全选行同缩进、同垂直居中
                cell.setStyle("-fx-padding: 0 5 0 8; -fx-alignment: center-left;");
                return cell;
            }
        });
    }
}
