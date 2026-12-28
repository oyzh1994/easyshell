package cn.oyzh.easyshell.tabs.mqtt.server;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttBrokerInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttInfoItem;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSessionInfo;
import cn.oyzh.easyshell.mqtt.ShellMqttClient;
import cn.oyzh.easyshell.mqtt.ShellMqttUtil;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * MQTT 服务信息标签页控制器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttServerInfoTabController extends SubTabController {

    /**
     * 服务信息表格
     */
    @FXML
    private FXTableView<ShellMqttInfoItem> infoTable;

    /**
     * MQTT 5.0 专属信息行
     */
    private static final Set<String> V5_ONLY_KEYS = Set.of("sessionExpiry", "maxQos", "retainAvailable",
            "wildcardAvailable", "subIdAvailable", "sharedAvailable", "receiveMaximum", "maxPacketSize",
            "topicAliasMax");

    /**
     * 服务信息行
     */
    private final Map<String, ShellMqttInfoItem> infoItems = new LinkedHashMap<>();

    /**
     * 当前是否展示 MQTT 5.0 专属信息行
     */
    private Boolean v5Protocol;

    @Override
    public ShellMqttServerTabController parent() {
        return (ShellMqttServerTabController) super.parent();
    }

    /**
     * 初始化服务信息表格
     */
    private void initInfoTable() {
        if (this.infoTable == null || !this.infoItems.isEmpty()) {
            return;
        }
        this.addInfoRow("endpoint", this.i18nText("shell.mqtt.home.endpoint"));
        this.addInfoRow("clientId", this.i18nText("shell.mqtt.server.clientId"));
        this.addInfoRow("state", this.i18nText("shell.mqtt.server.state"));
        this.addInfoRow("connectedAt", this.i18nText("shell.mqtt.server.connectedAt"));
        this.addInfoRow("version", this.i18nText("shell.mqtt.broker.version"));
        this.addInfoRow("uptime", this.i18nText("shell.mqtt.broker.uptime"));
        this.addInfoRow("updatedAt", this.i18nText("shell.mqtt.broker.updatedAt"));
        this.addInfoRow("sessionPresent", this.i18nText("shell.mqtt.home.sessionPresent"));
        this.addInfoRow("cleanStart", this.i18nText("shell.mqtt.home.cleanStart"));
        this.addInfoRow("sessionExpiry", this.i18nText("shell.mqtt.home.sessionExpiry"));
        this.addInfoRow("keepAlive", this.i18nText("shell.mqtt.home.keepAlive"));
        this.addInfoRow("maxQos", this.i18nText("shell.mqtt.home.maxQos"));
        this.addInfoRow("retainAvailable", this.i18nText("shell.mqtt.home.retainAvailable"));
        this.addInfoRow("wildcardAvailable", this.i18nText("shell.mqtt.home.wildcardAvailable"));
        this.addInfoRow("subIdAvailable", this.i18nText("shell.mqtt.home.subIdAvailable"));
        this.addInfoRow("sharedAvailable", this.i18nText("shell.mqtt.home.sharedAvailable"));
        this.addInfoRow("receiveMaximum", this.i18nText("shell.mqtt.home.receiveMaximum"));
        this.addInfoRow("maxPacketSize", this.i18nText("shell.mqtt.home.maxPacketSize"));
        this.addInfoRow("topicAliasMax", this.i18nText("shell.mqtt.home.topicAliasMax"));
        this.addInfoRow("receivedCount", this.i18nText("shell.mqtt.home.received"));
        this.addInfoRow("publishedCount", this.i18nText("shell.mqtt.home.published"));
        this.addInfoRow("subscriptionCount", this.i18nText("shell.mqtt.home.subscriptions"));
        this.addInfoRow("onlineClients", this.i18nText("shell.mqtt.broker.clientsConnected"));
        this.addInfoRow("clientsTotal", this.i18nText("shell.mqtt.broker.clientsTotal"));
        this.addInfoRow("brokerSubscriptions", this.i18nText("shell.mqtt.broker.subscriptions"));
        this.addInfoRow("retainedMessages", this.i18nText("shell.mqtt.broker.retained"));
        this.addInfoRow("messagesSent", this.i18nText("shell.mqtt.broker.messagesSent"));
        this.addInfoRow("messagesReceived", this.i18nText("shell.mqtt.broker.messagesReceived"));
        this.addInfoRow("bytesSent", this.i18nText("shell.mqtt.broker.bytesSent"));
        this.addInfoRow("bytesReceived", this.i18nText("shell.mqtt.broker.bytesReceived"));
        this.addInfoRow("inflight", this.i18nText("shell.mqtt.broker.inflight"));
        this.addInfoRow("dropped", this.i18nText("shell.mqtt.broker.dropped"));
        this.infoTable.setItem(new ArrayList<>(this.infoItems.values()));
    }

    /**
     * 添加服务信息行
     *
     * @param key  键
     * @param name 名称
     */
    private void addInfoRow(String key, String name) {
        this.infoItems.put(key, new ShellMqttInfoItem(name, "-"));
    }

    /**
     * 设置服务信息值
     *
     * @param key   键
     * @param value 值
     */
    private void setInfoValue(String key, String value) {
        ShellMqttInfoItem item = this.infoItems.get(key);
        if (item != null) {
            item.setValue(StringUtil.isBlank(value) ? "-" : value);
        }
    }

    /**
     * 按协议版本调整信息行
     *
     * @param v5 是否支持 MQTT 5.0 专属能力
     */
    private void applyProtocol(boolean v5) {
        ShellMqttInfoItem cleanStartItem = this.infoItems.get("cleanStart");
        if (cleanStartItem != null) {
            cleanStartItem.setName(this.i18nText(v5 ? "shell.mqtt.home.cleanStart" : "shell.mqtt.cleanSession"));
        }
        if (this.v5Protocol != null && this.v5Protocol == v5) {
            return;
        }
        this.v5Protocol = v5;
        ArrayList<ShellMqttInfoItem> items = new ArrayList<>();
        for (Map.Entry<String, ShellMqttInfoItem> entry : this.infoItems.entrySet()) {
            if (v5 || !V5_ONLY_KEYS.contains(entry.getKey())) {
                items.add(entry.getValue());
            }
        }
        this.infoTable.setItem(items);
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
    public void updateHeader(ShellMqttClient client) {
        this.initInfoTable();
        this.applyProtocol(client != null && client.supportsV5Features());
        if (client == null) {
            this.setInfoValue("endpoint", "-");
            this.setInfoValue("clientId", "-");
            this.setInfoValue("state", "-");
            this.setInfoValue("connectedAt", "-");
            return;
        }
        this.setInfoValue("endpoint", client.getEndpoint());
        ShellMqttSessionInfo session = client.getSessionInfo();
        String cid = session == null ? null : (StringUtil.isNotBlank(session.getClientId()) ? session.getClientId() : session.getRequestedClientId());
        this.setInfoValue("clientId", cid);
        this.setInfoValue("state", client.isConnected() ? "CONNECTED" : "DISCONNECTED");
        this.setInfoValue("connectedAt", session == null ? "-" : ShellMqttUtil.formatDateTime(session.getConnectedAt()));
    }

    /**
     * 更新会话信息
     *
     * @param session 会话信息
     */
    public void updateSession(ShellMqttSessionInfo session) {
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
        this.setInfoValue("maxPacketSize", session.getMaximumPacketSize() == null ? "-" : ShellMqttUtil.formatBytes(session.getMaximumPacketSize()));
        this.setInfoValue("topicAliasMax", this.text(session.getTopicAliasMaximum()));
    }

    /**
     * 更新客户端计数器
     *
     * @param client 客户端
     */
    public void updateCounters(ShellMqttClient client) {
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
    public void updateBroker(ShellMqttBrokerInfo info) {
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
        this.setInfoValue("updatedAt", empty ? "-" : ShellMqttUtil.formatDateTime(info.getUpdatedAt()));
        this.setInfoValue("onlineClients", this.text(info.getClientsConnected()));
        this.setInfoValue("clientsTotal", this.text(info.getClientsTotal()));
        this.setInfoValue("brokerSubscriptions", this.text(info.getSubscriptionsCount()));
        this.setInfoValue("retainedMessages", this.text(info.getRetainedMessages()));
        this.setInfoValue("messagesSent", this.text(info.getMessagesSent()));
        this.setInfoValue("messagesReceived", this.text(info.getMessagesReceived()));
        this.setInfoValue("bytesSent", info.getBytesSent() == null ? "-" : ShellMqttUtil.formatBytes(info.getBytesSent()));
        this.setInfoValue("bytesReceived", info.getBytesReceived() == null ? "-" : ShellMqttUtil.formatBytes(info.getBytesReceived()));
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
    private String versionText(ShellMqttBrokerInfo info) {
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