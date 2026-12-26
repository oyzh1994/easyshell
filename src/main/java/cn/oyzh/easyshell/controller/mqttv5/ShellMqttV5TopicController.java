package cn.oyzh.easyshell.controller.mqttv5;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.fx.mqttv5.ShellMqttV5MessageTableView;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.mqttv5.ShellMqttV5ViewFactory;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

import java.util.List;

/**
 * MQTT v5 主题详情窗口控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "mqttv5/shellMqttV5Topic.fxml"
)
public class ShellMqttV5TopicController extends StageController {

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * 客户端
     */
    private ShellMqttV5Client client;

    /**
     * 主题
     */
    private String topic;

    /**
     * 主题信息
     */
    private ShellMqttV5TopicInfo info;

    /**
     * 是否已监听客户端
     */
    private boolean attached;

    /**
     * 是否正在保持历史选中项
     */
    private boolean holdingSelection;

    /**
     * 客户端监听器
     */
    private final ShellMqttV5ClientListener clientListener = new ClientListener();

    /**
     * 主题标题
     */
    @FXML
    private FXLabel topicTitle;

    /**
     * 订阅状态
     */
    @FXML
    private FXLabel stateChip;

    /**
     * 保留标识
     */
    @FXML
    private FXLabel retainChip;

    /**
     * 消息数量
     */
    @FXML
    private FXLabel countChip;

    /**
     * 负载时间
     */
    @FXML
    private FXLabel payloadTime;

    /**
     * 扩展属性文本
     */
    @FXML
    private FXLabel propertiesLabel;

    /**
     * 负载内容
     */
    @FXML
    private FXTextArea payloadArea;

    /**
     * 消息历史表格
     */
    @FXML
    private ShellMqttV5MessageTableView historyTable;

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.client = this.getProp("client");
        this.topic = this.getProp("topic");
        this.info = this.getProp("info");
        if (this.root != null) {
            ShellMqttV5Util.applyStyle(this.root);
        }
        if (this.client != null && !this.attached) {
            this.client.addListener(this.clientListener);
            this.attached = true;
        }
        if (this.topicTitle != null) {
            this.topicTitle.setText(this.topic == null ? "" : this.topic);
        }
        this.updateTitle();
        this.refreshHeader();
        this.refreshFromClient();
    }

    @Override
    public void onWindowHidden(WindowEvent event) {
        if (this.client != null && this.attached) {
            this.client.removeListener(this.clientListener);
            this.attached = false;
        }
        super.onWindowHidden(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.mqttv5TabTopic();
    }

    /**
     * 更新窗口标题中的主题
     */
    private void updateTitle() {
        if (this.stage == null) {
            return;
        }
        String name = this.topic == null ? "" : this.topic;
        if (name.length() > 24) {
            name = "…" + name.substring(name.length() - 23);
        }
        String title = ShellI18nHelper.mqttv5TabTopic();
        if (!name.isEmpty()) {
            title = title + ": " + name;
        }
        this.setTitle(title);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        if (this.historyTable != null) {
            this.historyTable.selectedItemChanged((observable, oldValue, newValue) -> {
                if (!this.holdingSelection) {
                    this.showMessage(newValue);
                }
            });
        }
    }

    /**
     * 更新主题信息
     *
     * @param info 主题信息
     */
    public void updateInfo(ShellMqttV5TopicInfo info) {
        if (info != null) {
            this.info = info;
        }
        this.refreshHeader();
    }

    /**
     * 刷新头部展示
     */
    private void refreshHeader() {
        if (this.client == null || this.stateChip == null || this.topic == null) {
            return;
        }
        boolean subscribed = this.client.getSubscription(this.topic) != null;
        this.stateChip.setText(subscribed ? ShellI18nHelper.mqttv5Subscribed() : ShellI18nHelper.mqttv5NotSubscribed());
        this.stateChip.getStyleClass().removeAll("mqttv5-chip-receive", "mqttv5-chip-muted");
        this.stateChip.getStyleClass().add(subscribed ? "mqttv5-chip-receive" : "mqttv5-chip-muted");
        boolean retained = this.client.isRetained(this.topic);
        this.retainChip.setVisible(retained);
        this.retainChip.setManaged(retained);
        long count = this.client.getTopicMessageCount(this.topic);
        this.countChip.setText(count + " msg");
    }

    /**
     * 从客户端刷新数据
     */
    private void refreshFromClient() {
        if (this.client == null || this.topic == null) {
            return;
        }
        List<ShellMqttV5Message> messages = this.client.getTopicMessages(this.topic);
        this.holdingSelection = true;
        try {
            if (this.historyTable != null) {
                this.historyTable.setMessagesDesc(messages);
            }
        } finally {
            this.holdingSelection = false;
        }
        this.info = this.client.getTopicInfo(this.topic);
        this.refreshHeader();
        this.showMessage(null);
    }

    /**
     * 展示历史消息负载
     *
     * @param message 消息
     */
    private void showMessage(ShellMqttV5Message message) {
        if (this.payloadArea == null) {
            return;
        }
        if (message == null) {
            this.payloadTime.setText("");
            this.propertiesLabel.setText("");
            this.payloadArea.text("");
            return;
        }
        this.payloadTime.setText(message.getDateTimeText());
        String props = ShellMqttV5Util.propertiesSummary(message);
        this.propertiesLabel.setText(props == null ? "" : props);
        String format = ShellMqttV5Util.detectFormat(message.getPayload());
        String text;
        try {
            text = ShellMqttV5Util.formatPayload(message.getPayload(), format);
        } catch (Exception ex) {
            text = message.payloadText();
        }
        this.payloadArea.text(text == null ? "" : text);
    }

    /**
     * 打开发布消息窗口
     */
    @FXML
    private void openPublish() {
        if (this.client != null && this.topic != null) {
            ShellMqttV5ViewFactory.publish(this.client, this.topic, false);
        }
    }

    /**
     * 复制主题
     */
    @FXML
    private void copyTopic() {
        ClipboardUtil.setStringAndTip(this.topic);
    }

    /**
     * 刷新数据
     */
    @FXML
    private void refreshData() {
        this.refreshFromClient();
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttV5ClientListener {

        @Override
        public void onMessage(ShellMqttV5Message message) {
            if (message == null || !StringUtil.equals(message.getTopic(), ShellMqttV5TopicController.this.topic)) {
                return;
            }
            FXUtil.runLater(() -> {
                ShellMqttV5Message selected = historyTable == null ? null : historyTable.selectedMessage();
                holdingSelection = true;
                try {
                    if (historyTable != null) {
                        historyTable.addFirst(message);
                        if (selected != null) {
                            historyTable.select(selected);
                        }
                    }
                } finally {
                    holdingSelection = false;
                }
                refreshHeader();
            });
        }

        @Override
        public void onSubscriptionsChanged() {
            FXUtil.runLater(ShellMqttV5TopicController.this::refreshHeader);
        }

        @Override
        public void onMessagesCleared() {
            FXUtil.runLater(() -> {
                if (historyTable != null) {
                    historyTable.clearMessages();
                }
                showMessage(null);
                refreshHeader();
            });
        }
    }
}