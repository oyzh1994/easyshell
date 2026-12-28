package cn.oyzh.easyshell.fx.mqtt;

import cn.oyzh.easyshell.dto.mqtt.ShellMqttTopicInfo;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.util.Callback;

import java.util.function.BiConsumer;

/**
 * MQTT 主题列表状态列：订阅开关。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTopicStateTableColumn extends FXTableColumn<ShellMqttTopicInfo, ShellMqttTopicInfo> {

    /**
     * 订阅状态变化动作
     */
    private BiConsumer<ShellMqttTopicInfo, Boolean> subscribeAction;

    /**
     * 设置订阅状态变化动作
     *
     * @param action 动作
     */
    public void setSubscribeAction(BiConsumer<ShellMqttTopicInfo, Boolean> action) {
        this.subscribeAction = action;
    }

    /**
     * 构造主题状态列
     */
    public ShellMqttTopicStateTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(this.cellFactory());
    }

    @Override
    protected Callback<TableColumn<ShellMqttTopicInfo, ShellMqttTopicInfo>, TableCell<ShellMqttTopicInfo, ShellMqttTopicInfo>> cellFactory() {
        return column -> new StateCell();
    }

    /**
     * 状态单元格
     */
    private final class StateCell extends FXTableCell<ShellMqttTopicInfo, ShellMqttTopicInfo> {

        /**
         * 订阅开关
         */
        private final FXToggleSwitch toggleSwitch = new FXToggleSwitch();

        /**
         * 当前主题
         */
        private ShellMqttTopicInfo topicInfo;

        /**
         * 是否正在更新界面状态
         */
        private boolean updating;

        /**
         * 构造状态单元格
         */
        private StateCell() {
            this.setAlignment(Pos.CENTER);
            this.toggleSwitch.setSelectedText(ShellI18nHelper.mqttSubscribed());
            this.toggleSwitch.setUnselectedText(ShellI18nHelper.mqttNotSubscribed());
            this.toggleSwitch.setText(ShellI18nHelper.mqttNotSubscribed());
            this.toggleSwitch.selectedChanged((observable, oldValue, newValue) -> {
                if (this.updating || this.topicInfo == null) {
                    return;
                }
                if (ShellMqttTopicStateTableColumn.this.subscribeAction == null) {
                    this.updating = true;
                    this.toggleSwitch.setSelected(oldValue);
                    this.updating = false;
                    return;
                }
                ShellMqttTopicStateTableColumn.this.subscribeAction.accept(this.topicInfo, newValue);
            });
        }

        @Override
        protected void updateItem(ShellMqttTopicInfo item, boolean empty) {
            super.updateItem(item, empty);
            super.setText(null);
            if (empty || item == null) {
                this.topicInfo = null;
                super.setGraphic(null);
                return;
            }
            this.topicInfo = item;
            this.updating = true;
            this.toggleSwitch.setSelected(item.isSubscribed());
            this.updating = false;
            super.setGraphic(this.toggleSwitch);
        }
    }
}