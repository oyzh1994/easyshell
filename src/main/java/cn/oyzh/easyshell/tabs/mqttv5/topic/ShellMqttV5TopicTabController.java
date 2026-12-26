package cn.oyzh.easyshell.tabs.mqttv5.topic;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5PublishRequest;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.fx.mqttv5.ShellMqttV5MessageTableView;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.tabs.mqttv5.ShellMqttV5TabPane;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * MQTT v5 主题详情标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicTabController extends RichTabController {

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
     * 订阅或取消订阅按钮
     */
    @FXML
    private FXButton subscribeBtn;

    /**
     * 最近消息时间
     */
    @FXML
    private FXLabel lastTime;

    /**
     * 扩展属性文本
     */
    @FXML
    private FXLabel propertiesLabel;

    /**
     * 最新负载
     */
    @FXML
    private FXTextArea payloadArea;

    /**
     * 消息历史表格
     */
    @FXML
    private ShellMqttV5MessageTableView historyTable;

    /**
     * 快速发布QoS
     */
    @FXML
    private FXComboBox<Integer> quickQos;

    /**
     * 快速发布保留
     */
    @FXML
    private FXCheckBox quickRetain;

    /**
     * 快速发布负载
     */
    @FXML
    private FXTextArea quickPayload;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        ShellMqttV5Util.applyStyle(this.getTabContent());
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        if (this.quickQos != null) {
            this.quickQos.addItems(new Integer[]{0, 1, 2});
            this.quickQos.value(0);
        }
    }

    /**
     * 初始化
     *
     * @param client 客户端
     * @param topic  主题
     */
    public void init(ShellMqttV5Client client, String topic) {
        this.client = client;
        this.topic = topic;
        if (!this.attached && client != null) {
            client.addListener(this.clientListener);
            this.attached = true;
        }
        if (this.topicTitle != null) {
            this.topicTitle.setText(topic);
        }
        this.refreshHeader();
        this.refreshFromClient();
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
        this.refreshLastMessage();
    }

    @Override
    public void onTabClosed(Event event) {
        if (this.client != null && this.attached) {
            this.client.removeListener(this.clientListener);
            this.attached = false;
        }
        super.onTabClosed(event);
    }

    /**
     * 刷新头部展示
     */
    private void refreshHeader() {
        if (this.client == null || this.stateChip == null) {
            return;
        }
        boolean subscribed = this.client.getSubscription(this.topic) != null;
        this.stateChip.setText(subscribed ? ShellI18nHelper.mqttv5Subscribed() : ShellI18nHelper.mqttv5NotSubscribed());
        this.stateChip.getStyleClass().removeAll("mqttv5-chip-receive", "mqttv5-chip-muted");
        this.stateChip.getStyleClass().add(subscribed ? "mqttv5-chip-receive" : "mqttv5-chip-muted");
        if (this.subscribeBtn != null) {
            this.subscribeBtn.setText(subscribed ? ShellI18nHelper.mqttv5Unsubscribe() : ShellI18nHelper.mqttv5Subscribe());
        }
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
        if (this.historyTable != null) {
            this.historyTable.setMessagesDesc(messages);
        }
        this.info = this.client.getTopicInfo(this.topic);
        this.refreshHeader();
        this.refreshLastMessage();
    }

    /**
     * 刷新最新消息展示
     */
    private void refreshLastMessage() {
        if (this.payloadArea == null || this.client == null) {
            return;
        }
        ShellMqttV5Message last = this.client.getLastMessage(this.topic);
        if (last == null) {
            this.lastTime.setText("");
            this.propertiesLabel.setText("");
            this.payloadArea.text("");
            return;
        }
        this.lastTime.setText(last.getDateTimeText());
        String props = ShellMqttV5Util.propertiesSummary(last);
        this.propertiesLabel.setText(props == null ? "" : props);
        String format = ShellMqttV5Util.detectFormat(last.getPayload());
        String text;
        try {
            text = ShellMqttV5Util.formatPayload(last.getPayload(), format);
        } catch (Exception ex) {
            text = last.payloadText();
        }
        this.payloadArea.text(text == null ? "" : text);
    }

    /**
     * 切换订阅状态
     */
    @FXML
    private void toggleSubscribe() {
        if (this.client == null || StringUtil.isEmpty(this.topic)) {
            return;
        }
        BackgroundService.submit(() -> {
            try {
                ShellMqttV5Subscription subscription = this.client.getSubscription(this.topic);
                if (subscription == null) {
                    this.client.subscribe(new ShellMqttV5Subscription(this.topic, 0));
                    FXUtil.runLater(() -> MessageBox.okToast(ShellI18nHelper.mqttv5Subscribed(), this.getWindow()));
                } else {
                    this.client.unsubscribe(this.topic);
                    FXUtil.runLater(() -> MessageBox.okToast(ShellI18nHelper.mqttv5Unsubscribed(), this.getWindow()));
                }
                FXUtil.runWait(this::refreshHeader);
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 打开发布页签
     */
    @FXML
    private void openPublish() {
        if (this.getTab() != null && this.getTab().getTabPane() instanceof ShellMqttV5TabPane tabPane) {
            tabPane.openPublish(this.topic);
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
     * 快速发布消息
     */
    @FXML
    private void quickPublish() {
        if (this.client == null || StringUtil.isEmpty(this.topic)) {
            return;
        }
        String payload = this.quickPayload == null ? "" : this.quickPayload.text();
        ShellMqttV5PublishRequest request = new ShellMqttV5PublishRequest();
        request.setTopic(this.topic);
        request.setPayload(payload == null ? new byte[0] : payload.getBytes(StandardCharsets.UTF_8));
        Integer qos = this.quickQos == null ? null : this.quickQos.value();
        request.setQos(qos == null ? 0 : qos);
        request.setRetained(this.quickRetain != null && this.quickRetain.isSelected());
        BackgroundService.submit(() -> {
            try {
                this.client.publish(request);
                FXUtil.runLater(() -> MessageBox.okToast(ShellI18nHelper.mqttv5OperationSuccess(), this.getWindow()));
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttV5ClientListener {

        @Override
        public void onMessage(ShellMqttV5Message message) {
            if (message == null || !StringUtil.equals(message.getTopic(), ShellMqttV5TopicTabController.this.topic)) {
                return;
            }
            FXUtil.runLater(() -> {
                if (historyTable != null) {
                    historyTable.addFirst(message);
                }
                refreshLastMessage();
                refreshHeader();
            });
        }

        @Override
        public void onSubscriptionsChanged() {
            FXUtil.runLater(ShellMqttV5TopicTabController.this::refreshHeader);
        }

        @Override
        public void onMessagesCleared() {
            FXUtil.runLater(() -> {
                if (historyTable != null) {
                    historyTable.clearMessages();
                }
                refreshLastMessage();
                refreshHeader();
            });
        }
    }
}