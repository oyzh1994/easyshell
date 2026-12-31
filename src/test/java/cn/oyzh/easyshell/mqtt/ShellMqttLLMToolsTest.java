package cn.oyzh.easyshell.mqtt;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttMessage;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSubscription;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttTopicInfo;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.tabs.mqtt.ShellMqttTab;
import dev.langchain4j.agent.tool.Tool;
import javafx.beans.property.SimpleObjectProperty;
import org.junit.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * MQTT LLM 工具测试。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMqttLLMToolsTest {

    /**
     * 校验 MQTT 工具名唯一且包含预期工具
     */
    @Test
    public void toolNamesAreUnique() {
        Set<String> names = toolNames(ShellMqttLLMTools.class);
        for (String expected : List.of(
                "mqtt_get_connection_info", "mqtt_get_session_info", "mqtt_get_broker_info",
                "mqtt_list_subscriptions", "mqtt_subscribe", "mqtt_subscribe_with_options",
                "mqtt_unsubscribe", "mqtt_publish", "mqtt_clear_retained",
                "mqtt_list_topics", "mqtt_get_topic_info", "mqtt_list_messages")) {
            assertTrue("缺少工具: " + expected, names.contains(expected));
        }
    }

    /**
     * 校验 MQTT tab 实现 LLM 能力接口
     */
    @Test
    public void mqttTabImplementsLlmCapability() {
        assertTrue(LLMTabCapability.class.isAssignableFrom(ShellMqttTab.class));
        assertTrue(LLMTools.class.isAssignableFrom(ShellMqttLLMTools.class));
    }

    /**
     * 校验 system 消息包含提示词、执行模式且不泄露密码
     */
    @Test
    public void systemMessageContainsPromptAndHidesPassword() {
        ShellConnect connect = this.connect(false);
        ShellMqttClient client = this.proxy(connect, this.messages(), this.topics(), new ArrayList<>());
        try (ShellMqttLLMTools tools = new ShellMqttLLMTools()) {
            tools.setClient(client);
            String message = tools.systemMessage(LLMExecutionMode.APPROVE);
            assertTrue(message.contains("MQTT 工具集"));
            assertTrue(message.contains("mqtt_publish"));
            assertTrue(message.contains("替我审批"));
            assertFalse("不得泄露密码", message.contains("conn-secret"));
        }
    }

    /**
     * 校验连接信息不泄露密码
     */
    @Test
    public void connectionInfoHidesPassword() {
        ShellConnect connect = this.connect(false);
        ShellMqttClient client = this.proxy(connect, this.messages(), this.topics(), new ArrayList<>());
        try (ShellMqttLLMTools tools = new ShellMqttLLMTools()) {
            tools.setClient(client);
            String info = tools.getConnectionInfo();
            assertTrue(info.contains("name: mqtt-test"));
            assertTrue(info.contains("endpoint: tcp://127.0.0.1:1883"));
            assertTrue(info.contains("protocolVersion: MQTT v5"));
            assertTrue(info.contains("readonly: false"));
            assertTrue(info.contains("supportsV5Features: true"));
            assertTrue(info.contains("messageCount: 3"));
            assertFalse(info.contains("conn-secret"));
        }
    }

    /**
     * 校验主题列表过滤与消息通配符、方向过滤
     */
    @Test
    public void listToolsFilterTopicsAndMessages() {
        ShellConnect connect = this.connect(false);
        ShellMqttClient client = this.proxy(connect, this.messages(), this.topics(), this.subscriptions());
        try (ShellMqttLLMTools tools = new ShellMqttLLMTools()) {
            tools.setClient(client);

            String topics = tools.listTopics("sensor", 10);
            assertTrue(topics.contains("count: 2"));
            assertTrue(topics.contains("topic: sensors/1/temp"));
            assertFalse(topics.contains("$SYS"));

            String temp = tools.listMessages("sensors/+/temp", "", 10);
            assertTrue(temp.contains("count: 1"));
            assertTrue(temp.contains("topic: sensors/1/temp"));
            assertFalse(temp.contains("sensors/2/humidity"));

            String sensors = tools.listMessages("sensors/#", "", 10);
            assertTrue(sensors.contains("count: 2"));
            assertTrue(sensors.contains("sensors/1/temp"));
            assertTrue(sensors.contains("sensors/2/humidity"));
            assertFalse(sensors.contains("$SYS"));

            String outbound = tools.listMessages("", "out", 10);
            assertTrue(outbound.contains("count: 1"));
            assertTrue(outbound.contains("sensors/2/humidity"));
            assertTrue(outbound.contains("direction: TX"));

            String inbound = tools.listMessages("", "in", 10);
            assertTrue(inbound.contains("count: 2"));
            assertTrue(inbound.contains("direction: RX"));

            String topicInfo = tools.getTopicInfo("sensors/1/temp");
            assertTrue(topicInfo.contains("messageCount: 1"));
            assertTrue(topicInfo.contains("subscribed: true"));
            assertTrue(topicInfo.contains("retained: true"));

            String subscriptions = tools.listSubscriptions("sensors", 10);
            assertTrue(subscriptions.contains("count: 1"));
            assertTrue(subscriptions.contains("topicFilter: sensors/+/temp"));
        }
    }

    /**
     * 校验只读连接拒绝写操作，以及发布参数校验
     */
    @Test
    public void writeToolsRespectReadonlyAndValidation() {
        ShellConnect readonlyConnect = this.connect(true);
        ShellMqttClient readonlyClient = this.proxy(readonlyConnect, this.messages(), this.topics(), new ArrayList<>());
        try (ShellMqttLLMTools tools = new ShellMqttLLMTools()) {
            tools.setClient(readonlyClient);
            assertTrue(tools.subscribe("sensors/a", 0).startsWith("Execution failed:"));
            assertTrue(tools.unsubscribe("sensors/a").startsWith("Execution failed:"));
            assertTrue(tools.publish("sensors/a", "1", 0, false).startsWith("Execution failed:"));
            assertTrue(tools.clearRetained("sensors/a").startsWith("Execution failed:"));
        }

        ShellConnect connect = this.connect(false);
        ShellMqttClient client = this.proxy(connect, this.messages(), this.topics(), new ArrayList<>());
        try (ShellMqttLLMTools tools = new ShellMqttLLMTools()) {
            tools.setClient(client);
            assertEquals("Topic is required.", tools.publish(" ", "1", 0, false));
            assertEquals("QoS must be 0, 1, or 2.", tools.publish("sensors/a", "1", 3, false));
            assertTrue(tools.publish("sensors/+/a", "1", 0, false).startsWith("Execution failed:"));
            String published = tools.publish("sensors/a", "hello", 1, true);
            assertTrue(published.contains("published: true"));
            assertTrue(published.contains("topic: sensors/a"));
            assertTrue(published.contains("qos: 1"));
            assertTrue(published.contains("retained: true"));
            assertTrue(published.contains("payloadSize: 5"));

            ShellMqttSubscription subscription = new ShellMqttSubscription();
            subscription.setTopicFilter("sensors/a");
            subscription.setActive(true);
            subscription.setGrantedQos(1);
            String subscribed = tools.subscribe("sensors/a", 1);
            assertTrue(subscribed.contains("topicFilter: sensors/a"));
            assertTrue(subscribed.contains("active: true"));
            assertTrue(tools.subscribeWithOptions("sensors/a", 1, false, false, 0).contains("grantedQos"));
            String unsubscribed = tools.unsubscribe("sensors/a");
            assertTrue(unsubscribed.contains("unsubscribed: true"));
            String cleared = tools.clearRetained("sensors/a");
            assertTrue(cleared.contains("retainedCleared: true"));
        }
    }

    /**
     * 构造消息列表
     *
     * @return 消息列表
     */
    private List<ShellMqttMessage> messages() {
        List<ShellMqttMessage> messages = new ArrayList<>();
        messages.add(this.message(1, "sensors/1/temp", "22.5", 1000, false, false));
        messages.add(this.message(2, "sensors/2/humidity", "{\"humidity\":50}", 2000, true, false));
        messages.add(this.message(3, "$SYS/broker/load/messages/1min", "0.1", 3000, false, false));
        return messages;
    }

    /**
     * 创建消息
     *
     * @param id        id
     * @param topic     主题
     * @param payload   负载
     * @param timestamp 时间
     * @param outbound  是否发送
     * @param retained  是否保留
     * @return 消息
     */
    private ShellMqttMessage message(long id, String topic, String payload, long timestamp, boolean outbound, boolean retained) {
        ShellMqttMessage message = new ShellMqttMessage();
        message.setId(id);
        message.setPacketType("PUBLISH");
        message.setTopic(topic);
        message.setPayload(payload.getBytes(StandardCharsets.UTF_8));
        message.setQos(0);
        message.setRetained(retained);
        message.setTimestamp(timestamp);
        message.setOutbound(outbound);
        return message;
    }

    /**
     * 构造主题摘要
     *
     * @return 主题列表
     */
    private List<ShellMqttTopicInfo> topics() {
        List<ShellMqttTopicInfo> topics = new ArrayList<>();
        ShellMqttTopicInfo temp = new ShellMqttTopicInfo();
        temp.setTopic("sensors/1/temp");
        temp.setMessageCount(1);
        temp.setRetained(true);
        temp.setSubscribed(true);
        temp.setLastTime(1000);
        temp.setLastMessage(this.messages().get(0));
        topics.add(temp);
        ShellMqttTopicInfo humidity = new ShellMqttTopicInfo();
        humidity.setTopic("sensors/2/humidity");
        humidity.setMessageCount(1);
        humidity.setSubscribed(false);
        humidity.setLastTime(2000);
        topics.add(humidity);
        ShellMqttTopicInfo sys = new ShellMqttTopicInfo();
        sys.setTopic("$SYS/broker/load/messages/1min");
        sys.setMessageCount(1);
        sys.setLastTime(3000);
        topics.add(sys);
        return topics;
    }

    /**
     * 构造订阅列表
     *
     * @return 订阅列表
     */
    private List<ShellMqttSubscription> subscriptions() {
        List<ShellMqttSubscription> subscriptions = new ArrayList<>();
        ShellMqttSubscription subscription = new ShellMqttSubscription();
        subscription.setTopicFilter("sensors/+/temp");
        subscription.setQos(1);
        subscription.setGrantedQos(1);
        subscription.setActive(true);
        subscription.setMessageCount(1);
        subscriptions.add(subscription);
        return subscriptions;
    }

    /**
     * 代理客户端
     *
     * @param connect       连接
     * @param messages      消息列表
     * @param topics        主题列表
     * @param subscriptions 订阅列表
     * @return 客户端
     */
    private ShellMqttClient proxy(ShellConnect connect, List<ShellMqttMessage> messages,
                                  List<ShellMqttTopicInfo> topics, List<ShellMqttSubscription> subscriptions) {
        SimpleObjectProperty<ShellConnState> state = new SimpleObjectProperty<>(ShellConnState.CONNECTED);
        return (ShellMqttClient) Proxy.newProxyInstance(
                ShellMqttClient.class.getClassLoader(),
                new Class[]{ShellMqttClient.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    return switch (name) {
                        case "getShellConnect" -> connect;
                        case "stateProperty" -> state;
                        case "isConnected" -> true;
                        case "getEndpoint" -> "tcp://127.0.0.1:1883";
                        case "isReadonly" -> connect.isReadonly();
                        case "supportsV5Features" -> true;
                        case "getSubscriptions" -> subscriptions;
                        case "getTopicList" -> topics;
                        case "getMessages" -> messages;
                        case "getReceivedCount" -> 2L;
                        case "getPublishedCount" -> 1L;
                        case "getBrokerInfo", "getSessionInfo" -> null;
                        case "getTopicInfo" -> {
                            String topic = args == null || args.length == 0 ? null : String.valueOf(args[0]);
                            yield topics.stream().filter(item -> item.getTopic() != null && item.getTopic().equals(topic)).findFirst().orElse(null);
                        }
                        case "subscribe", "resubscribe" -> {
                            if (args == null || args.length == 0) {
                                yield null;
                            }
                            if (args[0] instanceof ShellMqttSubscription subscription) {
                                subscription.setGrantedQos(subscription.getQos());
                                subscription.setActive(true);
                            }
                            yield args[0];
                        }
                        case "publish" -> this.message(99, args == null ? "" : String.valueOf(args[0]), "published", System.currentTimeMillis(), true, false);
                        case "clearRetained", "unsubscribe" -> null;
                        case "toString" -> "ShellMqttClientProxy";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == args[0];
                        default -> defaultValue(method.getReturnType());
                    };
                });
    }

    /**
     * 获取默认返回值
     *
     * @param type 类型
     * @return 默认值
     */
    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) {
            return null;
        }
        if (type == boolean.class) {
            return false;
        }
        if (type == char.class) {
            return '\0';
        }
        if (type == byte.class) {
            return (byte) 0;
        }
        if (type == short.class) {
            return (short) 0;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == float.class) {
            return 0F;
        }
        if (type == double.class) {
            return 0D;
        }
        return null;
    }

    /**
     * 创建连接
     *
     * @param readonly 是否只读
     * @return 连接
     */
    private ShellConnect connect(boolean readonly) {
        ShellConnect connect = new ShellConnect();
        connect.setName("mqtt-test");
        connect.setType("Mqtt");
        connect.setHost("127.0.0.1");
        connect.setUser("admin");
        connect.setPassword("conn-secret");
        connect.setReadonly(readonly);
        return connect;
    }

    /**
     * 获取工具名集合
     *
     * @param type 工具类
     * @return 工具名集合
     */
    private static Set<String> toolNames(Class<?> type) {
        Set<String> names = new HashSet<>();
        for (Method method : type.getDeclaredMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                assertTrue("工具名重复: " + tool.name(), names.add(tool.name()));
            }
        }
        return names;
    }
}
