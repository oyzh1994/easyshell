package cn.oyzh.easyshell.fx.mqttv5;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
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
 * MQTT v5 主题列表状态列：订阅开关。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicStateTableColumn extends FXTableColumn<ShellMqttV5TopicInfo, ShellMqttV5TopicInfo> {

    /**
     * 订阅状态变化动作
     */
    private BiConsumer<ShellMqttV5TopicInfo, Boolean> subscribeAction;

    /**
     * 设置订阅状态变化动作
     *
     * @param action 动作
     */
    public void setSubscribeAction(BiConsumer<ShellMqttV5TopicInfo, Boolean> action) {
        this.subscribeAction = action;
    }

    /**
     * 构造主题状态列
     */
    public ShellMqttV5TopicStateTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(this.cellFactory());
    }

    @Override
    protected Callback<TableColumn<ShellMqttV5TopicInfo, ShellMqttV5TopicInfo>, TableCell<ShellMqttV5TopicInfo, ShellMqttV5TopicInfo>> cellFactory() {
        return column -> new StateCell();
    }

    /**
     * 状态单元格
     */
    private final class StateCell extends FXTableCell<ShellMqttV5TopicInfo, ShellMqttV5TopicInfo> {

        /**
         * 订阅开关
         */
        private final FXToggleSwitch toggleSwitch = new FXToggleSwitch();

        /**
         * 当前主题
         */
        private ShellMqttV5TopicInfo topicInfo;

        /**
         * 是否正在更新界面状态
         */
        private boolean updating;

        /**
         * 构造状态单元格
         */
        private StateCell() {
            this.setAlignment(Pos.CENTER);
            this.toggleSwitch.setSelectedText(ShellI18nHelper.mqttv5Subscribed());
            this.toggleSwitch.setUnselectedText(ShellI18nHelper.mqttv5NotSubscribed());
            this.toggleSwitch.setText(ShellI18nHelper.mqttv5NotSubscribed());
            this.toggleSwitch.selectedChanged((observable, oldValue, newValue) -> {
                if (this.updating || this.topicInfo == null) {
                    return;
                }
                if (ShellMqttV5TopicStateTableColumn.this.subscribeAction == null) {
                    this.updating = true;
                    this.toggleSwitch.setSelected(oldValue);
                    this.updating = false;
                    return;
                }
                ShellMqttV5TopicStateTableColumn.this.subscribeAction.accept(this.topicInfo, newValue);
            });
        }

        @Override
        protected void updateItem(ShellMqttV5TopicInfo item, boolean empty) {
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