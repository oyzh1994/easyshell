package cn.oyzh.easyshell.event.window;

import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.event.Event;

/**
 * 显示MQTT v5发布消息页面事件
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5PublishEvent extends Event<ShellMqttV5Client> {

    /**
     * 预填主题
     */
    private String topic;

    /**
     * 是否锁定主题
     */
    private boolean topicLocked;

    public String getTopic() {
        return this.topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public boolean isTopicLocked() {
        return this.topicLocked;
    }

    public void setTopicLocked(boolean topicLocked) {
        this.topicLocked = topicLocked;
    }
}