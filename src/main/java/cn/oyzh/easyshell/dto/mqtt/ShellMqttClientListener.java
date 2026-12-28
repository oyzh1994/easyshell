package cn.oyzh.easyshell.dto.mqtt;

/**
 * MQTT 客户端事件监听器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public interface ShellMqttClientListener {

    /**
     * 收到或发布消息
     *
     * @param message 消息
     */
    default void onMessage(ShellMqttMessage message) {
    }

    /**
     * 订阅列表发生变化
     */
    default void onSubscriptionsChanged() {
    }

    /**
     * 会话信息变化（连接/重连）
     *
     * @param sessionInfo 会话信息
     */
    default void onSessionChanged(ShellMqttSessionInfo sessionInfo) {
    }

    /**
     * Broker信息变化
     *
     * @param brokerInfo Broker信息
     */
    default void onBrokerInfoChanged(ShellMqttBrokerInfo brokerInfo) {
    }

    /**
     * 连接恢复
     *
     * @param reconnect 是否为重连
     */
    default void onConnected(boolean reconnect) {
    }

    /**
     * 连接断开
     *
     * @param reasonCode 原因码
     * @param reason     原因
     */
    default void onDisconnected(int reasonCode, String reason) {
    }

    /**
     * 本地消息历史被清空
     */
    default void onMessagesCleared() {
    }
}