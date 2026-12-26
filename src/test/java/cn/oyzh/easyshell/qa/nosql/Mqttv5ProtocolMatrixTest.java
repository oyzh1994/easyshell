package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5PublishRequest;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5SessionInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5UserProperty;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Client;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Options;
import cn.oyzh.easyshell.mqttv5.ShellMqttV5Util;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * MQTT v5 协议真服务矩阵。
 *
 * <p>默认指向 docker/mqtt 启动的 Mosquitto：1883 匿名、1884 账号密码（easyshell/123456）、
 * 8883 TLS 自签证书；可通过 -Dmqttv5.host / -Dmqttv5.auth.host / -Dmqttv5.tls.host 覆盖。
 * 端点不可达时显式 SKIP 并输出矩阵。</p>
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class Mqttv5ProtocolMatrixTest {

    private static final String ID = "mqttv5";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "conn-metadata", "publish-subscribe", "qos-0-1-2", "wildcard-topics", "retained-lifecycle",
            "v5-properties", "subscription-options", "no-local", "shared-subscription", "session-persistence",
            "will-message", "readonly-guard", "auth-flow", "tls-connect", "broker-sys-monitor",
            "topic-history", "payload-formats", "error-guards"
    };

    private static String host;

    private static String authHost;

    private static String tlsHost;

    private static boolean available;

    private static boolean authAvailable;

    private static boolean tlsAvailable;

    @BeforeClass
    public static void setUp() {
        host = System.getProperty("mqttv5.host", "127.0.0.1:1883");
        authHost = System.getProperty("mqttv5.auth.host", "127.0.0.1:1884");
        tlsHost = System.getProperty("mqttv5.tls.host", "127.0.0.1:8883");
        available = NoSqlSupport.reachable(host);
        authAvailable = NoSqlSupport.reachable(authHost);
        tlsAvailable = NoSqlSupport.reachable(tlsHost);
        if (!available) {
            for (String scenario : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, scenario, "mqttv5 匿名端点不可达: " + host);
            }
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("MQTT v5 protocol QA coverage matrix"));
        assertFalse("mqttv5 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellConnect connect(String hostPort, boolean ssl, String user, String password, boolean readonly) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.MQTTV5);
        connect.setName("qa-mqttv5");
        connect.setHost(hostPort);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(ssl);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(10);
        connect.setReadonly(readonly);
        return connect;
    }

    private static ShellMqttV5Client open(String hostPort, boolean ssl, String user, String password) {
        ShellMqttV5Client client = new ShellMqttV5Client(connect(hostPort, ssl, user, password, false));
        client.start(5000);
        return client;
    }

    private static String topic(String suffix) {
        return "qa/mqttv5-matrix/" + NoSqlSupport.suffix() + "/" + suffix;
    }

    private static ShellMqttV5PublishRequest request(String topic, String payload, int qos) {
        ShellMqttV5PublishRequest request = new ShellMqttV5PublishRequest();
        request.setTopic(topic);
        request.setPayloadText(payload);
        request.setQos(qos);
        return request;
    }

    private static ShellMqttV5Subscription subscription(String filter, int qos) {
        ShellMqttV5Subscription subscription = new ShellMqttV5Subscription();
        subscription.setTopicFilter(filter);
        subscription.setQos(qos);
        return subscription;
    }

    private static boolean await(long timeoutMs, BooleanSupplier condition) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return true;
            }
            try {
                Thread.sleep(40);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return condition.getAsBoolean();
    }

    private static List<ShellMqttV5Message> inbound(ShellMqttV5Client client, String topic) {
        List<ShellMqttV5Message> result = new ArrayList<>();
        for (ShellMqttV5Message message : client.getTopicMessages(topic)) {
            if (!message.isOutbound()) {
                result.add(message);
            }
        }
        return result;
    }

    @Test
    public void connMetadata() {
        if (!available) {
            return;
        }
        ShellMqttV5Client client = open(host, false, "", "");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "conn-metadata", "连接、端点、会话与 CONNACK 协商能力", () -> {
                assertTrue(client.isConnected());
                assertEquals("tcp://" + host, client.getEndpoint());
                assertEquals("127.0.0.1", client.getEndpointHost());
                ShellMqttV5SessionInfo session = client.getSessionInfo();
                assertNotNull(session);
                assertEquals("5.0", session.getProtocolVersion());
                assertEquals("tcp://" + host, session.getServerUri());
                assertEquals(client.getShellConnect().hostIp(), "127.0.0.1");
                assertTrue(session.getClientId().startsWith("easyshell-"));
                assertTrue(session.isCleanStart());
                assertEquals(60, session.getKeepAlive());
                assertTrue(session.getConnectedAt() > 0);
                assertTrue(session.getReceiveMaximum() != null && session.getReceiveMaximum() > 0);
                assertTrue(session.getTopicAliasMaximum() != null && session.getTopicAliasMaximum() >= 0);
                assertEquals(Boolean.TRUE, session.getRetainAvailable());
                assertEquals(Boolean.TRUE, session.getSharedSubscriptionAvailable());
                assertEquals(Boolean.TRUE, session.getSubscriptionIdentifiersAvailable());
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void publishSubscribe() {
        if (!available) {
            return;
        }
        ShellMqttV5Client client = open(host, false, "", "");
        String t = topic("basic");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "publish-subscribe", "订阅、发布、接收、取消订阅", () -> {
                ShellMqttV5Subscription sub = client.subscribe(subscription(t, 1));
                assertTrue(sub.isActive());
                assertEquals(1, sub.getGrantedQos());
                assertEquals("ON", sub.getStateText());
                ShellMqttV5Message out = client.publish(request(t, "hello-mqtt5", 1));
                assertTrue(out.isOutbound());
                assertEquals("TX", out.getDirectionText());
                assertEquals("QoS 1", out.getQosText());
                assertTrue(await(8000, () -> !inbound(client, t).isEmpty()));
                ShellMqttV5Message in = inbound(client, t).get(0);
                assertEquals("hello-mqtt5", in.payloadText());
                assertEquals(1, in.getQos());
                assertFalse(in.isOutbound());
                assertEquals("RX", in.getDirectionText());
                assertTrue(client.getPublishedCount() >= 1);
                assertTrue(client.getReceivedCount() >= 1);
                assertTrue(client.getSubscription(t).getMessageCount() >= 1);
                client.unsubscribe(t);
                assertNull(client.getSubscription(t));
                int before = inbound(client, t).size();
                client.publish(request(t, "after-unsubscribe", 1));
                assertFalse(await(600, () -> inbound(client, t).size() > before));
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void qos012() {
        if (!available) {
            return;
        }
        ShellMqttV5Client client = open(host, false, "", "");
        String base = topic("qos");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "qos-0-1-2", "QoS 0/1/2 端到端收发", () -> {
                ShellMqttV5Subscription sub = client.subscribe(subscription(base + "/#", 2));
                assertEquals(2, sub.getGrantedQos());
                for (int qos = 0; qos <= 2; qos++) {
                    String t = base + "/" + qos;
                    client.publish(request(t, "q" + qos, qos));
                    assertTrue("QoS " + qos + " 未收到消息", await(8000, () -> !inbound(client, t).isEmpty()));
                    ShellMqttV5Message in = inbound(client, t).get(0);
                    assertEquals("q" + qos, in.payloadText());
                    assertEquals(qos, in.getQos());
                }
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void wildcardTopics() {
        if (!available) {
            return;
        }
        ShellMqttV5Client client = open(host, false, "", "");
        String base = topic("wild");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "wildcard-topics", "+ 与 # 通配符订阅", () -> {
                client.subscribe(subscription(base + "/+/status", 1));
                client.publish(request(base + "/dev1/status", "online", 1));
                client.publish(request(base + "/dev1/other", "ignored", 1));
                client.publish(request(base + "/dev2/status", "online2", 1));
                assertTrue(await(8000, () -> !inbound(client, base + "/dev1/status").isEmpty()
                        && !inbound(client, base + "/dev2/status").isEmpty()));
                assertFalse(await(500, () -> !inbound(client, base + "/dev1/other").isEmpty()));

                String hashBase = topic("hash");
                client.subscribe(subscription(hashBase + "/#", 1));
                client.publish(request(hashBase + "/a/b/c", "deep", 1));
                assertTrue(await(8000, () -> !inbound(client, hashBase + "/a/b/c").isEmpty()));
                assertEquals("deep", inbound(client, hashBase + "/a/b/c").get(0).payloadText());
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void retainedLifecycle() {
        if (!available) {
            return;
        }
        ShellMqttV5Client publisher = open(host, false, "", "");
        ShellMqttV5Client subscriber = open(host, false, "", "");
        String t = topic("retained");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "retained-lifecycle", "发布保留、回放保留、清除保留", () -> {
                ShellMqttV5PublishRequest retained = request(t, "retained-value", 1);
                retained.setRetained(true);
                publisher.publish(retained);
                assertTrue(publisher.isRetained(t));
                assertEquals("RETAIN", publisher.getLastMessage(t).getRetainedText());
                subscriber.subscribe(subscription(t, 1));
                assertTrue(await(8000, () -> !inbound(subscriber, t).isEmpty()));
                ShellMqttV5Message message = inbound(subscriber, t).get(0);
                assertEquals("retained-value", message.payloadText());
                assertTrue(message.isRetained());
                publisher.clearRetained(t);
                assertFalse(publisher.isRetained(t));
                ShellMqttV5Client late = open(host, false, "", "");
                try {
                    late.subscribe(subscription(t, 0));
                    assertFalse("清除保留后不应再回放", await(700, () -> !inbound(late, t).isEmpty()));
                } finally {
                    late.close();
                }
            });
        } finally {
            subscriber.close();
            publisher.close();
        }
    }

    @Test
    public void v5Properties() {
        if (!available) {
            return;
        }
        ShellMqttV5Client client = open(host, false, "", "");
        String t = topic("props");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "v5-properties", "Payload Format/Content Type/Response Topic/Correlation Data/Expiry/User Properties/Subscription Identifier", () -> {
                ShellMqttV5Subscription sub = subscription(t, 1);
                sub.setSubscriptionIdentifier(77);
                client.subscribe(sub);
                ShellMqttV5PublishRequest request = request(t, "{\"ok\":true}", 1);
                request.setPayloadFormat(1);
                request.setContentType("application/json");
                request.setResponseTopic(t + "/reply");
                request.setCorrelationData("corr-1".getBytes(StandardCharsets.UTF_8));
                request.setMessageExpiryInterval(60L);
                request.setUserProperties(Arrays.asList(new ShellMqttV5UserProperty("trace", "abc"),
                        new ShellMqttV5UserProperty("lang", "zh")));
                client.publish(request);
                assertTrue(await(8000, () -> !inbound(client, t).isEmpty()));
                ShellMqttV5Message in = inbound(client, t).get(0);
                assertEquals(1, in.getPayloadFormat());
                assertEquals("application/json", in.getContentType());
                assertEquals(t + "/reply", in.getResponseTopic());
                assertArrayEquals("corr-1".getBytes(StandardCharsets.UTF_8), in.getCorrelationData());
                assertNotNull(in.getMessageExpiryInterval());
                assertTrue(in.getMessageExpiryInterval() > 0 && in.getMessageExpiryInterval() <= 60);
                assertTrue(in.getSubscriptionIdentifiers() != null && in.getSubscriptionIdentifiers().contains(77));
                assertEquals(2, in.getUserProperties().size());
                assertTrue(in.getUserProperties().contains(new ShellMqttV5UserProperty("trace", "abc")));
                assertTrue(in.getPropertiesText().contains("Content Type: application/json"));
                assertTrue(ShellMqttV5Client.userPropertiesText(in).contains("lang=zh"));
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void subscriptionOptions() {
        if (!available) {
            return;
        }
        ShellMqttV5Client subscriber = open(host, false, "", "");
        ShellMqttV5Client publisher = open(host, false, "", "");
        String t = topic("subopts");
        String t2 = topic("subopts-nosend");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "subscription-options", "Subscription Identifier、Retain Handling、Retain As Published、重订阅与取消订阅", () -> {
                publisher.publish(request(t2, "keep", 0));
                ShellMqttV5PublishRequest retained = request(t2, "keep", 0);
                retained.setRetained(true);
                publisher.publish(retained);
                publisher.clearRetained(t2);
                publisher.publish(retained);

                ShellMqttV5Subscription doNotSend = subscription(t2, 1);
                doNotSend.setRetainHandling(ShellMqttV5Util.RETAIN_HANDLING_DO_NOT_SEND);
                doNotSend.setRetainAsPublished(true);
                doNotSend.setNoLocal(true);
                doNotSend.setSubscriptionIdentifier(123);
                subscriber.subscribe(doNotSend);
                assertEquals(ShellI18nHelper.mqttv5RetainHandlingDoNotSend(), doNotSend.getRetainHandlingText());
                assertEquals("ON", doNotSend.getRetainAsPublishedText());
                assertEquals("ON", doNotSend.getNoLocalText());
                assertEquals("123", doNotSend.getSubscriptionIdText());
                assertFalse(await(600, () -> !inbound(subscriber, t2).isEmpty()));
                // 重订阅改回立即发送保留消息
                ShellMqttV5Subscription sendNow = subscription(t2, 1);
                sendNow.setRetainHandling(ShellMqttV5Util.RETAIN_HANDLING_SEND);
                subscriber.resubscribe(sendNow);
                assertTrue("重订阅应收到保留消息", await(8000, () -> !inbound(subscriber, t2).isEmpty()));
                assertTrue(inbound(subscriber, t2).get(0).isRetained());

                ShellMqttV5Subscription normal = subscriber.subscribe(subscription(t, 1));
                assertTrue(normal.isActive());
                publisher.publish(request(t, "opts", 1));
                assertTrue(await(8000, () -> !inbound(subscriber, t).isEmpty()));
                subscriber.unsubscribe(t);
                assertNull(subscriber.getSubscription(t));
                publisher.clearRetained(t2);
            });
        } finally {
            publisher.close();
            subscriber.close();
        }
    }

    @Test
    public void noLocal() {
        if (!available) {
            return;
        }
        ShellMqttV5Client clientA = open(host, false, "", "");
        ShellMqttV5Client clientB = open(host, false, "", "");
        String t = topic("nolocal");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "no-local", "No Local 阻止自身消息回发，第三方消息正常接收", () -> {
                ShellMqttV5Subscription sub = subscription(t, 1);
                sub.setNoLocal(true);
                clientA.subscribe(sub);
                clientA.publish(request(t, "from-a", 1));
                clientB.publish(request(t, "from-b", 1));
                assertTrue("应收到其他客户端消息", await(8000, () -> inbound(clientA, t).size() == 1));
                assertFalse("不应收到自身消息", await(600, () -> inbound(clientA, t).size() > 1));
                assertEquals("from-b", inbound(clientA, t).get(0).payloadText());
            });
        } finally {
            clientA.close();
            clientB.close();
        }
    }

    @Test
    public void sharedSubscription() {
        if (!available) {
            return;
        }
        ShellMqttV5Client worker1 = open(host, false, "", "");
        ShellMqttV5Client worker2 = open(host, false, "", "");
        ShellMqttV5Client producer = open(host, false, "", "");
        String t = topic("shared");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "shared-subscription", "$share/group/topic 负载均衡与全量投递", () -> {
                String filter = "$share/qa-group/" + t;
                worker1.subscribe(subscription(filter, 1));
                worker2.subscribe(subscription(filter, 1));
                assertTrue(worker1.getSubscription(filter).isActive());
                assertTrue(worker2.getSubscription(filter).isActive());
                for (int i = 0; i < 6; i++) {
                    producer.publish(request(t, "shared-" + i, 1));
                }
                assertTrue("共享订阅总共应收到 6 条", await(10000,
                        () -> inbound(worker1, t).size() + inbound(worker2, t).size() >= 6));
                assertEquals(6, inbound(worker1, t).size() + inbound(worker2, t).size());
                assertTrue("共享订阅应由组内成员消费",
                        inbound(worker1, t).size() + inbound(worker2, t).size() == 6);
            });
        } finally {
            producer.close();
            worker1.close();
            worker2.close();
        }
    }

    @Test
    public void sessionPersistence() {
        if (!available) {
            return;
        }
        String clientId = "qa-matrix-session-" + NoSqlSupport.suffix();
        String t = topic("session");
        ShellMqttV5Client producer = open(host, false, "", "");
        ShellConnect connect1 = connect(host, false, "", "", false);
        ShellMqttV5Options.setClientId(connect1, clientId);
        ShellMqttV5Options.setCleanStart(connect1, false);
        ShellMqttV5Options.setSessionExpiry(connect1, 120);
        ShellMqttV5Client client1 = new ShellMqttV5Client(connect1);
        ShellConnect connect2 = connect(host, false, "", "", false);
        ShellMqttV5Options.setClientId(connect2, clientId);
        ShellMqttV5Options.setCleanStart(connect2, false);
        ShellMqttV5Options.setSessionExpiry(connect2, 120);
        ShellMqttV5Client client2 = new ShellMqttV5Client(connect2);
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "session-persistence", "Clean Start=false + Session Expiry 会话恢复与离线订阅", () -> {
                client1.start(5000);
                assertEquals(clientId, client1.getSessionInfo().getClientId());
                assertFalse(client1.getSessionInfo().isSessionPresent());
                client1.subscribe(subscription(t, 1));
                client1.close();

                client2.start(5000);
                assertTrue("应恢复已有会话", client2.getSessionInfo().isSessionPresent());
                assertEquals(120L, client2.getSessionInfo().getSessionExpiryInterval());
                producer.publish(request(t, "session-msg", 1));
                assertTrue("恢复会话后离线订阅应收到消息", await(8000, () -> !inbound(client2, t).isEmpty()));
                assertEquals("session-msg", inbound(client2, t).get(0).payloadText());
            });
        } finally {
            producer.close();
            client2.close();
            client1.close();
            ShellConnect cleanup = connect(host, false, "", "", false);
            ShellMqttV5Options.setClientId(cleanup, clientId);
            ShellMqttV5Options.setCleanStart(cleanup, true);
            ShellMqttV5Options.setSessionExpiry(cleanup, 0);
            ShellMqttV5Client cleaner = new ShellMqttV5Client(cleanup);
            cleaner.start(5000);
            cleaner.close();
        }
    }

    @Test
    public void willMessage() throws Exception {
        if (!available) {
            return;
        }
        ShellMqttV5Client watcher = open(host, false, "", "");
        String t = topic("will");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "will-message", "异常断开触发遗嘱消息发布", () -> {
                watcher.subscribe(subscription(t, 1));
                MqttAsyncClient raw = new MqttAsyncClient("tcp://" + host,
                        "qa-matrix-will-" + NoSqlSupport.suffix(), new MemoryPersistence());
                MqttConnectionOptions options = new MqttConnectionOptions();
                options.setCleanStart(true);
                options.setKeepAliveInterval(30);
                MqttMessage will = new MqttMessage("offline".getBytes(StandardCharsets.UTF_8));
                will.setQos(1);
                will.setRetained(false);
                options.setWill(t, will);
                options.setWillMessageProperties(new MqttProperties());
                raw.connect(options).waitForCompletion(5000);
                raw.disconnectForcibly(0, 100, false);
                assertTrue("应收到遗嘱消息", await(8000, () -> !inbound(watcher, t).isEmpty()));
                ShellMqttV5Message message = inbound(watcher, t).get(0);
                assertEquals("offline", message.payloadText());
                assertEquals(1, message.getQos());
                raw.close();
            });
        } finally {
            watcher.close();
        }
    }

    @Test
    public void readonlyGuard() {
        if (!available) {
            return;
        }
        ShellMqttV5Client reader = new ShellMqttV5Client(connect(host, false, "", "", true));
        ShellMqttV5Client writer = open(host, false, "", "");
        String t = topic("readonly");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "readonly-guard", "发布/清除保留被拒绝，订阅与读取正常", () -> {
                reader.start(5000);
                assertTrue(reader.isConnected());
                assertTrue(reader.isReadonly());
                try {
                    reader.publish(request(t, "x", 0));
                    fail("只读模式发布应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                try {
                    reader.clearRetained(t);
                    fail("只读模式清除保留应被拒绝");
                } catch (ShellReadonlyOperationException expected) {
                    // 预期异常
                }
                reader.subscribe(subscription(t, 0));
                writer.publish(request(t, "from-writer", 0));
                assertTrue("只读模式应允许订阅接收", await(8000, () -> !inbound(reader, t).isEmpty()));
            });
        } finally {
            reader.close();
            writer.close();
        }
    }

    @Test
    public void authFlow() {
        if (!available) {
            return;
        }
        if (!authAvailable) {
            ScenarioAssert.skip(ID, MATRIX, "auth-flow", "connection", "mqttv5 认证端点不可达: " + authHost);
            return;
        }
        ShellMqttV5Client auth = open(authHost, false, "easyshell", "123456");
        String t = topic("auth");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "auth-flow", "正确账号连接收发、错误密码失败、匿名拒绝", () -> {
                assertTrue(auth.isConnected());
                assertEquals("tcp://" + authHost, auth.getEndpoint());
                auth.subscribe(subscription(t, 1));
                auth.publish(request(t, "secret", 1));
                assertTrue(await(8000, () -> !inbound(auth, t).isEmpty()));
                assertEquals("secret", inbound(auth, t).get(0).payloadText());
            });
        } finally {
            auth.close();
        }
        NoSqlSupport.checkThrows(ID, MATRIX, "auth-flow", "错误密码应连接失败", () -> {
            ShellMqttV5Client bad = null;
            try {
                bad = open(authHost, false, "easyshell", "wrong-password");
                fail("错误密码应连接失败");
            } catch (ShellException expected) {
                assertNotNull(expected.getMessage());
            } finally {
                if (bad != null) {
                    bad.close();
                }
            }
        });
        NoSqlSupport.checkThrows(ID, MATRIX, "auth-flow", "认证端口匿名连接应失败", () -> {
            ShellMqttV5Client anonymous = null;
            try {
                anonymous = open(authHost, false, "", "");
                fail("认证端口匿名连接应失败");
            } catch (ShellException expected) {
                assertNotNull(expected.getMessage());
            } finally {
                if (anonymous != null) {
                    anonymous.close();
                }
            }
        });
    }

    @Test
    public void tlsConnect() {
        if (!available) {
            return;
        }
        if (!tlsAvailable) {
            ScenarioAssert.skip(ID, MATRIX, "tls-connect", "connection", "mqttv5 TLS 端点不可达: " + tlsHost);
            return;
        }
        ShellMqttV5Client tls = open(tlsHost, true, "", "");
        String t = topic("tls");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "tls-connect", "TLS 自签证书连接、收发消息", () -> {
                assertTrue(tls.isConnected());
                assertEquals("ssl://" + tlsHost, tls.getEndpoint());
                tls.subscribe(subscription(t, 1));
                tls.publish(request(t, "secure", 1));
                assertTrue(await(8000, () -> !inbound(tls, t).isEmpty()));
                assertEquals("secure", inbound(tls, t).get(0).payloadText());
            });
        } finally {
            tls.close();
        }
    }

    @Test
    public void brokerSysMonitor() {
        if (!available) {
            return;
        }
        ShellMqttV5Client client = open(host, false, "", "");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "broker-sys-monitor", "$SYS/# 指标采集与刷新", () -> {
                ShellMqttV5BrokerInfo broker = client.getBrokerInfo();
                assertTrue("应采集 $SYS 版本", await(10000, () -> broker.getVersion() != null && !broker.getVersion().isEmpty()));
                assertTrue(broker.getVersion().toLowerCase().contains("mosquitto"));
                assertTrue("应采集在线客户端数", await(10000, () -> broker.getClientsConnected() != null && broker.getClientsConnected() >= 1));
                assertTrue("应采集客户端总数", await(10000, () -> broker.getClientsTotal() != null && broker.getClientsTotal() >= 1));
                assertTrue("应采集订阅总数", await(10000, () -> broker.getSubscriptionsCount() != null && broker.getSubscriptionsCount() >= 1));
                assertTrue("应采集已发送消息数", await(10000, () -> broker.getMessagesSent() != null));
                assertTrue("应采集已发送字节数", await(10000, () -> broker.getBytesSent() != null && broker.getBytesSent() > 0));
                assertTrue("应采集运行时间", await(10000, () -> broker.getUptime() != null && !broker.getUptime().isEmpty()));
                assertTrue("$SYS 原始值应保留", broker.getRawValues().containsKey("$SYS/broker/version"));
                assertTrue(broker.getUpdatedAt() > 0);
                client.refreshBrokerInfo();
                assertTrue(broker.getClientsConnected() >= 1);
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void topicHistory() {
        if (!available) {
            return;
        }
        ShellMqttV5Client client = open(host, false, "", "");
        String t = topic("history");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "topic-history", "主题摘要、历史消息、保留标记与清空", () -> {
                client.subscribe(subscription(t, 1));
                for (int i = 0; i < 3; i++) {
                    client.publish(request(t, "history-" + i, 1));
                }
                assertTrue(await(8000, () -> inbound(client, t).size() == 3));
                ShellMqttV5TopicInfo info = client.getTopicInfo(t);
                assertNotNull(info);
                assertEquals(t, info.getTopic());
                assertTrue("主题计数应包含发布与接收: " + info.getMessageCount(), info.getMessageCount() >= 6);
                assertNotNull(info.getLastMessage());
                assertEquals("history-2", info.getLastMessage().payloadText());
                assertTrue(info.getLastTime() > 0);
                assertFalse(info.getLastTimeText().isEmpty());
                assertEquals("6", info.getMessageCountText());
                assertTrue(client.getTopicMessages(t).size() >= 6);
                assertEquals(client.getTopicMessageCount(t), info.getMessageCount());
                assertTrue(client.getTopics().contains(t));

                ShellMqttV5PublishRequest retained = request(t, "hist-retained", 1);
                retained.setRetained(true);
                client.publish(retained);
                assertTrue(await(8000, () -> client.getTopicInfo(t).isRetained()));
                assertTrue(client.getTopicInfo(t).getRetainedText().length() > 0);
                client.clearRetained(t);
                assertFalse(await(8000, () -> client.isRetained(t)));

                client.clearMessages();
                assertTrue(client.getMessages().isEmpty());
                assertTrue(client.getTopicMessages(t).isEmpty());
                assertTrue(client.getTopics().isEmpty());
                assertNull(client.getTopicInfo(t));
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void payloadFormats() {
        if (!available) {
            return;
        }
        ShellMqttV5Client client = open(host, false, "", "");
        String base = topic("formats");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "payload-formats", "Plain/JSON/Hex/Base64 编解码与自动检测", () -> {
                byte[] binary = {0x00, 0x01, (byte) 0xFF};
                String hex = ShellMqttV5Util.formatPayload(binary, ShellMqttV5Util.FORMAT_HEX);
                assertEquals("00 01 FF", hex);
                assertArrayEquals(binary, ShellMqttV5Util.parsePayload(hex, ShellMqttV5Util.FORMAT_HEX));
                String base64 = ShellMqttV5Util.formatPayload(binary, ShellMqttV5Util.FORMAT_BASE64);
                assertEquals("AAH/", base64);
                assertArrayEquals(binary, ShellMqttV5Util.parsePayload(base64, ShellMqttV5Util.FORMAT_BASE64));
                assertEquals(ShellMqttV5Util.FORMAT_JSON, ShellMqttV5Util.detectFormat("{\"a\":1}".getBytes(StandardCharsets.UTF_8)));
                assertEquals(ShellMqttV5Util.FORMAT_HEX, ShellMqttV5Util.detectFormat(binary));
                assertEquals(ShellMqttV5Util.FORMAT_PLAIN, ShellMqttV5Util.detectFormat("plain".getBytes(StandardCharsets.UTF_8)));

                // 真实发送二进制负载并校验摘要预览
                String binTopic = base + "/bin";
                client.subscribe(subscription(binTopic, 1));
                ShellMqttV5PublishRequest request = new ShellMqttV5PublishRequest();
                request.setTopic(binTopic);
                request.setPayload(binary);
                request.setQos(1);
                client.publish(request);
                assertTrue(await(8000, () -> !inbound(client, binTopic).isEmpty()));
                ShellMqttV5Message in = inbound(client, binTopic).get(0);
                assertArrayEquals(binary, in.getPayload());
                assertEquals("00 01 FF", in.getPayloadPreview());
                assertEquals("3 B", in.getSizeText());

                String jsonTopic = base + "/json";
                client.subscribe(subscription(jsonTopic, 1));
                client.publish(request(jsonTopic, "{\"k\":\"v\"}", 1));
                assertTrue(await(8000, () -> !inbound(client, jsonTopic).isEmpty()));
                ShellMqttV5Message jsonMsg = inbound(client, jsonTopic).get(0);
                assertEquals(ShellMqttV5Util.FORMAT_JSON, ShellMqttV5Util.detectFormat(jsonMsg.getPayload()));
                assertTrue(ShellMqttV5Util.formatPayload(jsonMsg.getPayload(), ShellMqttV5Util.FORMAT_JSON).contains("\n"));
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void errorGuards() {
        if (!available) {
            return;
        }
        ShellMqttV5Client client = open(host, false, "", "");
        String t = topic("errors");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "error-guards", "非法主题/过滤器/QoS/订阅标识符/空请求校验", () -> {
                try {
                    client.publish(request("bad/+/topic", "x", 0));
                    fail("非法发布主题应被拒绝");
                } catch (IllegalArgumentException expected) {
                    assertTrue(expected.getMessage().contains("Invalid MQTT topic name"));
                }
                try {
                    client.publish(request(t, "x", 3));
                    fail("非法 QoS 应被拒绝");
                } catch (ShellException expected) {
                    assertTrue(expected.getMessage().contains("Invalid MQTT QoS"));
                }
                try {
                    client.publish(null);
                    fail("空请求应被拒绝");
                } catch (ShellException expected) {
                    assertTrue(expected.getMessage().contains("empty"));
                }
                try {
                    client.subscribe(subscription("bad/#/filter", 1));
                    fail("非法过滤器应被拒绝");
                } catch (IllegalArgumentException expected) {
                    assertTrue(expected.getMessage().contains("Invalid MQTT topic filter"));
                }
                try {
                    ShellMqttV5Subscription sub = subscription(t, 3);
                    client.subscribe(sub);
                    fail("非法订阅 QoS 应被拒绝");
                } catch (ShellException expected) {
                    assertTrue(expected.getMessage().contains("Invalid MQTT QoS"));
                }
                try {
                    ShellMqttV5Subscription sub = subscription(t, 1);
                    sub.setRetainHandling(3);
                    client.subscribe(sub);
                    fail("非法 Retain Handling 应被拒绝");
                } catch (ShellException expected) {
                    assertTrue(expected.getMessage().contains("retain handling"));
                }
                try {
                    ShellMqttV5Subscription sub = subscription(t, 1);
                    sub.setSubscriptionIdentifier(0);
                    client.subscribe(sub);
                    fail("非法订阅标识符应被拒绝");
                } catch (ShellException expected) {
                    assertTrue(expected.getMessage().contains("subscription identifier"));
                }
                ShellMqttV5PublishRequest badFormat = request(t, "x", 0);
                badFormat.setPayloadFormat(9);
                try {
                    client.publish(badFormat);
                    fail("非法负载格式应被拒绝");
                } catch (ShellException expected) {
                    assertTrue(expected.getMessage().contains("payload format"));
                }
                client.unsubscribe("not/subscribed/filter");
                ShellMqttV5Client disconnected = new ShellMqttV5Client(connect(host, false, "", "", false));
                try {
                    disconnected.publish(request(t, "x", 0));
                    fail("未连接客户端应拒绝发布");
                } catch (ShellException expected) {
                    assertTrue(expected.getMessage().contains("not connected"));
                }
                assertEquals(ShellMqttV5Util.FORMAT_PLAIN, ShellMqttV5Util.detectFormat(new byte[0]));
            });
        } finally {
            client.close();
        }
    }
}