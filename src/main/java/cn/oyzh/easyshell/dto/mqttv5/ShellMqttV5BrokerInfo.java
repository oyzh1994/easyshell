package cn.oyzh.easyshell.dto.mqttv5;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * MQTT Broker 信息（来源于 $SYS 统计主题）
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5BrokerInfo {

    /**
     * 原始 $SYS 键值（主题后缀 -> 值）
     */
    private final Map<String, String> rawValues = new LinkedHashMap<>();

    /**
     * 名称
     */
    private String name;

    /**
     * 版本
     */
    private String version;

    /**
     * 运行时间描述
     */
    private String uptime;

    /**
     * 当前连接客户端数
     */
    private Long clientsConnected;

    /**
     * 总客户端数
     */
    private Long clientsTotal;

    /**
     * 订阅总数
     */
    private Long subscriptionsCount;

    /**
     * 保留消息数
     */
    private Long retainedMessages;

    /**
     * 已发送消息数
     */
    private Long messagesSent;

    /**
     * 已接收消息数
     */
    private Long messagesReceived;

    /**
     * 已发送字节数
     */
    private Long bytesSent;

    /**
     * 已接收字节数
     */
    private Long bytesReceived;

    /**
     * 当前在途消息数
     */
    private Long messagesInflight;

    /**
     * 丢弃消息数
     */
    private Long messagesDropped;

    /**
     * 更新时间
     */
    private long updatedAt;

    /**
     * 构造Broker信息
     */
    public ShellMqttV5BrokerInfo() {
    }

    /**
     * 获取原始 $SYS 键值（只读）
     *
     * @return 原始键值
     */
    public Map<String, String> getRawValues() {
        return Collections.unmodifiableMap(this.rawValues);
    }

    /**
     * 写入 $SYS 键值
     *
     * @param suffix 键（完整主题或后缀）
     * @param value  值
     */
    public void putRaw(String suffix, String value) {
        this.rawValues.put(suffix, value);
    }

    /**
     * 获取名称
     *
     * @return 名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取版本
     *
     * @return 版本
     */
    public String getVersion() {
        return version;
    }

    /**
     * 设置版本
     *
     * @param version 版本
     */
    public void setVersion(String version) {
        this.version = version;
    }

    /**
     * 获取运行时间描述
     *
     * @return 运行时间
     */
    public String getUptime() {
        return uptime;
    }

    /**
     * 设置运行时间描述
     *
     * @param uptime 运行时间
     */
    public void setUptime(String uptime) {
        this.uptime = uptime;
    }

    /**
     * 获取当前连接客户端数
     *
     * @return 客户端数
     */
    public Long getClientsConnected() {
        return clientsConnected;
    }

    /**
     * 设置当前连接客户端数
     *
     * @param clientsConnected 客户端数
     */
    public void setClientsConnected(Long clientsConnected) {
        this.clientsConnected = clientsConnected;
    }

    /**
     * 获取总客户端数
     *
     * @return 总客户端数
     */
    public Long getClientsTotal() {
        return clientsTotal;
    }

    /**
     * 设置总客户端数
     *
     * @param clientsTotal 总客户端数
     */
    public void setClientsTotal(Long clientsTotal) {
        this.clientsTotal = clientsTotal;
    }

    /**
     * 获取订阅总数
     *
     * @return 订阅总数
     */
    public Long getSubscriptionsCount() {
        return subscriptionsCount;
    }

    /**
     * 设置订阅总数
     *
     * @param subscriptionsCount 订阅总数
     */
    public void setSubscriptionsCount(Long subscriptionsCount) {
        this.subscriptionsCount = subscriptionsCount;
    }

    /**
     * 获取保留消息数
     *
     * @return 保留消息数
     */
    public Long getRetainedMessages() {
        return retainedMessages;
    }

    /**
     * 设置保留消息数
     *
     * @param retainedMessages 保留消息数
     */
    public void setRetainedMessages(Long retainedMessages) {
        this.retainedMessages = retainedMessages;
    }

    /**
     * 获取已发送消息数
     *
     * @return 已发送消息数
     */
    public Long getMessagesSent() {
        return messagesSent;
    }

    /**
     * 设置已发送消息数
     *
     * @param messagesSent 已发送消息数
     */
    public void setMessagesSent(Long messagesSent) {
        this.messagesSent = messagesSent;
    }

    /**
     * 获取已接收消息数
     *
     * @return 已接收消息数
     */
    public Long getMessagesReceived() {
        return messagesReceived;
    }

    /**
     * 设置已接收消息数
     *
     * @param messagesReceived 已接收消息数
     */
    public void setMessagesReceived(Long messagesReceived) {
        this.messagesReceived = messagesReceived;
    }

    /**
     * 获取已发送字节数
     *
     * @return 已发送字节数
     */
    public Long getBytesSent() {
        return bytesSent;
    }

    /**
     * 设置已发送字节数
     *
     * @param bytesSent 已发送字节数
     */
    public void setBytesSent(Long bytesSent) {
        this.bytesSent = bytesSent;
    }

    /**
     * 获取已接收字节数
     *
     * @return 已接收字节数
     */
    public Long getBytesReceived() {
        return bytesReceived;
    }

    /**
     * 设置已接收字节数
     *
     * @param bytesReceived 已接收字节数
     */
    public void setBytesReceived(Long bytesReceived) {
        this.bytesReceived = bytesReceived;
    }

    /**
     * 获取在途消息数
     *
     * @return 在途消息数
     */
    public Long getMessagesInflight() {
        return messagesInflight;
    }

    /**
     * 设置在途消息数
     *
     * @param messagesInflight 在途消息数
     */
    public void setMessagesInflight(Long messagesInflight) {
        this.messagesInflight = messagesInflight;
    }

    /**
     * 获取丢弃消息数
     *
     * @return 丢弃消息数
     */
    public Long getMessagesDropped() {
        return messagesDropped;
    }

    /**
     * 设置丢弃消息数
     *
     * @param messagesDropped 丢弃消息数
     */
    public void setMessagesDropped(Long messagesDropped) {
        this.messagesDropped = messagesDropped;
    }

    /**
     * 获取更新时间
     *
     * @return 更新时间
     */
    public long getUpdatedAt() {
        return updatedAt;
    }

    /**
     * 设置更新时间
     *
     * @param updatedAt 更新时间
     */
    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }
}