package cn.oyzh.easyshell.mqtt;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttBrokerInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttMessage;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttPublishRequest;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSessionInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSubscription;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttTopicInfo;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * MQTT LLM 工具。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMqttLLMTools implements LLMTools {

    /**
     * MQTT 客户端
     */
    private ShellMqttClient client;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellMqttClient client) {
        this.client = client;
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    @Tool(name = "mqtt_get_connection_info",
            value = "Get non-sensitive metadata for the bound MQTT connection: name, endpoint, protocol version, "
                    + "state, read-only mode, client id, counts, and capability flags. Passwords are never returned.")
    public String getConnectionInfo() {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        ShellConnect connect = this.client.getShellConnect();
        ShellMqttProtocolVersion version = ShellMqttProtocolVersion.get(connect);
        ShellMqttSessionInfo session = this.client.getSessionInfo();
        StringBuilder result = new StringBuilder();
        result.append("name: ").append(value(connect == null ? null : connect.getName())).append('\n');
        result.append("endpoint: ").append(value(this.client.getEndpoint())).append('\n');
        result.append("protocolVersion: ").append(version.getLabel()).append('\n');
        result.append("state: ").append(value(this.client.stateProperty() == null ? null : this.client.stateProperty().get())).append('\n');
        result.append("readonly: ").append(this.client.isReadonly()).append('\n');
        result.append("supportsV5Features: ").append(this.client.supportsV5Features()).append('\n');
        result.append("user: ").append(value(connect == null ? null : connect.getUser())).append('\n');
        result.append("clientId: ").append(value(session == null ? null : session.getClientId())).append('\n');
        result.append("subscriptionCount: ").append(this.client.getSubscriptions() == null ? 0 : this.client.getSubscriptions().size()).append('\n');
        result.append("topicCount: ").append(this.client.getTopicList() == null ? 0 : this.client.getTopicList().size()).append('\n');
        result.append("messageCount: ").append(this.client.getMessages() == null ? 0 : this.client.getMessages().size()).append('\n');
        result.append("receivedCount: ").append(this.client.getReceivedCount()).append('\n');
        result.append("publishedCount: ").append(this.client.getPublishedCount()).append('\n');
        result.append("brokerInfoAvailable: ").append(this.client.getBrokerInfo() != null);
        return result.toString();
    }

    /**
     * 获取会话信息
     *
     * @return 会话信息
     */
    @Tool(name = "mqtt_get_session_info",
            value = "Get MQTT session metadata: client id, protocol version, server URI, keep alive, session expiry, "
                    + "server capability limits, reconnect count, and auto-reconnect flag.")
    public String getSessionInfo() {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        try {
            ShellMqttSessionInfo session = this.client.getSessionInfo();
            if (session == null) {
                return "Session information is unavailable.";
            }
            StringBuilder result = new StringBuilder();
            result.append("clientId: ").append(value(session.getClientId())).append('\n');
            result.append("requestedClientId: ").append(value(session.getRequestedClientId())).append('\n');
            result.append("assignedClientId: ").append(value(session.getAssignedClientId())).append('\n');
            result.append("serverUri: ").append(value(session.getServerUri())).append('\n');
            result.append("protocolVersion: ").append(value(session.getProtocolVersion())).append('\n');
            result.append("sessionPresent: ").append(session.isSessionPresent()).append('\n');
            result.append("cleanStart: ").append(session.isCleanStart()).append('\n');
            result.append("sessionExpiryInterval: ").append(session.getSessionExpiryInterval()).append('\n');
            result.append("keepAlive: ").append(session.getKeepAlive()).append('\n');
            result.append("serverKeepAlive: ").append(value(session.getServerKeepAlive())).append('\n');
            result.append("receiveMaximum: ").append(value(session.getReceiveMaximum())).append('\n');
            result.append("maximumQos: ").append(value(session.getMaximumQos())).append('\n');
            result.append("retainAvailable: ").append(value(session.getRetainAvailable())).append('\n');
            result.append("maximumPacketSize: ").append(value(session.getMaximumPacketSize())).append('\n');
            result.append("topicAliasMaximum: ").append(value(session.getTopicAliasMaximum())).append('\n');
            result.append("wildcardSubscriptionAvailable: ").append(value(session.getWildcardSubscriptionAvailable())).append('\n');
            result.append("subscriptionIdentifiersAvailable: ").append(value(session.getSubscriptionIdentifiersAvailable())).append('\n');
            result.append("sharedSubscriptionAvailable: ").append(value(session.getSharedSubscriptionAvailable())).append('\n');
            result.append("responseInformation: ").append(value(session.getResponseInformation())).append('\n');
            result.append("serverReference: ").append(value(session.getServerReference())).append('\n');
            result.append("connectedAt: ").append(session.getConnectedAt()).append('\n');
            result.append("reconnectCount: ").append(session.getReconnectCount()).append('\n');
            result.append("autoReconnect: ").append(session.isAutoReconnect());
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取Broker信息
     *
     * @return Broker信息
     */
    @Tool(name = "mqtt_get_broker_info",
            value = "Get the last collected MQTT broker $SYS information: broker name/version, uptime, client counts, "
                    + "subscription/retained counts, message/byte counters, and dropped/inflight counters.")
    public String getBrokerInfo() {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        try {
            ShellMqttBrokerInfo info = this.client.getBrokerInfo();
            if (info == null) {
                return "Broker information is unavailable.";
            }
            StringBuilder result = new StringBuilder();
            result.append("name: ").append(value(info.getName())).append('\n');
            result.append("version: ").append(value(info.getVersion())).append('\n');
            result.append("uptime: ").append(value(info.getUptime())).append('\n');
            result.append("clientsConnected: ").append(value(info.getClientsConnected())).append('\n');
            result.append("clientsTotal: ").append(value(info.getClientsTotal())).append('\n');
            result.append("subscriptionsCount: ").append(value(info.getSubscriptionsCount())).append('\n');
            result.append("retainedMessages: ").append(value(info.getRetainedMessages())).append('\n');
            result.append("messagesSent: ").append(value(info.getMessagesSent())).append('\n');
            result.append("messagesReceived: ").append(value(info.getMessagesReceived())).append('\n');
            result.append("bytesSent: ").append(value(info.getBytesSent())).append('\n');
            result.append("bytesReceived: ").append(value(info.getBytesReceived())).append('\n');
            result.append("messagesInflight: ").append(value(info.getMessagesInflight())).append('\n');
            result.append("messagesDropped: ").append(value(info.getMessagesDropped())).append('\n');
            result.append("updatedAt: ").append(info.getUpdatedAt());
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 列出订阅
     *
     * @param filter     过滤
     * @param maxResults 最大数量
     * @return 订阅列表
     */
    @Tool(name = "mqtt_list_subscriptions",
            value = "List active MQTT subscriptions with topic filter, QoS/granted QoS, flags, subscription id, "
                    + "message count, last topic/time. Results can be filtered by a case-insensitive topic filter substring; "
                    + "maxResults defaults to 200 when <= 0 and is capped at 1000.")
    public String listSubscriptions(
            @P(name = "filter", value = "Optional case-insensitive topic filter substring") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        try {
            List<ShellMqttSubscription> subscriptions = this.client.getSubscriptions();
            if (CollectionUtil.isEmpty(subscriptions)) {
                return "No subscriptions.";
            }
            String query = filter == null ? "" : filter.trim().toLowerCase(Locale.ROOT);
            List<ShellMqttSubscription> matched = new ArrayList<>();
            for (ShellMqttSubscription subscription : subscriptions) {
                if (subscription == null) {
                    continue;
                }
                String topicFilter = subscription.getTopicFilter() == null ? "" : subscription.getTopicFilter();
                if (query.isBlank() || topicFilter.toLowerCase(Locale.ROOT).contains(query)) {
                    matched.add(subscription);
                }
            }
            matched.sort(Comparator.comparing(item -> item.getTopicFilter() == null ? "" : item.getTopicFilter()));
            int limit = maxResults <= 0 ? 200 : Math.min(maxResults, 1000);
            int shown = Math.min(matched.size(), limit);
            StringBuilder result = new StringBuilder();
            result.append("count: ").append(matched.size()).append('\n');
            result.append("shown: ").append(shown).append('\n');
            for (int index = 0; index < shown; index++) {
                ShellMqttSubscription subscription = matched.get(index);
                result.append("topicFilter: ").append(value(subscription.getTopicFilter()))
                        .append(" | qos: ").append(subscription.getQos())
                        .append(" | grantedQos: ").append(subscription.getGrantedQos())
                        .append(" | active: ").append(subscription.isActive())
                        .append(" | noLocal: ").append(subscription.isNoLocal())
                        .append(" | retainAsPublished: ").append(subscription.isRetainAsPublished())
                        .append(" | retainHandling: ").append(subscription.getRetainHandling())
                        .append(" | subscriptionId: ").append(value(subscription.getSubscriptionIdentifier()))
                        .append(" | messageCount: ").append(subscription.getMessageCount())
                        .append(" | lastTopic: ").append(value(subscription.getLastTopic()))
                        .append(" | lastTime: ").append(value(subscription.getLastTimeText())).append('\n');
            }
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 订阅主题
     *
     * @param topicFilter 主题过滤器
     * @param qos         QoS
     * @return 结果
     */
    @Tool(name = "mqtt_subscribe",
            value = "Subscribe to an MQTT topic filter with QoS 0-2 using default options. "
                    + "HIGH RISK: changes broker subscription state and is blocked on read-only connections.")
    public String subscribe(
            @P(name = "topicFilter", value = "MQTT topic filter, for example sensors/+/temperature") String topicFilter,
            @P(name = "qos", value = "QoS 0, 1, or 2") int qos) {
        return this.subscribe(topicFilter, qos, false, false, ShellMqttUtil.RETAIN_HANDLING_SEND);
    }

    /**
     * 订阅主题（含MQTT v5选项）
     *
     * @param topicFilter       主题过滤器
     * @param qos               QoS
     * @param noLocal           No Local
     * @param retainAsPublished Retain As Published
     * @param retainHandling    Retain Handling (0/1/2)
     * @return 结果
     */
    @Tool(name = "mqtt_subscribe_with_options",
            value = "Subscribe to an MQTT topic filter with MQTT v5 options: noLocal, retainAsPublished, and retainHandling (0, 1, or 2). "
                    + "Fails on MQTT 3.x connections. HIGH RISK: changes broker subscription state.")
    public String subscribeWithOptions(
            @P(name = "topicFilter", value = "MQTT topic filter") String topicFilter,
            @P(name = "qos", value = "QoS 0, 1, or 2") int qos,
            @P(name = "noLocal", value = "MQTT v5 No Local flag") boolean noLocal,
            @P(name = "retainAsPublished", value = "MQTT v5 Retain As Published flag") boolean retainAsPublished,
            @P(name = "retainHandling", value = "MQTT v5 Retain Handling: 0 send, 1 send if new, 2 do not send") int retainHandling) {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        if (!this.client.supportsV5Features()) {
            return "MQTT v5 subscription options are not supported by the bound protocol version.";
        }
        return this.subscribe(topicFilter, qos, noLocal, retainAsPublished, retainHandling);
    }

    /**
     * 执行订阅
     *
     * @param topicFilter       主题过滤器
     * @param qos               QoS
     * @param noLocal           No Local
     * @param retainAsPublished Retain As Published
     * @param retainHandling    Retain Handling
     * @return 结果
     */
    private String subscribe(String topicFilter, int qos, boolean noLocal,
                             boolean retainAsPublished, int retainHandling) {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        if (StringUtil.isBlank(topicFilter)) {
            return "Topic filter is required.";
        }
        if (qos < 0 || qos > 2) {
            return "QoS must be 0, 1, or 2.";
        }
        if (retainHandling < 0 || retainHandling > 2) {
            return "retainHandling must be 0, 1, or 2.";
        }
        try {
            this.checkWritable();
            ShellMqttSubscription subscription = new ShellMqttSubscription();
            subscription.setTopicFilter(topicFilter.trim());
            subscription.setQos(qos);
            subscription.setNoLocal(noLocal);
            subscription.setRetainAsPublished(retainAsPublished);
            subscription.setRetainHandling(retainHandling);
            ShellMqttSubscription result = this.client.subscribe(subscription);
            ShellMqttSubscription target = result == null ? subscription : result;
            return "topicFilter: " + value(target.getTopicFilter())
                    + "\ngrantedQos: " + target.getGrantedQos()
                    + "\nactive: " + target.isActive();
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 取消订阅
     *
     * @param topicFilter 主题过滤器
     * @return 结果
     */
    @Tool(name = "mqtt_unsubscribe",
            value = "Unsubscribe from one MQTT topic filter. HIGH RISK: changes broker subscription state "
                    + "and is blocked on read-only connections.")
    public String unsubscribe(
            @P(name = "topicFilter", value = "MQTT topic filter to remove") String topicFilter) {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        if (StringUtil.isBlank(topicFilter)) {
            return "Topic filter is required.";
        }
        try {
            this.checkWritable();
            this.client.unsubscribe(topicFilter.trim());
            return "topicFilter: " + topicFilter.trim() + "\nunsubscribed: true";
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 发布消息
     *
     * @param topic   主题
     * @param payload 负载
     * @param qos     QoS
     * @param retained 保留
     * @return 结果
     */
    @Tool(name = "mqtt_publish",
            value = "Publish one UTF-8 text payload to an MQTT topic with QoS 0-2 and retained flag. "
                    + "HIGH RISK: sends data to the broker and is blocked on read-only connections.")
    public String publish(
            @P(name = "topic", value = "MQTT topic name without wildcards") String topic,
            @P(name = "payload", value = "UTF-8 text payload; empty string for zero-length payload") String payload,
            @P(name = "qos", value = "QoS 0, 1, or 2") int qos,
            @P(name = "retained", value = "Whether the broker keeps this as a retained message") boolean retained) {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        if (StringUtil.isBlank(topic)) {
            return "Topic is required.";
        }
        if (qos < 0 || qos > 2) {
            return "QoS must be 0, 1, or 2.";
        }
        try {
            this.checkWritable();
            String targetTopic = topic.trim();
            ShellMqttUtil.validateTopicName(targetTopic);
            ShellMqttPublishRequest request = new ShellMqttPublishRequest();
            request.setTopic(targetTopic);
            request.setPayloadText(payload == null ? "" : payload);
            request.setQos(qos);
            request.setRetained(retained);
            ShellMqttMessage message = this.client.publish(request);
            StringBuilder result = new StringBuilder();
            result.append("topic: ").append(targetTopic).append('\n');
            result.append("qos: ").append(qos).append('\n');
            result.append("retained: ").append(retained).append('\n');
            result.append("payloadSize: ").append(request.getPayload() == null ? 0 : request.getPayload().length).append('\n');
            result.append("published: true");
            if (message != null && message.getId() > 0) {
                result.append('\n').append("messageId: ").append(message.getId());
            }
            return result.toString();
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 清除保留消息
     *
     * @param topic 主题
     * @return 结果
     */
    @Tool(name = "mqtt_clear_retained",
            value = "Clear the retained message of one concrete MQTT topic by publishing an empty retained message. "
                    + "HIGH RISK: modifies retained broker state and is blocked on read-only connections.")
    public String clearRetained(
            @P(name = "topic", value = "Concrete MQTT topic name without wildcards") String topic) {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        if (StringUtil.isBlank(topic)) {
            return "Topic is required.";
        }
        try {
            this.checkWritable();
            String targetTopic = topic.trim();
            ShellMqttUtil.validateTopicName(targetTopic);
            this.client.clearRetained(targetTopic);
            return "topic: " + targetTopic + "\nretainedCleared: true";
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 列出主题
     *
     * @param filter     过滤
     * @param maxResults 最大数量
     * @return 主题列表
     */
    @Tool(name = "mqtt_list_topics",
            value = "List MQTT topics seen in message history or subscribed concrete topics, with subscribed/retained flags, "
                    + "message count, last time, and last payload preview. filter is a case-insensitive topic substring; "
                    + "maxResults defaults to 200 when <= 0 and is capped at 1000.")
    public String listTopics(
            @P(name = "filter", value = "Optional case-insensitive topic substring filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        try {
            List<ShellMqttTopicInfo> topics = this.client.getTopicList();
            if (CollectionUtil.isEmpty(topics)) {
                return "No topics.";
            }
            String query = filter == null ? "" : filter.trim().toLowerCase(Locale.ROOT);
            List<ShellMqttTopicInfo> matched = new ArrayList<>();
            for (ShellMqttTopicInfo topic : topics) {
                if (topic == null) {
                    continue;
                }
                String name = topic.getTopic() == null ? "" : topic.getTopic();
                if (query.isBlank() || name.toLowerCase(Locale.ROOT).contains(query)) {
                    matched.add(topic);
                }
            }
            matched.sort(Comparator.comparing(item -> item.getTopic() == null ? "" : item.getTopic()));
            int limit = maxResults <= 0 ? 200 : Math.min(maxResults, 1000);
            int shown = Math.min(matched.size(), limit);
            StringBuilder result = new StringBuilder();
            result.append("count: ").append(matched.size()).append('\n');
            result.append("shown: ").append(shown).append('\n');
            for (int index = 0; index < shown; index++) {
                ShellMqttTopicInfo topic = matched.get(index);
                result.append("topic: ").append(value(topic.getTopic()))
                        .append(" | subscribed: ").append(topic.isSubscribed())
                        .append(" | retained: ").append(topic.isRetained())
                        .append(" | messageCount: ").append(topic.getMessageCount())
                        .append(" | lastTime: ").append(value(topic.getLastTimeText()))
                        .append(" | lastPayloadPreview: ").append(value(topic.getPayloadPreview()))
                        .append('\n');
            }
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 获取主题信息
     *
     * @param topic 主题
     * @return 主题信息
     */
    @Tool(name = "mqtt_get_topic_info",
            value = "Get one MQTT topic's summary: subscribed/retained flags, message count, last time, and last message payload preview.")
    public String getTopicInfo(
            @P(name = "topic", value = "Exact MQTT topic name") String topic) {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        if (StringUtil.isBlank(topic)) {
            return "Topic is required.";
        }
        try {
            ShellMqttTopicInfo info = this.client.getTopicInfo(topic.trim());
            if (info == null) {
                return "Topic not found: " + topic.trim();
            }
            StringBuilder result = new StringBuilder();
            result.append("topic: ").append(value(info.getTopic())).append('\n');
            result.append("subscribed: ").append(info.isSubscribed()).append('\n');
            result.append("retained: ").append(info.isRetained()).append('\n');
            result.append("messageCount: ").append(info.getMessageCount()).append('\n');
            result.append("lastTime: ").append(value(info.getLastTimeText())).append('\n');
            result.append("lastPayloadPreview: ").append(value(info.getPayloadPreview())).append('\n');
            ShellMqttMessage last = info.getLastMessage();
            if (last != null) {
                result.append("lastMessage: ").append(this.formatMessageSummary(last));
            }
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 列出消息
     *
     * @param topicFilter 主题过滤器
     * @param direction   方向
     * @param maxResults  最大数量
     * @return 消息列表
     */
    @Tool(name = "mqtt_list_messages",
            value = "List recent MQTT message history (most recent entries) including TX/RX direction, topic, QoS, flags, "
                    + "payload, and MQTT v5 properties. topicFilter supports exact topics or MQTT wildcards (empty matches all); "
                    + "direction is 'in' (RX), 'out' (TX), or empty for both; maxResults defaults to 100 when <= 0 and is capped at 500.")
    public String listMessages(
            @P(name = "topicFilter", value = "Optional exact topic or MQTT wildcard filter; empty matches all") String topicFilter,
            @P(name = "direction", value = "Optional direction filter: 'in'/'rx', 'out'/'tx', or empty for both") String direction,
            @P(name = "maxResults", value = "Maximum messages, default 100 and capped at 500") int maxResults) {
        if (this.client == null) {
            return "MQTT client is unavailable.";
        }
        try {
            List<ShellMqttMessage> source = this.client.getMessages();
            if (CollectionUtil.isEmpty(source)) {
                return "No messages.";
            }
            String filter = topicFilter == null ? "" : topicFilter.trim();
            String dir = direction == null ? "" : direction.trim().toLowerCase(Locale.ROOT);
            boolean inboundOnly = "in".equals(dir) || "rx".equals(dir) || "inbound".equals(dir);
            boolean outboundOnly = "out".equals(dir) || "tx".equals(dir) || "outbound".equals(dir);
            List<ShellMqttMessage> matched = new ArrayList<>();
            for (ShellMqttMessage message : source) {
                if (message == null) {
                    continue;
                }
                if (inboundOnly && message.isOutbound()) {
                    continue;
                }
                if (outboundOnly && !message.isOutbound()) {
                    continue;
                }
                if (!filter.isEmpty() && !this.matchesTopicFilter(filter, message.getTopic())) {
                    continue;
                }
                matched.add(message);
            }
            matched.sort(Comparator.comparingLong(ShellMqttMessage::getTimestamp));
            int limit = maxResults <= 0 ? 100 : Math.min(maxResults, 500);
            int start = Math.max(0, matched.size() - limit);
            List<ShellMqttMessage> selected = matched.subList(start, matched.size());
            StringBuilder result = new StringBuilder();
            result.append("count: ").append(matched.size()).append('\n');
            result.append("shown: ").append(selected.size()).append('\n');
            for (int index = 0; index < selected.size(); index++) {
                ShellMqttMessage message = selected.get(index);
                result.append("--- [").append(index + 1).append("] ").append(this.formatMessageSummary(message)).append('\n');
                if (StringUtil.isNotBlank(message.getTopic())) {
                    result.append("topic: ").append(message.getTopic()).append('\n');
                }
                if (StringUtil.isNotBlank(message.getPacketType())) {
                    result.append("packetType: ").append(message.getPacketType()).append('\n');
                }
                String payload = this.payloadText(message);
                if (!payload.isEmpty()) {
                    result.append("payload:\n").append(payload).append('\n');
                }
                String properties = ShellMqttUtil.propertiesSummary(message);
                if (StringUtil.isNotBlank(properties)) {
                    result.append("properties:\n").append(properties).append('\n');
                }
            }
            return this.truncate(result.toString());
        } catch (Exception ex) {
            return this.failure(ex);
        }
    }

    /**
     * 格式化消息摘要
     *
     * @param message 消息
     * @return 摘要
     */
    private String formatMessageSummary(ShellMqttMessage message) {
        return "time: " + value(message.getDateTimeText())
                + " | direction: " + message.getDirectionText()
                + " | qos: " + message.getQos()
                + " | retained: " + message.isRetained()
                + " | size: " + value(message.getSizeText());
    }

    /**
     * 获取负载文本
     *
     * @param message 消息
     * @return 负载文本
     */
    private String payloadText(ShellMqttMessage message) {
        byte[] payload = message.getPayload();
        if (payload == null || payload.length == 0) {
            return "";
        }
        String format = ShellMqttUtil.detectFormat(payload);
        String text = ShellMqttUtil.formatPayload(payload, format);
        int maxCellChars = 4096;
        if (text.length() > maxCellChars) {
            return text.substring(0, maxCellChars) + "\n... payload truncated";
        }
        return text;
    }

    /**
     * 匹配主题过滤器
     *
     * @param filter 过滤器
     * @param topic  主题
     * @return 是否匹配
     */
    private boolean matchesTopicFilter(String filter, String topic) {
        if (topic == null) {
            return false;
        }
        String value = filter;
        if (value.startsWith(ShellMqttUtil.SHARED_PREFIX)) {
            int slash = value.indexOf('/', ShellMqttUtil.SHARED_PREFIX.length());
            if (slash <= ShellMqttUtil.SHARED_PREFIX.length() || slash >= value.length() - 1) {
                return false;
            }
            value = value.substring(slash + 1);
        }
        String[] filterLevels = value.split("/", -1);
        String[] topicLevels = topic.split("/", -1);
        if (topic.startsWith("$") && ("#".equals(filterLevels[0]) || "+".equals(filterLevels[0]))) {
            return false;
        }
        int index = 0;
        while (index < filterLevels.length) {
            String level = filterLevels[index];
            if ("#".equals(level)) {
                return index == filterLevels.length - 1;
            }
            if (index >= topicLevels.length) {
                return false;
            }
            if (!"+".equals(level) && !level.equals(topicLevels[index])) {
                return false;
            }
            index++;
        }
        if (index == topicLevels.length) {
            return true;
        }
        return filterLevels.length > 0 && "#".equals(filterLevels[filterLevels.length - 1]);
    }

    /**
     * 检查可写
     */
    private void checkWritable() {
        if (this.client != null && this.client.isReadonly()) {
            throw new ShellReadonlyOperationException();
        }
    }

    /**
     * 获取值文本
     *
     * @param value 值
     * @return 文本
     */
    private String value(Object value) {
        if (value == null) {
            return "-";
        }
        String text = String.valueOf(value);
        return StringUtil.isBlank(text) ? "-" : text;
    }

    /**
     * 截断输出
     *
     * @param value 文本
     * @return 结果
     */
    private String truncate(String value) {
        if (value == null) {
            return "";
        }
        int maxChars = 64 * 1024;
        return value.length() <= maxChars ? value : value.substring(0, maxChars) + "\n... output truncated";
    }

    /**
     * 格式化异常
     *
     * @param ex 异常
     * @return 结果
     */
    private String failure(Exception ex) {
        String message = ex == null ? null : ex.getMessage();
        return "Execution failed: " + (StringUtil.isBlank(message)
                ? (ex == null ? "Unknown error" : ex.getClass().getSimpleName()) : message);
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("mqtt_tool.txt");
        String languageRule = LLMUtil.languageSystemMessage();
        String executionModeText = LLMUtil.executionSystemMessage(executionMode);
        return base + "\n\n" + languageRule + "\n\n" + executionModeText;
    }
}
