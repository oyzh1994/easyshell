package cn.oyzh.easyshell.dto.mqttv5;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * MQTT v5 订阅
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5Subscription {

    /**
     * 主题过滤器
     */
    private String topicFilter;

    /**
     * 请求QoS
     */
    private int qos;

    /**
     * 不回送本客户端发布的消息
     */
    private boolean noLocal;

    /**
     * 转发时保留发布端的 Retain 标记
     */
    private boolean retainAsPublished;

    /**
     * 保留消息处理方式（0=订阅时发送，1=新订阅才发送，2=不发送）
     */
    private int retainHandling;

    /**
     * 订阅标识符（null 表示不设置）
     */
    private Integer subscriptionIdentifier;

    /**
     * 服务端授予的QoS
     */
    private int grantedQos;

    /**
     * 是否已生效
     */
    private boolean active;

    /**
     * 创建时间
     */
    private long createdAt;

    /**
     * 最近订阅时间
     */
    private long updatedAt;

    /**
     * 接收消息数
     */
    private long messageCount;

    /**
     * 最近消息时间
     */
    private long lastMessageAt;

    /**
     * 最近消息主题
     */
    private String lastTopic;

    /**
     * 最近消息负载预览
     */
    private String lastPayloadPreview;

    /**
     * 构造MQTT v5订阅
     */
    public ShellMqttV5Subscription() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = this.createdAt;
    }

    /**
     * 构造MQTT v5订阅
     *
     * @param topicFilter 主题过滤器
     * @param qos         QoS
     */
    public ShellMqttV5Subscription(String topicFilter, int qos) {
        this();
        this.topicFilter = topicFilter;
        this.qos = qos;
    }

    /**
     * 获取主题过滤器
     *
     * @return 主题过滤器
     */
    public String getTopicFilter() {
        return topicFilter;
    }

    /**
     * 设置主题过滤器
     *
     * @param topicFilter 主题过滤器
     */
    public void setTopicFilter(String topicFilter) {
        this.topicFilter = topicFilter;
    }

    /**
     * 获取请求QoS
     *
     * @return 请求QoS
     */
    public int getQos() {
        return qos;
    }

    /**
     * 设置请求QoS
     *
     * @param qos 请求QoS
     */
    public void setQos(int qos) {
        this.qos = qos;
    }

    /**
     * 是否不回送本客户端发布的消息
     *
     * @return 结果
     */
    public boolean isNoLocal() {
        return noLocal;
    }

    /**
     * 设置是否不回送本客户端发布的消息
     *
     * @param noLocal 是否不回送
     */
    public void setNoLocal(boolean noLocal) {
        this.noLocal = noLocal;
    }

    /**
     * 是否保留发布端 Retain 标记
     *
     * @return 结果
     */
    public boolean isRetainAsPublished() {
        return retainAsPublished;
    }

    /**
     * 设置是否保留发布端 Retain 标记
     *
     * @param retainAsPublished 是否保留
     */
    public void setRetainAsPublished(boolean retainAsPublished) {
        this.retainAsPublished = retainAsPublished;
    }

    /**
     * 获取保留消息处理方式
     *
     * @return 保留消息处理方式
     */
    public int getRetainHandling() {
        return retainHandling;
    }

    /**
     * 设置保留消息处理方式
     *
     * @param retainHandling 保留消息处理方式
     */
    public void setRetainHandling(int retainHandling) {
        this.retainHandling = retainHandling;
    }

    /**
     * 获取订阅标识符
     *
     * @return 订阅标识符
     */
    public Integer getSubscriptionIdentifier() {
        return subscriptionIdentifier;
    }

    /**
     * 设置订阅标识符
     *
     * @param subscriptionIdentifier 订阅标识符
     */
    public void setSubscriptionIdentifier(Integer subscriptionIdentifier) {
        this.subscriptionIdentifier = subscriptionIdentifier;
    }

    /**
     * 获取服务端授予的QoS
     *
     * @return 授予的QoS
     */
    public int getGrantedQos() {
        return grantedQos;
    }

    /**
     * 设置服务端授予的QoS
     *
     * @param grantedQos 授予的QoS
     */
    public void setGrantedQos(int grantedQos) {
        this.grantedQos = grantedQos;
    }

    /**
     * 是否已生效
     *
     * @return 结果
     */
    public boolean isActive() {
        return active;
    }

    /**
     * 设置是否已生效
     *
     * @param active 是否已生效
     */
    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * 获取创建时间
     *
     * @return 创建时间
     */
    public long getCreatedAt() {
        return createdAt;
    }

    /**
     * 设置创建时间
     *
     * @param createdAt 创建时间
     */
    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * 获取最近订阅时间
     *
     * @return 最近订阅时间
     */
    public long getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 设置最近订阅时间
     *
     * @param updatedAt 最近订阅时间
     */
    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * 获取接收消息数
     *
     * @return 接收消息数
     */
    public long getMessageCount() {
        return messageCount;
    }

    /**
     * 设置接收消息数
     *
     * @param messageCount 接收消息数
     */
    public void setMessageCount(long messageCount) {
        this.messageCount = messageCount;
    }

    /**
     * 获取最近消息时间
     *
     * @return 最近消息时间
     */
    public long getLastMessageAt() {
        return lastMessageAt;
    }

    /**
     * 设置最近消息时间
     *
     * @param lastMessageAt 最近消息时间
     */
    public void setLastMessageAt(long lastMessageAt) {
        this.lastMessageAt = lastMessageAt;
    }

    /**
     * 获取最近消息主题
     *
     * @return 最近消息主题
     */
    public String getLastTopic() {
        return lastTopic;
    }

    /**
     * 设置最近消息主题
     *
     * @param lastTopic 最近消息主题
     */
    public void setLastTopic(String lastTopic) {
        this.lastTopic = lastTopic;
    }

    /**
     * 获取最近消息负载预览
     *
     * @return 最近消息负载预览
     */
    public String getLastPayloadPreview() {
        return lastPayloadPreview;
    }

    /**
     * 设置最近消息负载预览
     *
     * @param lastPayloadPreview 最近消息负载预览
     */
    public void setLastPayloadPreview(String lastPayloadPreview) {
        this.lastPayloadPreview = lastPayloadPreview;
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
     * 获取订阅状态文本
     *
     * @return 状态文本
     */
    public String getStateText() {
        return this.active ? "ON" : "OFF";
    }

    /**
     * 获取NoLocal文本
     *
     * @return 文本
     */
    public String getNoLocalText() {
        return this.noLocal ? "ON" : "OFF";
    }

    /**
     * 获取RetainAsPublished文本
     *
     * @return 文本
     */
    public String getRetainAsPublishedText() {
        return this.retainAsPublished ? "ON" : "OFF";
    }

    /**
     * 获取保留消息处理方式文本
     *
     * @return 文本
     */
    public String getRetainHandlingText() {
        return switch (this.retainHandling) {
            case ShellMqttV5Util.RETAIN_HANDLING_SEND -> ShellI18nHelper.mqttv5RetainHandlingSend();
            case ShellMqttV5Util.RETAIN_HANDLING_SEND_NEW -> ShellI18nHelper.mqttv5RetainHandlingSendNew();
            case ShellMqttV5Util.RETAIN_HANDLING_DO_NOT_SEND -> ShellI18nHelper.mqttv5RetainHandlingDoNotSend();
            default -> ShellMqttV5Util.retainHandlingLabel(this.retainHandling);
        };
    }

    /**
     * 获取订阅标识符文本
     *
     * @return 文本
     */
    public String getSubscriptionIdText() {
        return this.subscriptionIdentifier == null ? "" : this.subscriptionIdentifier.toString();
    }

    /**
     * 获取消息数量文本
     *
     * @return 文本
     */
    public String getMessageCountText() {
        return Long.toString(this.messageCount);
    }

    /**
     * 获取最近消息时间文本
     *
     * @return 文本
     */
    public String getLastTimeText() {
        return ShellMqttV5Util.formatTime(this.lastMessageAt);
    }
}