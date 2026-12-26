package cn.oyzh.easyshell.dto.mqttv5;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * MQTT v5 发布请求
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5PublishRequest {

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
     * 是否保留
     */
    private boolean retained;

    /**
     * 负载格式指示（null未指定，0字节，1UTF-8）
     */
    private Integer payloadFormat;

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
     * 用户属性
     */
    private List<ShellMqttV5UserProperty> userProperties;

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
     * 设置文本负载（UTF-8）
     *
     * @param text 文本
     */
    public void setPayloadText(String text) {
        this.payload = text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8);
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
     * 是否保留
     *
     * @return 结果
     */
    public boolean isRetained() {
        return retained;
    }

    /**
     * 设置是否保留
     *
     * @param retained 是否保留
     */
    public void setRetained(boolean retained) {
        this.retained = retained;
    }

    /**
     * 获取负载格式指示
     *
     * @return 负载格式指示
     */
    public Integer getPayloadFormat() {
        return payloadFormat;
    }

    /**
     * 设置负载格式指示
     *
     * @param payloadFormat 负载格式指示
     */
    public void setPayloadFormat(Integer payloadFormat) {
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
        this.userProperties = userProperties == null ? null : new ArrayList<>(userProperties);
    }

    /**
     * 是否有效（主题非空）
     *
     * @return 结果
     */
    public boolean isValid() {
        return this.topic != null && !this.topic.isEmpty();
    }
}