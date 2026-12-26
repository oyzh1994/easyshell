package cn.oyzh.easyshell.tabs.mqttv5.server;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5SessionInfo;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.util.Locale;

/**
 * MQTT v5 服务器标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5ServerTabController extends RichTabController {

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
     * 服务地址
     */
    @FXML
    private FXLabel endpoint;

    /**
     * 客户端ID
     */
    @FXML
    private FXLabel clientId;

    /**
     * 连接状态
     */
    @FXML
    private FXLabel state;

    /**
     * 连接时间
     */
    @FXML
    private FXLabel connectedAt;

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
     * 最后更新时间
     */
    @FXML
    private FXLabel updatedAt;

    /**
     * 空状态提示
     */
    @FXML
    private FXLabel emptyLabel;

    /**
     * 会话恢复
     */
    @FXML
    private FXLabel sessionPresent;

    /**
     * Clean Start
     */
    @FXML
    private FXLabel cleanStart;

    /**
     * 会话过期时间
     */
    @FXML
    private FXLabel sessionExpiry;

    /**
     * Keep Alive
     */
    @FXML
    private FXLabel keepAlive;

    /**
     * 最大QoS
     */
    @FXML
    private FXLabel maxQos;

    /**
     * 支持保留消息
     */
    @FXML
    private FXLabel retainAvailable;

    /**
     * 支持通配符订阅
     */
    @FXML
    private FXLabel wildcardAvailable;

    /**
     * 支持订阅标识符
     */
    @FXML
    private FXLabel subIdAvailable;

    /**
     * 支持共享订阅
     */
    @FXML
    private FXLabel sharedAvailable;

    /**
     * 接收上限
     */
    @FXML
    private FXLabel receiveMaximum;

    /**
     * 最大报文大小
     */
    @FXML
    private FXLabel maxPacketSize;

    /**
     * 主题别名上限
     */
    @FXML
    private FXLabel topicAliasMax;

    /**
     * 已接收消息数
     */
    @FXML
    private FXLabel receivedCount;

    /**
     * 已发布消息数
     */
    @FXML
    private FXLabel publishedCount;

    /**
     * 当前订阅数
     */
    @FXML
    private FXLabel subscriptionCount;

    /**
     * 在线客户端数
     */
    @FXML
    private FXLabel onlineClients;

    /**
     * 客户端总数
     */
    @FXML
    private FXLabel clientsTotal;

    /**
     * 订阅总数
     */
    @FXML
    private FXLabel brokerSubscriptions;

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
        if (client == null) {
            return;
        }
        if (this.client != null && this.client != client) {
            this.client.removeListener(this.clientListener);
            this.attached = false;
        }
        this.client = client;
        if (!this.attached) {
            client.addListener(this.clientListener);
            this.attached = true;
        }
        this.refreshAll();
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
     * 刷新全部展示
     */
    private void refreshAll() {
        this.refreshHeader();
        ShellMqttV5SessionInfo session = this.client == null ? null : this.client.getSessionInfo();
        this.refreshSession(session);
        this.refreshCounters();
        this.refreshBroker(this.client == null ? null : this.client.getBrokerInfo());
    }

    /**
     * 刷新头部信息
     */
    private void refreshHeader() {
        if (this.client == null) {
            return;
        }
        this.endpoint.text(this.client.getEndpoint());
        ShellMqttV5SessionInfo session = this.client.getSessionInfo();
        String cid = session == null ? null : (StringUtil.isNotBlank(session.getClientId()) ? session.getClientId() : session.getRequestedClientId());
        this.clientId.text(StringUtil.isBlank(cid) ? "-" : cid);
        this.state.text(this.client.isConnected() ? "CONNECTED" : "DISCONNECTED");
        this.connectedAt.text(session == null ? "-" : ShellMqttV5Util.formatDateTime(session.getConnectedAt()));
    }

    /**
     * 刷新会话信息
     *
     * @param session 会话信息
     */
    private void refreshSession(ShellMqttV5SessionInfo session) {
        if (session == null) {
            return;
        }
        this.sessionPresent.text(Boolean.toString(session.isSessionPresent()));
        this.cleanStart.text(Boolean.toString(session.isCleanStart()));
        this.sessionExpiry.text(Long.toString(session.getSessionExpiryInterval()));
        this.keepAlive.text(Integer.toString(session.getKeepAlive()));
        this.maxQos.text(session.getMaximumQos() == null ? "2" : session.getMaximumQos().toString());
        this.retainAvailable.text(this.flag(session.getRetainAvailable()));
        this.wildcardAvailable.text(this.flag(session.getWildcardSubscriptionAvailable()));
        this.subIdAvailable.text(this.flag(session.getSubscriptionIdentifiersAvailable()));
        this.sharedAvailable.text(this.flag(session.getSharedSubscriptionAvailable()));
        this.receiveMaximum.text(session.getReceiveMaximum() == null ? "-" : session.getReceiveMaximum().toString());
        this.maxPacketSize.text(session.getMaximumPacketSize() == null ? "-" : ShellMqttV5Util.formatBytes(session.getMaximumPacketSize()));
        this.topicAliasMax.text(session.getTopicAliasMaximum() == null ? "-" : session.getTopicAliasMaximum().toString());
    }

    /**
     * 转换布尔标志文本
     *
     * @param value 标志值
     * @return 文本
     */
    private String flag(Boolean value) {
        return value == null ? "-" : value.toString();
    }

    /**
     * 刷新客户端计数器
     */
    private void refreshCounters() {
        if (this.client == null) {
            return;
        }
        this.receivedCount.text(Long.toString(this.client.getReceivedCount()));
        this.publishedCount.text(Long.toString(this.client.getPublishedCount()));
        this.subscriptionCount.text(Integer.toString(this.client.getSubscriptions().size()));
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
        this.version.setText(this.versionText(info));
        this.uptime.setText(this.text(info.getUptime()));
        this.onlineClients.setText(this.text(info.getClientsConnected()));
        this.clientsTotal.setText(this.text(info.getClientsTotal()));
        this.brokerSubscriptions.setText(this.text(info.getSubscriptionsCount()));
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
     * 转换版本展示文本
     *
     * @param info Broker信息
     * @return 版本展示文本
     */
    private String versionText(ShellMqttV5BrokerInfo info) {
        String version = info.getVersion();
        String name = info.getName();
        if (StringUtil.isBlank(version)) {
            return "-";
        }
        if (StringUtil.isBlank(name) || version.toLowerCase(Locale.ROOT).contains(name.toLowerCase(Locale.ROOT))) {
            return version;
        }
        return name + " " + version;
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
     * 刷新数据
     */
    @FXML
    private void refreshData() {
        if (this.client == null) {
            return;
        }
        this.client.refreshBrokerInfo();
        this.refreshAll();
    }

    /**
     * 客户端监听器
     */
    private class ClientListener implements ShellMqttV5ClientListener {

        @Override
        public void onMessage(ShellMqttV5Message message) {
            FXUtil.runLater(ShellMqttV5ServerTabController.this::refreshCounters);
        }

        @Override
        public void onSubscriptionsChanged() {
            FXUtil.runLater(() -> {
                refreshCounters();
                refreshHeader();
            });
        }

        @Override
        public void onSessionChanged(ShellMqttV5SessionInfo sessionInfo) {
            FXUtil.runLater(() -> {
                refreshHeader();
                refreshSession(sessionInfo);
            });
        }

        @Override
        public void onBrokerInfoChanged(ShellMqttV5BrokerInfo brokerInfo) {
            FXUtil.runLater(() -> refreshBroker(brokerInfo));
        }

        @Override
        public void onConnected(boolean reconnect) {
            FXUtil.runLater(ShellMqttV5ServerTabController.this::refreshHeader);
        }

        @Override
        public void onDisconnected(int reasonCode, String reason) {
            FXUtil.runLater(ShellMqttV5ServerTabController.this::refreshHeader);
        }

        @Override
        public void onMessagesCleared() {
            FXUtil.runLater(ShellMqttV5ServerTabController.this::refreshCounters);
        }
    }
}