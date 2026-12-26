package cn.oyzh.easyshell.fx.mqttv5;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.layout.Region;

import java.util.function.Consumer;

/**
 * MQTT v5 订阅列表操作列：查看、发布。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5SubscriptionActionTableColumn extends FXTableColumn<ShellMqttV5Subscription, ShellMqttV5Subscription> {

    /**
     * 查看动作
     */
    private Consumer<ShellMqttV5Subscription> viewAction;

    /**
     * 发布动作
     */
    private Consumer<ShellMqttV5Subscription> publishAction;

    /**
     * 设置查看动作
     *
     * @param action 动作
     */
    public void setViewAction(Consumer<ShellMqttV5Subscription> action) {
        this.viewAction = action;
    }

    /**
     * 设置发布动作
     *
     * @param action 动作
     */
    public void setPublishAction(Consumer<ShellMqttV5Subscription> action) {
        this.publishAction = action;
    }

    /**
     * 构造订阅操作列
     */
    public ShellMqttV5SubscriptionActionTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(column -> new ActionCell());
    }

    /**
     * 操作单元格
     */
    private final class ActionCell extends FXTableCell<ShellMqttV5Subscription, ShellMqttV5Subscription> {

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
            this.content.addClass("mqttv5-topic-actions");
            this.content.setMinWidth(Region.USE_PREF_SIZE);

            this.initButton(this.viewButton);
            this.viewButton.setText(ShellI18nHelper.mqttv5View());
            this.viewButton.setOnAction(event -> {
                ShellMqttV5Subscription item = this.getTableItem();
                if (item != null && ShellMqttV5SubscriptionActionTableColumn.this.viewAction != null) {
                    ShellMqttV5SubscriptionActionTableColumn.this.viewAction.accept(item);
                }
            });

            this.initButton(this.publishButton);
            this.publishButton.setText(ShellI18nHelper.mqttv5TabPublish());
            this.publishButton.setOnAction(event -> {
                ShellMqttV5Subscription item = this.getTableItem();
                if (item != null && ShellMqttV5SubscriptionActionTableColumn.this.publishAction != null) {
                    ShellMqttV5SubscriptionActionTableColumn.this.publishAction.accept(item);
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
            button.addClass("mqttv5-row-button");
            button.setMinWidth(Region.USE_PREF_SIZE);
            button.setMaxWidth(Region.USE_PREF_SIZE);
            button.setFocusTraversable(false);
        }

        @Override
        protected void updateItem(ShellMqttV5Subscription item, boolean empty) {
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