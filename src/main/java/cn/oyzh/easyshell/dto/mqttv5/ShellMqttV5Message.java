package cn.oyzh.easyshell.dto.mqttv5;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * MQTT v5 消息
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5Message {

    /**
     * 负载格式：未指定
     */
    public static final int PAYLOAD_FORMAT_UNSPECIFIED = -1;

    /**
     * 负载格式：字节
     */
    public static final int PAYLOAD_FORMAT_BYTES = 0;

    /**
     * 负载格式：UTF-8
     */
    public static final int PAYLOAD_FORMAT_UTF8 = 1;

    /**
     * 报文类型：CONNECT
     */
    public static final String PACKET_TYPE_CONNECT = "CONNECT";

    /**
     * 报文类型：CONNACK
     */
    public static final String PACKET_TYPE_CONNACK = "CONNACK";

    /**
     * 报文类型：PUBLISH
     */
    public static final String PACKET_TYPE_PUBLISH = "PUBLISH";

    /**
     * 报文类型：PUBACK
     */
    public static final String PACKET_TYPE_PUBACK = "PUBACK";

    /**
     * 报文类型：PUBREC
     */
    public static final String PACKET_TYPE_PUBREC = "PUBREC";

    /**
     * 报文类型：PUBREL
     */
    public static final String PACKET_TYPE_PUBREL = "PUBREL";

    /**
     * 报文类型：PUBCOMP
     */
    public static final String PACKET_TYPE_PUBCOMP = "PUBCOMP";

    /**
     * 报文类型：SUBSCRIBE
     */
    public static final String PACKET_TYPE_SUBSCRIBE = "SUBSCRIBE";

    /**
     * 报文类型：SUBACK
     */
    public static final String PACKET_TYPE_SUBACK = "SUBACK";

    /**
     * 报文类型：UNSUBSCRIBE
     */
    public static final String PACKET_TYPE_UNSUBSCRIBE = "UNSUBSCRIBE";

    /**
     * 报文类型：UNSUBACK
     */
    public static final String PACKET_TYPE_UNSUBACK = "UNSUBACK";

    /**
     * 报文类型：PINGREQ
     */
    public static final String PACKET_TYPE_PINGREQ = "PINGREQ";

    /**
     * 报文类型：PINGRESP
     */
    public static final String PACKET_TYPE_PINGRESP = "PINGRESP";

    /**
     * 报文类型：DISCONNECT
     */
    public static final String PACKET_TYPE_DISCONNECT = "DISCONNECT";

    /**
     * 报文类型：AUTH
     */
    public static final String PACKET_TYPE_AUTH = "AUTH";

    /**
     * MQTT v5 控制报文类型（CONNECT~AUTH，固定15种）
     */
    public static final String[] PACKET_TYPES = {
            PACKET_TYPE_CONNECT, PACKET_TYPE_CONNACK, PACKET_TYPE_PUBLISH, PACKET_TYPE_PUBACK,
            PACKET_TYPE_PUBREC, PACKET_TYPE_PUBREL, PACKET_TYPE_PUBCOMP, PACKET_TYPE_SUBSCRIBE,
            PACKET_TYPE_SUBACK, PACKET_TYPE_UNSUBSCRIBE, PACKET_TYPE_UNSUBACK, PACKET_TYPE_PINGREQ,
            PACKET_TYPE_PINGRESP, PACKET_TYPE_DISCONNECT, PACKET_TYPE_AUTH
    };

    /**
     * 消息序号
     */
    private long id;

    /**
     * 报文类型
     */
    private String packetType = PACKET_TYPE_PUBLISH;

    /**
     * 主题
     */
    private String topic;

    /**
     * 负载
     */
    private byte[] payload;

    /**
     * QoS
     */
    private int qos;

    /**
     * 是否保留消息
     */
    private boolean retained;

    /**
     * 是否重复投递
     */
    private boolean duplicate;

    /**
     * 报文标识
     */
    private int packetId;

    /**
     * 时间戳（毫秒）
     */
    private long timestamp;

    /**
     * 是否为本客户端发布（true=发布，false=接收）
     */
    private boolean outbound;

    /**
     * 负载格式指示（-1未指定，0字节，1UTF-8）
     */
    private int payloadFormat = PAYLOAD_FORMAT_UNSPECIFIED;

    /**
     * 内容类型
     */
    private String contentType;

    /**
     * 响应主题
     */
    private String responseTopic;

    /**
     * 关联数据
     */
    private byte[] correlationData;

    /**
     * 消息过期时间（秒）
     */
    private Long messageExpiryInterval;

    /**
     * 订阅标识符列表
     */
    private List<Integer> subscriptionIdentifiers;

    /**
     * 主题别名
     */
    private Integer topicAlias;

    /**
     * 用户属性
     */
    private List<ShellMqttV5UserProperty> userProperties;

    /**
     * 获取消息序号
     *
     * @return 消息序号
     */
    public long getId() {
        return id;
    }

    /**
     * 设置消息序号
     *
     * @param id 消息序号
     */
    public void setId(long id) {
        this.id = id;
    }

    /**
     * 获取报文类型
     *
     * @return 报文类型
     */
    public String getPacketType() {
        return packetType;
    }

    /**
     * 设置报文类型
     *
     * @param packetType 报文类型
     */
    public void setPacketType(String packetType) {
        this.packetType = packetType;
    }

    /**
     * 获取主题
     *
     * @return 主题
     */
    public String getTopic() {
        return topic;
    }

    /**
     * 设置主题
     *
     * @param topic 主题
     */
    public void setTopic(String topic) {
        this.topic = topic;
    }

    /**
     * 获取负载
     *
     * @return 负载
     */
    public byte[] getPayload() {
        return payload;
    }

    /**
     * 设置负载
     *
     * @param payload 负载
     */
    public void setPayload(byte[] payload) {
        this.payload = payload;
    }

    /**
     * 获取负载文本（UTF-8）
     *
     * @return 负载文本
     */
    public String payloadText() {
        return this.payload == null ? "" : new String(this.payload, StandardCharsets.UTF_8);
    }

    /**
     * 获取负载字节数
     *
     * @return 字节数
     */
    public int payloadSize() {
        return this.payload == null ? 0 : this.payload.length;
    }

    /**
     * 获取QoS
     *
     * @return QoS
     */
    public int getQos() {
        return qos;
    }

    /**
     * 设置QoS
     *
     * @param qos QoS
     */
    public void setQos(int qos) {
        this.qos = qos;
    }

    /**
     * 是否保留消息
     *
     * @return 结果
     */
    public boolean isRetained() {
        return retained;
    }

    /**
     * 设置是否保留消息
     *
     * @param retained 是否保留消息
     */
    public void setRetained(boolean retained) {
        this.retained = retained;
    }

    /**
     * 是否重复投递
     *
     * @return 结果
     */
    public boolean isDuplicate() {
        return duplicate;
    }

    /**
     * 设置是否重复投递
     *
     * @param duplicate 是否重复投递
     */
    public void setDuplicate(boolean duplicate) {
        this.duplicate = duplicate;
    }

    /**
     * 获取报文标识
     *
     * @return 报文标识
     */
    public int getPacketId() {
        return packetId;
    }

    /**
     * 设置报文标识
     *
     * @param packetId 报文标识
     */
    public void setPacketId(int packetId) {
        this.packetId = packetId;
    }

    /**
     * 获取时间戳
     *
     * @return 时间戳
     */
    public long getTimestamp() {
        return timestamp;
    }

    /**
     * 设置时间戳
     *
     * @param timestamp 时间戳
     */
    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    /**
     * 是否为本客户端发布
     *
     * @return 结果
     */
    public boolean isOutbound() {
        return outbound;
    }

    /**
     * 设置是否为本客户端发布
     *
     * @param outbound 是否为本客户端发布
     */
    public void setOutbound(boolean outbound) {
        this.outbound = outbound;
    }

    /**
     * 获取负载格式指示
     *
     * @return 负载格式指示
     */
    public int getPayloadFormat() {
        return payloadFormat;
    }

    /**
     * 设置负载格式指示
     *
     * @param payloadFormat 负载格式指示
     */
    public void setPayloadFormat(int payloadFormat) {
        this.payloadFormat = payloadFormat;
    }

    /**
     * 获取内容类型
     *
     * @return 内容类型
     */
    public String getContentType() {
        return contentType;
    }

    /**
     * 设置内容类型
     *
     * @param contentType 内容类型
     */
    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    /**
     * 获取响应主题
     *
     * @return 响应主题
     */
    public String getResponseTopic() {
        return responseTopic;
    }

    /**
     * 设置响应主题
     *
     * @param responseTopic 响应主题
     */
    public void setResponseTopic(String responseTopic) {
        this.responseTopic = responseTopic;
    }

    /**
     * 获取关联数据
     *
     * @return 关联数据
     */
    public byte[] getCorrelationData() {
        return correlationData;
    }

    /**
     * 设置关联数据
     *
     * @param correlationData 关联数据
     */
    public void setCorrelationData(byte[] correlationData) {
        this.correlationData = correlationData;
    }

    /**
     * 获取消息过期时间（秒）
     *
     * @return 消息过期时间
     */
    public Long getMessageExpiryInterval() {
        return messageExpiryInterval;
    }

    /**
     * 设置消息过期时间（秒）
     *
     * @param messageExpiryInterval 消息过期时间
     */
    public void setMessageExpiryInterval(Long messageExpiryInterval) {
        this.messageExpiryInterval = messageExpiryInterval;
    }

    /**
     * 获取订阅标识符列表
     *
     * @return 订阅标识符列表
     */
    public List<Integer> getSubscriptionIdentifiers() {
        return subscriptionIdentifiers;
    }

    /**
     * 设置订阅标识符列表
     *
     * @param subscriptionIdentifiers 订阅标识符列表
     */
    public void setSubscriptionIdentifiers(List<Integer> subscriptionIdentifiers) {
        this.subscriptionIdentifiers = subscriptionIdentifiers == null ? null
                : Collections.unmodifiableList(new ArrayList<>(subscriptionIdentifiers));
    }

    /**
     * 获取主题别名
     *
     * @return 主题别名
     */
    public Integer getTopicAlias() {
        return topicAlias;
    }

    /**
     * 设置主题别名
     *
     * @param topicAlias 主题别名
     */
    public void setTopicAlias(Integer topicAlias) {
        this.topicAlias = topicAlias;
    }

    /**
     * 获取用户属性
     *
     * @return 用户属性
     */
    public List<ShellMqttV5UserProperty> getUserProperties() {
        return userProperties;
    }

    /**
     * 设置用户属性
     *
     * @param userProperties 用户属性
     */
    public void setUserProperties(List<ShellMqttV5UserProperty> userProperties) {
        this.userProperties = userProperties == null ? null
                : Collections.unmodifiableList(new ArrayList<>(userProperties));
    }

    /**
     * 是否包含扩展属性
     *
     * @return 结果
     */
    public boolean hasProperties() {
        return this.payloadFormat != PAYLOAD_FORMAT_UNSPECIFIED
                || (this.contentType != null && !this.contentType.isEmpty())
                || (this.responseTopic != null && !this.responseTopic.isEmpty())
                || (this.correlationData != null && this.correlationData.length > 0)
                || this.messageExpiryInterval != null
                || (this.subscriptionIdentifiers != null && !this.subscriptionIdentifiers.isEmpty())
                || this.topicAlias != null
                || (this.userProperties != null && !this.userProperties.isEmpty());
    }

    /**
     * 获取消息时间文本（时分秒毫秒）
     *
     * @return 时间文本
     */
    public String getTimeText() {
        return ShellMqttV5Util.formatTime(this.timestamp);
    }

    /**
     * 获取消息完整时间文本
     *
     * @return 时间文本
     */
    public String getDateTimeText() {
        return ShellMqttV5Util.formatDateTime(this.timestamp);
    }

    /**
     * 获取消息方向文本（TX为发布，RX为接收）
     *
     * @return 方向文本
     */
    public String getDirectionText() {
        return this.outbound ? "TX" : "RX";
    }

    /**
     * 获取QoS文本
     *
     * @return QoS文本
     */
    public String getQosText() {
        return ShellMqttV5Util.qosLabel(this.qos);
    }

    /**
     * 获取保留标识文本
     *
     * @return 保留标识文本
     */
    public String getRetainedText() {
        return this.retained ? "RETAIN" : "";
    }

    /**
     * 获取负载预览文本
     *
     * @return 负载预览
     */
    public String getPayloadPreview() {
        return ShellMqttV5Util.payloadPreview(this.payload, 160);
    }

    /**
     * 获取负载大小文本
     *
     * @return 大小文本
     */
    public String getSizeText() {
        return ShellMqttV5Util.formatBytes(this.payloadSize());
    }

    /**
     * 获取扩展属性摘要
     *
     * @return 属性摘要
     */
    public String getPropertiesText() {
        return ShellMqttV5Util.propertiesSummary(this);
    }
}