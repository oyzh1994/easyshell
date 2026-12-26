package cn.oyzh.easyshell.fx.mqttv5;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.table.FXTableCell;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.layout.Region;

import java.util.function.Consumer;

/**
 * MQTT v5 主题列表操作列：订阅/取消订阅、详情、发布。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicActionTableColumn extends FXTableColumn<ShellMqttV5TopicInfo, ShellMqttV5TopicInfo> {

    /**
     * 订阅动作
     */
    private Consumer<ShellMqttV5TopicInfo> subscribeAction;

    /**
     * 取消订阅动作
     */
    private Consumer<ShellMqttV5TopicInfo> unsubscribeAction;

    /**
     * 详情动作
     */
    private Consumer<ShellMqttV5TopicInfo> detailAction;

    /**
     * 发布动作
     */
    private Consumer<ShellMqttV5TopicInfo> publishAction;

    /**
     * 设置订阅动作
     *
     * @param action 动作
     */
    public void setSubscribeAction(Consumer<ShellMqttV5TopicInfo> action) {
        this.subscribeAction = action;
    }

    /**
     * 设置取消订阅动作
     *
     * @param action 动作
     */
    public void setUnsubscribeAction(Consumer<ShellMqttV5TopicInfo> action) {
        this.unsubscribeAction = action;
    }

    /**
     * 设置详情动作
     *
     * @param action 动作
     */
    public void setDetailAction(Consumer<ShellMqttV5TopicInfo> action) {
        this.detailAction = action;
    }

    /**
     * 设置发布动作
     *
     * @param action 动作
     */
    public void setPublishAction(Consumer<ShellMqttV5TopicInfo> action) {
        this.publishAction = action;
    }

    /**
     * 构造主题操作列
     */
    public ShellMqttV5TopicActionTableColumn() {
        this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        this.setCellFactory(column -> new ActionCell());
    }

    /**
     * 操作单元格
     */
    private final class ActionCell extends FXTableCell<ShellMqttV5TopicInfo, ShellMqttV5TopicInfo> {

        /**
         * 操作区
         */
        private final FXHBox content = new FXHBox();

        /**
         * 订阅/取消订阅按钮
         */
        private final FXButton subscribeButton = new FXButton();

        /**
         * 详情按钮
         */
        private final FXButton detailButton = new FXButton();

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

            this.initButton(this.subscribeButton);
            this.subscribeButton.setOnAction(event -> {
                ShellMqttV5TopicInfo item = this.getTableItem();
                if (item == null) {
                    return;
                }
                if (item.isSubscribed()) {
                    if (ShellMqttV5TopicActionTableColumn.this.unsubscribeAction != null) {
                        ShellMqttV5TopicActionTableColumn.this.unsubscribeAction.accept(item);
                    }
                } else if (ShellMqttV5TopicActionTableColumn.this.subscribeAction != null) {
                    ShellMqttV5TopicActionTableColumn.this.subscribeAction.accept(item);
                }
            });

            this.initButton(this.detailButton);
            this.detailButton.setText(ShellI18nHelper.mqttv5TopicsDetail());
            this.detailButton.setOnAction(event -> {
                ShellMqttV5TopicInfo item = this.getTableItem();
                if (item != null && ShellMqttV5TopicActionTableColumn.this.detailAction != null) {
                    ShellMqttV5TopicActionTableColumn.this.detailAction.accept(item);
                }
            });

            this.initButton(this.publishButton);
            this.publishButton.setText(ShellI18nHelper.mqttv5TabPublish());
            this.publishButton.setOnAction(event -> {
                ShellMqttV5TopicInfo item = this.getTableItem();
                if (item != null && ShellMqttV5TopicActionTableColumn.this.publishAction != null) {
                    ShellMqttV5TopicActionTableColumn.this.publishAction.accept(item);
                }
            });

            this.content.addChild(this.subscribeButton, this.detailButton, this.publishButton);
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
        protected void updateItem(ShellMqttV5TopicInfo item, boolean empty) {
            super.updateItem(item, empty);
            super.setText(null);
            if (empty || item == null) {
                super.setGraphic(null);
                return;
            }
            this.subscribeButton.setText(item.isSubscribed() ? ShellI18nHelper.mqttv5Unsubscribe()
                    : ShellI18nHelper.mqttv5Subscribe());
            super.setGraphic(this.content);
            this.initLineHeight();
        }
    }
}