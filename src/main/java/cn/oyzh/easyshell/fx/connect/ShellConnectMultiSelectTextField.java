package cn.oyzh.easyshell.fx.connect;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.popups.connect.ShellConnectMultiSelectPopupController;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.text.field.ChooseTextField;
import cn.oyzh.fx.plus.window.PopupAdapter;
import cn.oyzh.fx.plus.window.PopupManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 连接多选输入框：参考数据库 SET 字段下拉复选框，点击后弹出复选列表选择多个连接。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellConnectMultiSelectTextField extends ChooseTextField {

    /**
     * 可选连接
     */
    private List<ShellConnect> items = List.of();

    /**
     * 已选连接
     */
    private List<ShellConnect> selectedItems = List.of();

    /**
     * 选择变化回调
     */
    private Consumer<List<ShellConnect>> selectedChanged;

    /**
     * 选择弹窗
     */
    private PopupAdapter popup;

    /**
     * 设置可选连接
     *
     * @param items 可选连接
     */
    public void setItems(List<ShellConnect> items) {
        this.items = items == null ? List.of() : new ArrayList<>(items);
    }

    /**
     * 获取可选连接
     *
     * @return 可选连接
     */
    public List<ShellConnect> getItems() {
        return this.items;
    }

    /**
     * 设置已选连接
     *
     * @param items 已选连接
     */
    public void setSelectedItems(List<ShellConnect> items) {
        this.selectedItems = items == null ? List.of() : new ArrayList<>(items);
        this.initText();
    }

    /**
     * 获取已选连接
     *
     * @return 已选连接
     */
    public List<ShellConnect> getSelectedItems() {
        return new ArrayList<>(this.selectedItems);
    }

    /**
     * 设置选择变化回调
     *
     * @param selectedChanged 回调
     */
    public void setSelectedChanged(Consumer<List<ShellConnect>> selectedChanged) {
        this.selectedChanged = selectedChanged;
    }

    /**
     * 初始化选择弹窗
     */
    private void initPopup() {
        this.popup = PopupManager.parsePopup(ShellConnectMultiSelectPopupController.class);
        this.popup.setProp("items", new ArrayList<>(this.items));
        this.popup.setProp("selectedItems", new ArrayList<>(this.selectedItems));
        this.popup.setProp("onSubmit", (Consumer<List<ShellConnect>>) values -> {
            this.selectedItems = values == null ? List.of() : new ArrayList<>(values);
            this.initText();
            if (this.selectedChanged != null) {
                this.selectedChanged.accept(new ArrayList<>(this.selectedItems));
            }
        });
        this.popup.showPopup(this);
    }

    /**
     * 更新显示文本
     */
    private void initText() {
        if (this.selectedItems.isEmpty()) {
            this.setText("");
            return;
        }
        StringBuilder text = new StringBuilder();
        for (ShellConnect connect : this.selectedItems) {
            if (connect == null) {
                continue;
            }
            if (text.length() > 0) {
                text.append(", ");
            }
            String name = connect.getName();
            if (name == null || name.isBlank()) {
                name = connect.getId();
            }
            text.append(name == null ? "" : name);
        }
        this.setText(text.toString());
    }

    @Override
    public void initNode() {
        super.setAction(this::initPopup);
        this.setPromptText(ShellI18nHelper.ipmiBatchSelectConnect());
        super.initNode();
    }
}
