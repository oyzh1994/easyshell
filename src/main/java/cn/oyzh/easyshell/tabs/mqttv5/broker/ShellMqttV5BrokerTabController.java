package cn.oyzh.easyshell.tabs.mqttv5.broker;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.event.Event;
import javafx.fxml.FXML;

/**
 * MQTT v5 Broker监控标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5BrokerTabController extends RichTabController {

    /**
     * 客户端
     */
    private ShellMqttV5Client client;

    /**
     * 是否已监听客户端
     */
    private boolean attached;

    /**
     * 客户端监听器
     */
    private final ShellMqttV5ClientListener clientListener = new ClientListener();

    /**
     * Broker版本
     */
    @FXML
    private FXLabel version;

    /**
     * 运行时间
     */
    @FXML
    private FXLabel uptime;

    /**
     * 在线客户端
     */
    @FXML
    private FXLabel clientsConnected;

    /**
     * 客户端总数
     */
    @FXML
    private FXLabel clientsTotal;

    /**
     * 订阅总数
     */
    @FXML
    private FXLabel subscriptionsCount;

    /**
     * 保留消息数
     */
    @FXML
    private FXLabel retainedMessages;

    /**
     * 已发送消息
     */
    @FXML
    private FXLabel messagesSent;

    /**
     * 已接收消息
     */
    @FXML
    private FXLabel messagesReceived;

    /**
     * 已发送流量
     */
    @FXML
    private FXLabel bytesSent;

    /**
     * 已接收流量
     */
    @FXML
    private FXLabel bytesReceived;

    /**
     * 飞行中消息
     */
    @FXML
    private FXLabel inflight;

    /**
     * 丢弃消息
     */
    @FXML
    private FXLabel dropped;

    /**
     * 最后更新时间
     */
    @FXML
    private FXLabel updatedAt;

    /**
     * 空状态提示
     */
    @FXML
    private FXLabel emptyLabel;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        ShellMqttV5Util.applyStyle(this.getTabContent());
    }

    /**
     * 初始化
     *
     * @param client 客户端
     */
    public void init(ShellMqttV5Client client) {
        this.client = client;
        if (!this.attached && client != null) {
            client.addListener(this.clientListener);
            this.attached = true;
        }
        this.refreshBroker(client == null ? null : client.getBrokerInfo());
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
     * 刷新Broker信息
     *
     * @param info Broker信息
     */
    private void refreshBroker(ShellMqttV5BrokerInfo info) {
        if (info == null || this.version == null) {
            return;
        }
        boolean empty = info.getUpdatedAt() <= 0;
        this.emptyLabel.setVisible(empty);
        this.emptyLabel.setManaged(empty);
        this.emptyLabel.setText(empty ? ShellI18nHelper.mqttv5BrokerEmpty() : "");
        this.version.setText(this.text(info.getVersion()));
        this.uptime.setText(this.text(info.getUptime()));
        this.clientsConnected.setText(this.text(info.getClientsConnected()));
        this.clientsTotal.setText(this.text(info.getClientsTotal()));
        this.subscriptionsCount.setText(this.text(info.getSubscriptionsCount()));
        this.retainedMessages.setText(this.text(info.getRetainedMessages()));
        this.messagesSent.setText(this.text(info.getMessagesSent()));
        this.messagesReceived.setText(this.text(info.getMessagesReceived()));
        this.bytesSent.setText(info.getBytesSent() == null ? "-" : ShellMqttV5Util.formatBytes(info.getBytesSent()));
        this.bytesReceived.setText(info.getBytesReceived() == null ? "-" : ShellMqttV5Util.formatBytes(info.getBytesReceived()));
        this.inflight.setText(this.text(info.getMessagesInflight()));
        this.dropped.setText(this.text(info.getMessagesDropped()));
        this.updatedAt.setText(empty ? "" : ShellMqttV5Util.formatDateTime(info.getUpdatedAt()));
    }

    /**
     * 转换展示文本
     *
     * @param value 值
     * @return 文本
     */
    private String text(Object value) {
        return value == null ? "-" : value.toString();
    }

    /**
     * 刷新Broker信息
     */
    @FXML
    private void refreshData() {
        if (this.client != null) {
            this.client.refreshBrokerInfo();
            this.refreshBroker(this.client.getBrokerInfo());
        }
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttV5ClientListener {

        @Override
        public void onBrokerInfoChanged(ShellMqttV5BrokerInfo brokerInfo) {
            FXUtil.runLater(() -> refreshBroker(brokerInfo));
        }
    }
}