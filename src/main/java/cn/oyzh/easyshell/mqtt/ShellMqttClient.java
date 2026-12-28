package cn.oyzh.easyshell.mqtt;

import cn.oyzh.easyshell.dto.mqtt.ShellMqttBrokerInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttClientListener;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttMessage;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttPublishRequest;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSessionInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSubscription;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttTopicInfo;
import cn.oyzh.easyshell.internal.ShellBaseClient;

import java.util.Collection;
import java.util.List;

/**
 * MQTT 客户端公共接口（MQTT 3.1/3.1.1 与 MQTT 5.0 共用）
 *
 * @author oyzh
 * @since 2026-12-27
 */
public interface ShellMqttClient extends ShellBaseClient {

    /**
     * 是否支持 MQTT 5.0 专属能力
     *
     * @return 结果
     */
    default boolean supportsV5Features() {
        return false;
    }

    /**
     * 添加监听器
     *
     * @param listener 监听器
     */
    void addListener(ShellMqttClientListener listener);

    /**
     * 移除监听器
     *
     * @param listener 监听器
     */
    void removeListener(ShellMqttClientListener listener);

    /**
     * 订阅主题
     *
     * @param subscription 订阅
     * @return 订阅结果
     */
    ShellMqttSubscription subscribe(ShellMqttSubscription subscription);

    /**
     * 取消订阅
     *
     * @param topicFilter 主题过滤器
     */
    void unsubscribe(String topicFilter);

    /**
     * 重新订阅
     *
     * @param subscription 订阅
     * @return 订阅结果
     */
    ShellMqttSubscription resubscribe(ShellMqttSubscription subscription);

    /**
     * 获取订阅列表
     *
     * @return 订阅列表
     */
    List<ShellMqttSubscription> getSubscriptions();

    /**
     * 获取订阅
     *
     * @param topicFilter 主题过滤器
     * @return 订阅
     */
    ShellMqttSubscription getSubscription(String topicFilter);

    /**
     * 发布消息
     *
     * @param request 发布请求
     * @return 发布记录
     */
    ShellMqttMessage publish(ShellMqttPublishRequest request);

    /**
     * 清除保留消息
     *
     * @param topic 主题
     */
    void clearRetained(String topic);

    /**
     * 获取全部消息历史
     *
     * @return 消息列表
     */
    List<ShellMqttMessage> getMessages();

    /**
     * 获取主题消息历史
     *
     * @param topic 主题
     * @return 消息列表
     */
    List<ShellMqttMessage> getTopicMessages(String topic);

    /**
     * 获取主题摘要列表
     *
     * @return 主题摘要列表
     */
    List<ShellMqttTopicInfo> getTopicInfos();

    /**
     * 获取主题信息
     *
     * @param topic 主题
     * @return 主题信息
     */
    ShellMqttTopicInfo getTopicInfo(String topic);

    /**
     * 获取主题列表
     *
     * @return 主题列表
     */
    List<ShellMqttTopicInfo> getTopicList();

    /**
     * 刷新 Broker 信息
     */
    void refreshBrokerInfo();

    /**
     * 获取主题消息计数
     *
     * @param topic 主题
     * @return 消息计数
     */
    long getTopicMessageCount(String topic);

    /**
     * 是否为保留消息
     *
     * @param topic 主题
     * @return 结果
     */
    boolean isRetained(String topic);

    /**
     * 清空消息
     */
    void clearMessages();

    /**
     * 获取接收消息计数
     *
     * @return 接收消息计数
     */
    long getReceivedCount();

    /**
     * 获取发布消息计数
     *
     * @return 发布消息计数
     */
    long getPublishedCount();

    /**
     * 获取会话信息
     *
     * @return 会话信息
     */
    ShellMqttSessionInfo getSessionInfo();

    /**
     * 获取 Broker 信息
     *
     * @return Broker 信息
     */
    ShellMqttBrokerInfo getBrokerInfo();

    /**
     * 获取实际连接端点
     *
     * @return 端点
     */
    String getEndpoint();

    /**
     * 是否只读
     *
     * @return 结果
     */
    boolean isReadonly();

    /**
     * 获取主题最近消息
     *
     * @param topic 主题
     * @return 最近消息
     */
    ShellMqttMessage getLastMessage(String topic);

    /**
     * 获取主题集合
     *
     * @return 主题集合
     */
    Collection<String> getTopics();

    /**
     * 获取端点主机
     *
     * @return 主机
     */
    String getEndpointHost();
}