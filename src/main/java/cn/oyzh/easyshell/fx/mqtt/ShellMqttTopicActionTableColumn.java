package cn.oyzh.easyshell.fx.mqtt;

import cn.oyzh.easyshell.dto.mqtt.ShellMqttTopicInfo;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.layout.Region;

import java.util.function.Consumer;

/**
 * MQTT 主题列表操作列：查看、发布。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTopicActionTableColumn extends FXTableColumn<ShellMqttTopicInfo, ShellMqttTopicInfo> {

    /**
     * 查看动作
     */
    private Consumer<ShellMqttTopicInfo> viewAction;

    /**
     * 发布动作
     */
    private Consumer<ShellMqttTopicInfo> publishAction;

    /**
     * 设置查看动作
     *
     * @param action 动作
     */
    public void setViewAction(Consumer<ShellMqttTopicInfo> action) {
        this.viewAction = action;
    }

    /**
     * 设置发布动作
     *
     * @param action 动作
     */
    public void setPublishAction(Consumer<ShellMqttTopicInfo> action) {
        this.publishAction = action;
    }

    /**
     * 构造主题操作列
     */
    public ShellMqttTopicActionTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(column -> new ActionCell());
    }

    /**
     * 操作单元格
     */
    private final class ActionCell extends FXTableCell<ShellMqttTopicInfo, ShellMqttTopicInfo> {

        /**
         * 操作区
         */
        private final FXHBox content = new FXHBox();

        /**
         * 查看按钮
         */
        private final FXButton viewButton = new FXButton();

        /**
         * 发布按钮
         */
        private final FXButton publishButton = new FXButton();

        /**
         * 构造操作单元格
         */
        private ActionCell() {
            this.content.setSpacing(6);
            this.content.addClass("mqtt-topic-actions");
            this.content.setMinWidth(Region.USE_PREF_SIZE);

            this.initButton(this.viewButton);
            this.viewButton.setText(ShellI18nHelper.mqttView());
            this.viewButton.setOnAction(event -> {
                ShellMqttTopicInfo item = this.getTableItem();
                if (item != null && ShellMqttTopicActionTableColumn.this.viewAction != null) {
                    ShellMqttTopicActionTableColumn.this.viewAction.accept(item);
                }
            });

            this.initButton(this.publishButton);
            this.publishButton.setText(ShellI18nHelper.mqttTabPublish());
            this.publishButton.setOnAction(event -> {
                ShellMqttTopicInfo item = this.getTableItem();
                if (item != null && ShellMqttTopicActionTableColumn.this.publishAction != null) {
                    ShellMqttTopicActionTableColumn.this.publishAction.accept(item);
                }
            });

            this.content.addChild(this.viewButton, this.publishButton);
            this.setLineHeight(38);
        }

        /**
         * 初始化行内按钮
         *
         * @param button 按钮
         */
        private void initButton(FXButton button) {
            button.addClass("mqtt-row-button");
            button.setMinWidth(Region.USE_PREF_SIZE);
            button.setMaxWidth(Region.USE_PREF_SIZE);
            button.setFocusTraversable(false);
        }

        @Override
        protected void updateItem(ShellMqttTopicInfo item, boolean empty) {
            super.updateItem(item, empty);
            super.setText(null);
            if (empty || item == null) {
                super.setGraphic(null);
                return;
            }
            super.setGraphic(this.content);
            this.initLineHeight();
        }
    }
}