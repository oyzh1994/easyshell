package cn.oyzh.easyshell.tabs.mqttv5.server;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5InfoItem;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5SessionInfo;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * MQTT v5 服务信息标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5ServerInfoTabController extends SubTabController {

    /**
     * 服务信息表格
     */
    @FXML
    private FXTableView<ShellMqttV5InfoItem> infoTable;

    /**
     * 服务信息行
     */
    private final Map<String, ShellMqttV5InfoItem> infoItems = new LinkedHashMap<>();

    @Override
    public ShellMqttV5ServerTabController parent() {
        return (ShellMqttV5ServerTabController) super.parent();
    }

    /**
     * 初始化服务信息表格
     */
    private void initInfoTable() {
        if (this.infoTable == null || !this.infoItems.isEmpty()) {
            return;
        }
        this.addInfoRow("endpoint", this.i18nText("shell.mqttv5.home.endpoint"));
        this.addInfoRow("clientId", this.i18nText("shell.mqttv5.server.clientId"));
        this.addInfoRow("state", this.i18nText("shell.mqttv5.server.state"));
        this.addInfoRow("connectedAt", this.i18nText("shell.mqttv5.server.connectedAt"));
        this.addInfoRow("version", this.i18nText("shell.mqttv5.broker.version"));
        this.addInfoRow("uptime", this.i18nText("shell.mqttv5.broker.uptime"));
        this.addInfoRow("updatedAt", this.i18nText("shell.mqttv5.broker.updatedAt"));
        this.addInfoRow("sessionPresent", this.i18nText("shell.mqttv5.home.sessionPresent"));
        this.addInfoRow("cleanStart", this.i18nText("shell.mqttv5.home.cleanStart"));
        this.addInfoRow("sessionExpiry", this.i18nText("shell.mqttv5.home.sessionExpiry"));
        this.addInfoRow("keepAlive", this.i18nText("shell.mqttv5.home.keepAlive"));
        this.addInfoRow("maxQos", this.i18nText("shell.mqttv5.home.maxQos"));
        this.addInfoRow("retainAvailable", this.i18nText("shell.mqttv5.home.retainAvailable"));
        this.addInfoRow("wildcardAvailable", this.i18nText("shell.mqttv5.home.wildcardAvailable"));
        this.addInfoRow("subIdAvailable", this.i18nText("shell.mqttv5.home.subIdAvailable"));
        this.addInfoRow("sharedAvailable", this.i18nText("shell.mqttv5.home.sharedAvailable"));
        this.addInfoRow("receiveMaximum", this.i18nText("shell.mqttv5.home.receiveMaximum"));
        this.addInfoRow("maxPacketSize", this.i18nText("shell.mqttv5.home.maxPacketSize"));
        this.addInfoRow("topicAliasMax", this.i18nText("shell.mqttv5.home.topicAliasMax"));
        this.addInfoRow("receivedCount", this.i18nText("shell.mqttv5.home.received"));
        this.addInfoRow("publishedCount", this.i18nText("shell.mqttv5.home.published"));
        this.addInfoRow("subscriptionCount", this.i18nText("shell.mqttv5.home.subscriptions"));
        this.addInfoRow("onlineClients", this.i18nText("shell.mqttv5.broker.clientsConnected"));
        this.addInfoRow("clientsTotal", this.i18nText("shell.mqttv5.broker.clientsTotal"));
        this.addInfoRow("brokerSubscriptions", this.i18nText("shell.mqttv5.broker.subscriptions"));
        this.addInfoRow("retainedMessages", this.i18nText("shell.mqttv5.broker.retained"));
        this.addInfoRow("messagesSent", this.i18nText("shell.mqttv5.broker.messagesSent"));
        this.addInfoRow("messagesReceived", this.i18nText("shell.mqttv5.broker.messagesReceived"));
        this.addInfoRow("bytesSent", this.i18nText("shell.mqttv5.broker.bytesSent"));
        this.addInfoRow("bytesReceived", this.i18nText("shell.mqttv5.broker.bytesReceived"));
        this.addInfoRow("inflight", this.i18nText("shell.mqttv5.broker.inflight"));
        this.addInfoRow("dropped", this.i18nText("shell.mqttv5.broker.dropped"));
        this.infoTable.setItem(new ArrayList<>(this.infoItems.values()));
    }

    /**
     * 添加服务信息行
     *
     * @param key  键
     * @param name 名称
     */
    private void addInfoRow(String key, String name) {
        this.infoItems.put(key, new ShellMqttV5InfoItem(name, "-"));
    }

    /**
     * 设置服务信息值
     *
     * @param key   键
     * @param value 值
     */
    private void setInfoValue(String key, String value) {
        ShellMqttV5InfoItem item = this.infoItems.get(key);
        if (item != null) {
            item.setValue(StringUtil.isBlank(value) ? "-" : value);
        }
    }

    /**
     * 获取国际化文本
     *
     * @param key 键
     * @return 文本
     */
    private String i18nText(String key) {
        return I18nResourceBundle.i18nString(key);
    }

    /**
     * 更新头部信息
     *
     * @param client 客户端
     */
    public void updateHeader(ShellMqttV5Client client) {
        this.initInfoTable();
        if (client == null) {
            this.setInfoValue("endpoint", "-");
            this.setInfoValue("clientId", "-");
            this.setInfoValue("state", "-");
            this.setInfoValue("connectedAt", "-");
            return;
        }
        this.setInfoValue("endpoint", client.getEndpoint());
        ShellMqttV5SessionInfo session = client.getSessionInfo();
        String cid = session == null ? null : (StringUtil.isNotBlank(session.getClientId()) ? session.getClientId() : session.getRequestedClientId());
        this.setInfoValue("clientId", cid);
        this.setInfoValue("state", client.isConnected() ? "CONNECTED" : "DISCONNECTED");
        this.setInfoValue("connectedAt", session == null ? "-" : ShellMqttV5Util.formatDateTime(session.getConnectedAt()));
    }

    /**
     * 更新会话信息
     *
     * @param session 会话信息
     */
    public void updateSession(ShellMqttV5SessionInfo session) {
        this.initInfoTable();
        if (session == null) {
            this.setInfoValue("sessionPresent", "-");
            this.setInfoValue("cleanStart", "-");
            this.setInfoValue("sessionExpiry", "-");
            this.setInfoValue("keepAlive", "-");
            this.setInfoValue("maxQos", "-");
            this.setInfoValue("retainAvailable", "-");
            this.setInfoValue("wildcardAvailable", "-");
            this.setInfoValue("subIdAvailable", "-");
            this.setInfoValue("sharedAvailable", "-");
            this.setInfoValue("receiveMaximum", "-");
            this.setInfoValue("maxPacketSize", "-");
            this.setInfoValue("topicAliasMax", "-");
            return;
        }
        this.setInfoValue("sessionPresent", Boolean.toString(session.isSessionPresent()));
        this.setInfoValue("cleanStart", Boolean.toString(session.isCleanStart()));
        this.setInfoValue("sessionExpiry", Long.toString(session.getSessionExpiryInterval()));
        this.setInfoValue("keepAlive", Integer.toString(session.getKeepAlive()));
        this.setInfoValue("maxQos", session.getMaximumQos() == null ? "2" : session.getMaximumQos().toString());
        this.setInfoValue("retainAvailable", this.flag(session.getRetainAvailable()));
        this.setInfoValue("wildcardAvailable", this.flag(session.getWildcardSubscriptionAvailable()));
        this.setInfoValue("subIdAvailable", this.flag(session.getSubscriptionIdentifiersAvailable()));
        this.setInfoValue("sharedAvailable", this.flag(session.getSharedSubscriptionAvailable()));
        this.setInfoValue("receiveMaximum", this.text(session.getReceiveMaximum()));
        this.setInfoValue("maxPacketSize", session.getMaximumPacketSize() == null ? "-" : ShellMqttV5Util.formatBytes(session.getMaximumPacketSize()));
        this.setInfoValue("topicAliasMax", this.text(session.getTopicAliasMaximum()));
    }

    /**
     * 更新客户端计数器
     *
     * @param client 客户端
     */
    public void updateCounters(ShellMqttV5Client client) {
        this.initInfoTable();
        if (client == null) {
            this.setInfoValue("receivedCount", "-");
            this.setInfoValue("publishedCount", "-");
            this.setInfoValue("subscriptionCount", "-");
            return;
        }
        this.setInfoValue("receivedCount", Long.toString(client.getReceivedCount()));
        this.setInfoValue("publishedCount", Long.toString(client.getPublishedCount()));
        this.setInfoValue("subscriptionCount", Integer.toString(client.getSubscriptions().size()));
    }

    /**
     * 更新Broker信息
     *
     * @param info Broker信息
     */
    public void updateBroker(ShellMqttV5BrokerInfo info) {
        this.initInfoTable();
        if (info == null) {
            this.setInfoValue("version", "-");
            this.setInfoValue("uptime", "-");
            this.setInfoValue("updatedAt", "-");
            this.setInfoValue("onlineClients", "-");
            this.setInfoValue("clientsTotal", "-");
            this.setInfoValue("brokerSubscriptions", "-");
            this.setInfoValue("retainedMessages", "-");
            this.setInfoValue("messagesSent", "-");
            this.setInfoValue("messagesReceived", "-");
            this.setInfoValue("bytesSent", "-");
            this.setInfoValue("bytesReceived", "-");
            this.setInfoValue("inflight", "-");
            this.setInfoValue("dropped", "-");
            return;
        }
        boolean empty = info.getUpdatedAt() <= 0;
        this.setInfoValue("version", this.versionText(info));
        this.setInfoValue("uptime", this.text(info.getUptime()));
        this.setInfoValue("updatedAt", empty ? "-" : ShellMqttV5Util.formatDateTime(info.getUpdatedAt()));
        this.setInfoValue("onlineClients", this.text(info.getClientsConnected()));
        this.setInfoValue("clientsTotal", this.text(info.getClientsTotal()));
        this.setInfoValue("brokerSubscriptions", this.text(info.getSubscriptionsCount()));
        this.setInfoValue("retainedMessages", this.text(info.getRetainedMessages()));
        this.setInfoValue("messagesSent", this.text(info.getMessagesSent()));
        this.setInfoValue("messagesReceived", this.text(info.getMessagesReceived()));
        this.setInfoValue("bytesSent", info.getBytesSent() == null ? "-" : ShellMqttV5Util.formatBytes(info.getBytesSent()));
        this.setInfoValue("bytesReceived", info.getBytesReceived() == null ? "-" : ShellMqttV5Util.formatBytes(info.getBytesReceived()));
        this.setInfoValue("inflight", this.text(info.getMessagesInflight()));
        this.setInfoValue("dropped", this.text(info.getMessagesDropped()));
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
}