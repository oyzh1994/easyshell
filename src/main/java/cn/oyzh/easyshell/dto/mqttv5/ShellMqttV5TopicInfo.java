package cn.oyzh.easyshell.dto.mqttv5;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;

/**
 * MQTT v5 主题摘要
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TopicInfo {

    /**
     * 主题
     */
    private String topic;

    /**
     * 消息数量
     */
    private long messageCount;

    /**
     * 是否存在保留消息
     */
    private boolean retained;

    /**
     * 是否已订阅
     */
    private boolean subscribed;

    /**
     * 最近消息
     */
    private ShellMqttV5Message lastMessage;

    /**
     * 最近消息时间
     */
    private long lastTime;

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
     * 获取消息数量
     *
     * @return 消息数量
     */
    public long getMessageCount() {
        return messageCount;
    }

    /**
     * 设置消息数量
     *
     * @param messageCount 消息数量
     */
    public void setMessageCount(long messageCount) {
        this.messageCount = messageCount;
    }

    /**
     * 是否存在保留消息
     *
     * @return 结果
     */
    public boolean isRetained() {
        return retained;
    }

    /**
     * 设置是否存在保留消息
     *
     * @param retained 是否存在保留消息
     */
    public void setRetained(boolean retained) {
        this.retained = retained;
    }

    /**
     * 是否已订阅
     *
     * @return 结果
     */
    public boolean isSubscribed() {
        return this.subscribed;
    }

    /**
     * 设置是否已订阅
     *
     * @param subscribed 是否已订阅
     */
    public void setSubscribed(boolean subscribed) {
        this.subscribed = subscribed;
    }

    /**
     * 获取订阅状态文本
     *
     * @return 文本
     */
    public String getSubscribedText() {
        return this.subscribed ? ShellI18nHelper.mqttv5Subscribed() : ShellI18nHelper.mqttv5NotSubscribed();
    }

    /**
     * 获取最近消息
     *
     * @return 最近消息
     */
    public ShellMqttV5Message getLastMessage() {
        return lastMessage;
    }

    /**
     * 设置最近消息
     *
     * @param lastMessage 最近消息
     */
    public void setLastMessage(ShellMqttV5Message lastMessage) {
        this.lastMessage = lastMessage;
    }

    /**
     * 获取最近消息时间
     *
     * @return 最近消息时间
     */
    public long getLastTime() {
        return lastTime;
    }

    /**
     * 设置最近消息时间
     *
     * @param lastTime 最近消息时间
     */
    public void setLastTime(long lastTime) {
        this.lastTime = lastTime;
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
        return ShellMqttV5Util.formatTime(this.lastTime);
    }

    /**
     * 获取最后消息负载预览
     *
     * @return 负载预览
     */
    public String getPayloadPreview() {
        return this.lastMessage == null ? "" : this.lastMessage.getPayloadPreview();
    }

    /**
     * 获取保留标识文本
     *
     * @return 文本
     */
    public String getRetainedText() {
        return this.retained ? "RETAIN" : "";
    }
}