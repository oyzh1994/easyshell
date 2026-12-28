package cn.oyzh.easyshell.qa.nosql;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttBrokerInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttMessage;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttPublishRequest;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSessionInfo;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttSubscription;
import cn.oyzh.easyshell.dto.mqtt.ShellMqttTopicInfo;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.mqtt.ShellMqttUtil;
import cn.oyzh.easyshell.mqtt.ShellMqttProtocolVersion;
import cn.oyzh.easyshell.mqttv3.ShellMqttV3Client;
import cn.oyzh.easyshell.mqttv3.ShellMqttV3Options;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * MQTT v3（3.1/3.1.1）协议真服务矩阵。
 *
 * <p>默认指向 docker/mqtt 启动的 Mosquitto：1883 匿名、1884 账号密码（easyshell/123456）、
 * 8883 TLS 自签证书；可通过 -Dmqttv3.host / -Dmqttv3.auth.host / -Dmqttv3.tls.host 覆盖。</p>
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class Mqttv3ProtocolMatrixTest {

    private static final String ID = "mqttv3";

    private static final CoverageMatrix MATRIX = new CoverageMatrix();

    private static final String[] SCENARIOS = {
            "conn-metadata", "mqtt-3-1-connect", "publish-subscribe", "qos-0-1-2", "wildcard-topics",
            "retained-lifecycle", "session-persistence", "will-message", "readonly-guard", "auth-flow",
            "tls-connect", "broker-sys-monitor", "topic-history", "payload-formats", "control-packets",
            "error-guards"
    };

    private static String host;

    private static String authHost;

    private static String tlsHost;

    private static boolean available;

    private static boolean authAvailable;

    private static boolean tlsAvailable;

    @BeforeClass
    public static void setUp() {
        host = System.getProperty("mqttv3.host", "127.0.0.1:1883");
        authHost = System.getProperty("mqttv3.auth.host", "127.0.0.1:1884");
        tlsHost = System.getProperty("mqttv3.tls.host", "127.0.0.1:8883");
        available = NoSqlSupport.reachable(host);
        authAvailable = NoSqlSupport.reachable(authHost);
        tlsAvailable = NoSqlSupport.reachable(tlsHost);
        if (!available) {
            for (String scenario : SCENARIOS) {
                NoSqlSupport.skipAll(ID, MATRIX, scenario, "mqttv3 匿名端点不可达: " + host);
            }
        }
    }

    @AfterClass
    public static void finish() {
        System.out.println(MATRIX.render("MQTT v3 protocol QA coverage matrix"));
        assertFalse("mqttv3 协议矩阵存在失败: " + MATRIX.failureSummary(), MATRIX.hasFailure());
    }

    private static ShellConnect connect(String hostPort, boolean ssl, String user, String password, boolean readonly) {
        ShellConnect connect = new ShellConnect();
        ShellMqttProtocolVersion.V3_1_1.storeTo(connect);
        connect.setName("qa-mqttv3");
        connect.setHost(hostPort);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setSSLMode(ssl);
        connect.setConnectTimeOut(5);
        connect.setExecuteTimeOut(10);
        connect.setReadonly(readonly);
        return connect;
    }

    private static ShellMqttV3Client open(String hostPort, boolean ssl, String user, String password) {
        ShellMqttV3Client client = new ShellMqttV3Client(connect(hostPort, ssl, user, password, false));
        client.start(5000);
        return client;
    }

    private static String topic(String suffix) {
        return "qa/mqttv3-matrix/" + NoSqlSupport.suffix() + "/" + suffix;
    }

    private static ShellMqttPublishRequest request(String topic, String payload, int qos) {
        ShellMqttPublishRequest request = new ShellMqttPublishRequest();
        request.setTopic(topic);
        request.setPayloadText(payload);
        request.setQos(qos);
        return request;
    }

    private static ShellMqttSubscription subscription(String filter, int qos) {
        ShellMqttSubscription subscription = new ShellMqttSubscription();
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

    private static List<ShellMqttMessage> inbound(ShellMqttV3Client client, String topic) {
        List<ShellMqttMessage> result = new ArrayList<>();
        for (ShellMqttMessage message : client.getTopicMessages(topic)) {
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
        ShellMqttV3Client client = open(host, false, "", "");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "conn-metadata", "连接、端点、会话与默认能力", () -> {
                assertTrue(client.isConnected());
                assertFalse(client.supportsV5Features());
                assertEquals("tcp://" + host, client.getEndpoint());
                assertEquals("127.0.0.1", client.getEndpointHost());
                ShellMqttSessionInfo session = client.getSessionInfo();
                assertNotNull(session);
                assertEquals("3.1.1", session.getProtocolVersion());
                assertEquals("tcp://" + host, session.getServerUri());
                assertTrue(session.getClientId().startsWith("easyshell-"));
                assertTrue(session.isCleanStart());
                assertFalse(session.isSessionPresent());
                assertEquals(60, session.getKeepAlive());
                assertEquals(0L, session.getSessionExpiryInterval());
                assertTrue(session.getConnectedAt() > 0);
                assertNull(session.getReceiveMaximum());
                assertNull(session.getSharedSubscriptionAvailable());
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void mqtt31Connect() {
        if (!available) {
            return;
        }
        ShellConnect connect = connect(host, false, "", "", false);
        ShellMqttV3Options.setProtocolVersion(connect, ShellMqttV3Options.PROTOCOL_VERSION_3_1);
        ShellMqttV3Client client = new ShellMqttV3Client(connect);
        String t = topic("mqtt31");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "mqtt-3-1-connect", "MQTT 3.1 协议版本连接与收发", () -> {
                client.start(5000);
                assertTrue(client.isConnected());
                assertEquals("3.1", client.getSessionInfo().getProtocolVersion());
                client.subscribe(subscription(t, 1));
                client.publish(request(t, "v31", 1));
                assertTrue(await(8000, () -> !inbound(client, t).isEmpty()));
                assertEquals("v31", inbound(client, t).get(0).payloadText());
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
        ShellMqttV3Client client = open(host, false, "", "");
        String t = topic("basic");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "publish-subscribe", "订阅、发布、接收、取消订阅", () -> {
                ShellMqttSubscription sub = client.subscribe(subscription(t, 1));
                assertTrue(sub.isActive());
                assertEquals(1, sub.getGrantedQos());
                assertEquals("ON", sub.getStateText());
                ShellMqttMessage out = client.publish(request(t, "hello-mqtt3", 1));
                assertTrue(out.isOutbound());
                assertEquals("TX", out.getDirectionText());
                assertTrue(await(8000, () -> !inbound(client, t).isEmpty()));
                ShellMqttMessage in = inbound(client, t).get(0);
                assertEquals("hello-mqtt3", in.payloadText());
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
        ShellMqttV3Client client = open(host, false, "", "");
        String base = topic("qos");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "qos-0-1-2", "QoS 0/1/2 端到端收发", () -> {
                client.subscribe(subscription(base + "/#", 2));
                for (int qos = 0; qos <= 2; qos++) {
                    String t = base + "/" + qos;
                    client.publish(request(t, "q" + qos, qos));
                    assertTrue("QoS " + qos + " 未收到消息", await(8000, () -> !inbound(client, t).isEmpty()));
                    ShellMqttMessage in = inbound(client, t).get(0);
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
        ShellMqttV3Client client = open(host, false, "", "");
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
        ShellMqttV3Client publisher = open(host, false, "", "");
        ShellMqttV3Client subscriber = open(host, false, "", "");
        String t = topic("retained");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "retained-lifecycle", "发布保留、回放保留、清除保留", () -> {
                ShellMqttPublishRequest retained = request(t, "retained-value", 1);
                retained.setRetained(true);
                publisher.publish(retained);
                assertTrue(publisher.isRetained(t));
                assertEquals("RETAIN", publisher.getLastMessage(t).getRetainedText());
                subscriber.subscribe(subscription(t, 1));
                assertTrue(await(8000, () -> !inbound(subscriber, t).isEmpty()));
                ShellMqttMessage message = inbound(subscriber, t).get(0);
                assertEquals("retained-value", message.payloadText());
                assertTrue(message.isRetained());
                publisher.clearRetained(t);
                assertFalse(publisher.isRetained(t));
                ShellMqttV3Client late = open(host, false, "", "");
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
    public void sessionPersistence() {
        if (!available) {
            return;
        }
        String clientId = "qa-v3-session-" + NoSqlSupport.suffix();
        String t = topic("session");
        ShellMqttV3Client producer = open(host, false, "", "");
        ShellConnect connect1 = connect(host, false, "", "", false);
        ShellMqttV3Options.setClientId(connect1, clientId);
        ShellMqttV3Options.setCleanSession(connect1, false);
        ShellMqttV3Client client1 = new ShellMqttV3Client(connect1);
        ShellConnect connect2 = connect(host, false, "", "", false);
        ShellMqttV3Options.setClientId(connect2, clientId);
        ShellMqttV3Options.setCleanSession(connect2, false);
        ShellMqttV3Client client2 = new ShellMqttV3Client(connect2);
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "session-persistence", "Clean Session=false 会话恢复与离线订阅", () -> {
                client1.start(5000);
                assertEquals(clientId, client1.getSessionInfo().getClientId());
                assertFalse(client1.getSessionInfo().isSessionPresent());
                client1.subscribe(subscription(t, 1));
                client1.close();

                client2.start(5000);
                assertTrue("应恢复已有会话", client2.getSessionInfo().isSessionPresent());
                assertEquals(60, client2.getSessionInfo().getKeepAlive());
                producer.publish(request(t, "session-msg", 1));
                assertTrue("恢复会话后离线订阅应收到消息", await(8000, () -> !inbound(client2, t).isEmpty()));
                assertEquals("session-msg", inbound(client2, t).get(0).payloadText());
            });
        } finally {
            producer.close();
            client2.close();
            client1.close();
            ShellConnect cleanup = connect(host, false, "", "", false);
            ShellMqttV3Options.setClientId(cleanup, clientId);
            ShellMqttV3Options.setCleanSession(cleanup, true);
            ShellMqttV3Client cleaner = new ShellMqttV3Client(cleanup);
            cleaner.start(5000);
            cleaner.close();
        }
    }

    @Test
    public void willMessage() throws Exception {
        if (!available) {
            return;
        }
        ShellMqttV3Client watcher = open(host, false, "", "");
        String t = topic("will");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "will-message", "异常断开触发遗嘱消息发布", () -> {
                watcher.subscribe(subscription(t, 1));
                MqttAsyncClient raw = new MqttAsyncClient("tcp://" + host,
                        "qa-v3-will-" + NoSqlSupport.suffix(), new MemoryPersistence());
                MqttConnectOptions options = new MqttConnectOptions();
                options.setCleanSession(true);
                options.setKeepAliveInterval(30);
                options.setWill(t, "offline".getBytes(StandardCharsets.UTF_8), 1, false);
                raw.connect(options).waitForCompletion(5000);
                raw.disconnectForcibly(0, 100, false);
                assertTrue("应收到遗嘱消息", await(8000, () -> !inbound(watcher, t).isEmpty()));
                ShellMqttMessage message = inbound(watcher, t).get(0);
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
        ShellMqttV3Client reader = new ShellMqttV3Client(connect(host, false, "", "", true));
        ShellMqttV3Client writer = open(host, false, "", "");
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
            ScenarioAssert.skip(ID, MATRIX, "auth-flow", "connection", "mqttv3 认证端点不可达: " + authHost);
            return;
        }
        ShellMqttV3Client auth = open(authHost, false, "easyshell", "123456");
        String t = topic("auth");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "auth-flow", "正确账号连接收发", () -> {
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
            ShellMqttV3Client bad = null;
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
            ShellMqttV3Client anonymous = null;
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
            ScenarioAssert.skip(ID, MATRIX, "tls-connect", "connection", "mqttv3 TLS 端点不可达: " + tlsHost);
            return;
        }
        ShellMqttV3Client tls = open(tlsHost, true, "", "");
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
        ShellMqttV3Client client = open(host, false, "", "");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "broker-sys-monitor", "$SYS/# 指标采集与刷新", () -> {
                ShellMqttBrokerInfo broker = client.getBrokerInfo();
                assertTrue("应采集 $SYS 版本", await(10000, () -> broker.getVersion() != null && !broker.getVersion().isEmpty()));
                assertTrue(broker.getName().toLowerCase().contains("mosquitto"));
                assertTrue("应采集在线客户端数", await(10000, () -> broker.getClientsConnected() != null && broker.getClientsConnected() >= 1));
                assertTrue("应采集客户端总数", await(10000, () -> broker.getClientsTotal() != null && broker.getClientsTotal() >= 1));
                assertTrue("应采集已发送字节数", await(10000, () -> broker.getBytesSent() != null && broker.getBytesSent() > 0));
                assertTrue("应采集运行时间", await(10000, () -> broker.getUptime() != null && !broker.getUptime().isEmpty()));
                assertTrue(broker.getRawValues().containsKey("$SYS/broker/version"));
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
        ShellMqttV3Client client = open(host, false, "", "");
        String t = topic("history");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "topic-history", "主题摘要、历史消息、保留标记与清空", () -> {
                client.subscribe(subscription(t, 1));
                for (int i = 0; i < 3; i++) {
                    client.publish(request(t, "history-" + i, 1));
                }
                assertTrue(await(8000, () -> inbound(client, t).size() == 3));
                ShellMqttTopicInfo info = client.getTopicInfo(t);
                assertNotNull(info);
                assertEquals(t, info.getTopic());
                assertTrue("主题计数应包含发布与接收: " + info.getMessageCount(), info.getMessageCount() >= 6);
                assertNotNull(info.getLastMessage());
                assertEquals("history-2", info.getLastMessage().payloadText());
                assertTrue(info.getLastTime() > 0);
                assertEquals("6", info.getMessageCountText());
                assertEquals(client.getTopicMessageCount(t), info.getMessageCount());
                assertTrue(client.getTopics().contains(t));

                ShellMqttPublishRequest retained = request(t, "hist-retained", 1);
                retained.setRetained(true);
                client.publish(retained);
                assertTrue(await(8000, () -> client.getTopicInfo(t).isRetained()));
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
        ShellMqttV3Client client = open(host, false, "", "");
        String base = topic("formats");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "payload-formats", "Plain/JSON/Hex/Base64 编解码与自动检测", () -> {
                byte[] binary = {0x00, 0x01, (byte) 0xFF};
                String hex = ShellMqttUtil.formatPayload(binary, ShellMqttUtil.FORMAT_HEX);
                assertEquals("00 01 FF", hex);
                assertArrayEquals(binary, ShellMqttUtil.parsePayload(hex, ShellMqttUtil.FORMAT_HEX));
                String base64 = ShellMqttUtil.formatPayload(binary, ShellMqttUtil.FORMAT_BASE64);
                assertEquals("AAH/", base64);
                assertArrayEquals(binary, ShellMqttUtil.parsePayload(base64, ShellMqttUtil.FORMAT_BASE64));
                assertEquals(ShellMqttUtil.FORMAT_JSON, ShellMqttUtil.detectFormat("{\"a\":1}".getBytes(StandardCharsets.UTF_8)));
                assertEquals(ShellMqttUtil.FORMAT_HEX, ShellMqttUtil.detectFormat(binary));
                assertEquals(ShellMqttUtil.FORMAT_PLAIN, ShellMqttUtil.detectFormat("plain".getBytes(StandardCharsets.UTF_8)));

                String binTopic = base + "/bin";
                client.subscribe(subscription(binTopic, 1));
                ShellMqttPublishRequest request = new ShellMqttPublishRequest();
                request.setTopic(binTopic);
                request.setPayload(binary);
                request.setQos(1);
                client.publish(request);
                assertTrue(await(8000, () -> !inbound(client, binTopic).isEmpty()));
                ShellMqttMessage in = inbound(client, binTopic).get(0);
                assertArrayEquals(binary, in.getPayload());
                assertEquals("00 01 FF", in.getPayloadPreview());
                assertEquals("3 B", in.getSizeText());

                String jsonTopic = base + "/json";
                client.subscribe(subscription(jsonTopic, 1));
                client.publish(request(jsonTopic, "{\"k\":\"v\"}", 1));
                assertTrue(await(8000, () -> !inbound(client, jsonTopic).isEmpty()));
                ShellMqttMessage jsonMsg = inbound(client, jsonTopic).get(0);
                assertEquals(ShellMqttUtil.FORMAT_JSON, ShellMqttUtil.detectFormat(jsonMsg.getPayload()));
            });
        } finally {
            client.close();
        }
    }

    @Test
    public void controlPackets() {
        if (!available) {
            return;
        }
        ShellMqttV3Client client = open(host, false, "", "");
        String t = topic("packets");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "control-packets", "客户端埋点采集 CONNECT/SUBSCRIBE/PUBLISH/ACK", () -> {
                client.subscribe(subscription(t, 1));
                client.publish(request(t, "packet", 1));
                assertTrue(await(8000, () -> !inbound(client, t).isEmpty()));
                client.publish(request(t, "packet-qos2", 2));
                assertTrue(await(8000, () -> inbound(client, t).size() >= 2));
                client.close();
                List<String> types = new ArrayList<>();
                boolean txDisconnect = false;
                for (ShellMqttMessage message : client.getMessages()) {
                    types.add(message.getPacketType());
                    if (ShellMqttMessage.PACKET_TYPE_DISCONNECT.equals(message.getPacketType()) && message.isOutbound()) {
                        txDisconnect = true;
                    }
                }
                assertTrue("应记录 CONNECT", types.contains(ShellMqttMessage.PACKET_TYPE_CONNECT));
                assertTrue("应记录 CONNACK", types.contains(ShellMqttMessage.PACKET_TYPE_CONNACK));
                assertTrue("应记录 SUBSCRIBE", types.contains(ShellMqttMessage.PACKET_TYPE_SUBSCRIBE));
                assertTrue("应记录 SUBACK", types.contains(ShellMqttMessage.PACKET_TYPE_SUBACK));
                assertTrue("应记录 PUBLISH", types.contains(ShellMqttMessage.PACKET_TYPE_PUBLISH));
                assertTrue("应记录 PUBACK", types.contains(ShellMqttMessage.PACKET_TYPE_PUBACK));
                assertTrue("应记录 PUBREC", types.contains(ShellMqttMessage.PACKET_TYPE_PUBREC));
                assertTrue("应记录 PUBREL", types.contains(ShellMqttMessage.PACKET_TYPE_PUBREL));
                assertTrue("应记录 PUBCOMP", types.contains(ShellMqttMessage.PACKET_TYPE_PUBCOMP));
                assertTrue("应记录 DISCONNECT", txDisconnect);
                assertEquals(ShellMqttUtil.FORMAT_PLAIN, ShellMqttUtil.detectFormat(new byte[0]));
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
        ShellMqttV3Client client = open(host, false, "", "");
        String t = topic("errors");
        try {
            NoSqlSupport.checkThrows(ID, MATRIX, "error-guards", "非法主题/过滤器/QoS/空请求校验", () -> {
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
                    client.subscribe(subscription(t, 3));
                    fail("非法订阅 QoS 应被拒绝");
                } catch (ShellException expected) {
                    assertTrue(expected.getMessage().contains("Invalid MQTT QoS"));
                }
                client.unsubscribe("not/subscribed/filter");
                ShellMqttV3Client disconnected = new ShellMqttV3Client(connect(host, false, "", "", false));
                try {
                    disconnected.publish(request(t, "x", 0));
                    fail("未连接客户端应拒绝发布");
                } catch (ShellException expected) {
                    assertTrue(expected.getMessage().contains("not connected"));
                }
            });
        } finally {
            client.close();
        }
    }
}