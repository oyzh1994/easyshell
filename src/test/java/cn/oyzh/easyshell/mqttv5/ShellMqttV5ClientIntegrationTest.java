package cn.oyzh.easyshell.mqttv5;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5ClientListener;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5PublishRequest;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5SessionInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Subscription;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5TopicInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5UserProperty;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * MQTT v5 客户端真实 Broker 集成测试。
 *
 * <p>默认指向 docker/mqtt 启动的 Mosquitto：1883 匿名、1884 账号密码（easyshell/123456）、
 * 8883 TLS 自签证书；可通过 -Dmqttv5.host / -Dmqttv5.auth.host / -Dmqttv5.tls.host 覆盖。</p>
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5ClientIntegrationTest {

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
        available = reachable(host);
        authAvailable = reachable(authHost);
        tlsAvailable = reachable(tlsHost);
    }

    private static boolean reachable(String hostPort) {
        try {
            int idx = hostPort.lastIndexOf(':');
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(hostPort.substring(0, idx), Integer.parseInt(hostPort.substring(idx + 1))), 1000);
                return true;
            }
        } catch (Exception ex) {
            return false;
        }
    }

    private static ShellConnect connect(String hostPort, boolean ssl, String user, String password, boolean readonly) {
        ShellConnect connect = new ShellConnect();
        connect.setType("Mqttv5");
        connect.setName("it-mqttv5");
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
        return "qa/mqttv5-it/" + UUID.randomUUID().toString().substring(0, 8) + "/" + suffix;
    }

    private static ShellMqttV5PublishRequest publishRequest(String topic, String payload, int qos) {
        ShellMqttV5PublishRequest request = new ShellMqttV5PublishRequest();
        request.setTopic(topic);
        request.setPayloadText(payload);
        request.setQos(qos);
        return request;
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
    public void connectSessionAndBrokerMonitor() {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        ShellMqttV5Client client = open(host, false, "", "");
        try {
            assertTrue(client.isConnected());
            assertEquals("tcp://" + host, client.getEndpoint());
            ShellMqttV5SessionInfo session = client.getSessionInfo();
            assertNotNull(session);
            assertEquals("5.0", session.getProtocolVersion());
            assertEquals("tcp://" + host, session.getServerUri());
            assertTrue(session.getClientId().startsWith("easyshell-"));
            assertTrue(session.isCleanStart());
            assertEquals(60, session.getKeepAlive());
            assertTrue("CONNACK 应协商 Receive Maximum", session.getReceiveMaximum() != null && session.getReceiveMaximum() > 0);
            assertTrue("CONNACK 应协商 Topic Alias Maximum", session.getTopicAliasMaximum() != null);
            // 等待 $SYS 指标刷新（broker sys_interval 2 秒）
            ShellMqttV5BrokerInfo broker = client.getBrokerInfo();
            assertTrue("应收到 $SYS 版本", await(10000, () -> broker.getVersion() != null && !broker.getVersion().isEmpty()));
            assertTrue(broker.getName().toLowerCase().contains("mosquitto"));
            assertTrue("应收到在线客户端数", await(10000, () -> broker.getClientsConnected() != null && broker.getClientsConnected() >= 1));
            assertTrue("应收到已发送字节数", await(10000, () -> broker.getBytesSent() != null && broker.getBytesSent() > 0));
            assertTrue("应收到运行时间", await(10000, () -> broker.getUptime() != null && !broker.getUptime().isEmpty()));
            AtomicInteger notified = new AtomicInteger();
            ShellMqttV5ClientListener listener = new ShellMqttV5ClientListener() {
                @Override
                public void onBrokerInfoChanged(ShellMqttV5BrokerInfo info) {
                    notified.incrementAndGet();
                }
            };
            client.addListener(listener);
            client.refreshBrokerInfo();
            assertTrue("refreshBrokerInfo 应通知监听器", await(5000, () -> notified.get() > 0));
            client.removeListener(listener);
        } finally {
            client.close();
        }
    }

    @Test
    public void publishSubscribeQos0To2() {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        ShellMqttV5Client client = open(host, false, "", "");
        String base = topic("qos");
        try {
            ShellMqttV5Subscription subscription = new ShellMqttV5Subscription();
            subscription.setTopicFilter(base + "/#");
            subscription.setQos(2);
            ShellMqttV5Subscription result = client.subscribe(subscription);
            assertTrue(result.isActive());
            assertEquals(2, result.getGrantedQos());
            assertNotNull(client.getSubscription(base + "/#"));

            for (int qos = 0; qos <= 2; qos++) {
                String t = base + "/" + qos;
                ShellMqttV5Message out = client.publish(publishRequest(t, "payload-" + qos, qos));
                assertEquals(qos, out.getQos());
                assertTrue(out.isOutbound());
                assertEquals("RX", new ShellMqttV5Message().getDirectionText());
                assertTrue("QoS " + qos + " 消息应收到", await(8000, () -> !inbound(client, t).isEmpty()));
                ShellMqttV5Message in = inbound(client, t).get(0);
                assertEquals("payload-" + qos, in.payloadText());
                assertEquals(qos, in.getQos());
                assertFalse(in.isOutbound());
                assertEquals("TX", out.getDirectionText());
                assertFalse(out.getTimeText().isEmpty());
            }
            assertEquals(3, client.getPublishedCount());
            assertTrue(client.getReceivedCount() >= 3);
            assertTrue(client.getSubscriptions().stream().anyMatch(s -> base.concat("/#").equals(s.getTopicFilter())));
            ShellMqttV5Subscription received = client.getSubscription(base + "/#");
            assertNotNull(received);
            assertTrue("订阅统计消息数应 >= 3: " + received.getMessageCount(), received.getMessageCount() >= 3);
            assertNotNull(received.getLastTimeText());
            assertFalse(received.getLastTimeText().isEmpty());
            assertFalse(received.getLastPayloadPreview().isEmpty());
            assertNotNull(client.getTopicInfo(base + "/1"));
            assertTrue(client.getTopics().contains(base + "/1"));
            assertFalse("通配符订阅下的具体主题不应显示已订阅", client.getTopicInfo(base + "/1").isSubscribed());
            ShellMqttV5Subscription exact = new ShellMqttV5Subscription();
            exact.setTopicFilter(base + "/exact");
            exact.setQos(0);
            client.subscribe(exact);
            assertTrue("激活的具体主题订阅应进入主题列表", client.getTopicList().stream().anyMatch(i -> (base + "/exact").equals(i.getTopic()) && i.isSubscribed()));
            assertFalse(client.getTopicInfo(base + "/1").isSubscribed());
            client.unsubscribe(base + "/exact");
            assertFalse(client.getTopicList().stream().anyMatch(i -> (base + "/exact").equals(i.getTopic())));

            client.unsubscribe(base + "/#");
            assertNull(client.getSubscription(base + "/#"));
            int before = inbound(client, base + "/0").size();
            client.publish(publishRequest(base + "/0", "after-unsub", 0));
            assertFalse("取消订阅后不应再收到消息", await(600, () -> inbound(client, base + "/0").size() > before));

            client.clearMessages();
            assertTrue(client.getMessages().isEmpty());
            assertTrue(client.getTopics().isEmpty());
            assertNull(client.getTopicInfo(base + "/1"));
        } finally {
            client.close();
        }
    }

    @Test
    public void v5PropertiesAndSubscriptionIdentifier() {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        ShellMqttV5Client client = open(host, false, "", "");
        String t = topic("props");
        try {
            ShellMqttV5Subscription subscription = new ShellMqttV5Subscription();
            subscription.setTopicFilter(t);
            subscription.setQos(1);
            subscription.setSubscriptionIdentifier(77);
            subscription.setRetainHandling(ShellMqttV5Util.RETAIN_HANDLING_DO_NOT_SEND);
            subscription.setRetainAsPublished(true);
            subscription.setNoLocal(false);
            client.subscribe(subscription);
            assertEquals(Integer.valueOf(77), subscription.getSubscriptionIdentifier());
            assertEquals(ShellI18nHelper.mqttv5RetainHandlingDoNotSend(), subscription.getRetainHandlingText());
            assertFalse(subscription.getQosText().isEmpty());
            assertEquals("ON", subscription.getStateText());
            assertEquals("77", subscription.getSubscriptionIdText());

            ShellMqttV5PublishRequest request = publishRequest(t, "{\"ok\":true}", 1);
            request.setPayloadFormat(1);
            request.setContentType("application/json");
            request.setResponseTopic(t + "/reply");
            request.setCorrelationData("corr-1".getBytes(StandardCharsets.UTF_8));
            request.setMessageExpiryInterval(60L);
            request.setUserProperties(Arrays.asList(new ShellMqttV5UserProperty("trace", "abc"), new ShellMqttV5UserProperty("lang", "zh")));
            client.publish(request);
            assertTrue("应收到带 v5 属性的消息", await(8000, () -> !inbound(client, t).isEmpty()));
            ShellMqttV5Message in = inbound(client, t).get(0);
            assertEquals("{\"ok\":true}", in.payloadText());
            assertEquals(1, in.getPayloadFormat());
            assertEquals("application/json", in.getContentType());
            assertEquals(t + "/reply", in.getResponseTopic());
            assertTrue(Arrays.equals("corr-1".getBytes(StandardCharsets.UTF_8), in.getCorrelationData()));
            assertNotNull(in.getMessageExpiryInterval());
            assertTrue("过期时间应被服务端递减: " + in.getMessageExpiryInterval(),
                    in.getMessageExpiryInterval() > 0 && in.getMessageExpiryInterval() <= 60);
            assertTrue("应收到订阅标识符: " + in.getSubscriptionIdentifiers(),
                    in.getSubscriptionIdentifiers() != null && in.getSubscriptionIdentifiers().contains(77));
            assertEquals(2, in.getUserProperties().size());
            assertTrue(in.getUserProperties().contains(new ShellMqttV5UserProperty("trace", "abc")));
            assertTrue(in.getUserProperties().contains(new ShellMqttV5UserProperty("lang", "zh")));
            assertTrue(in.hasProperties());
            assertTrue(in.getPropertiesText().contains("Content Type: application/json"));
            assertTrue(ShellMqttV5Client.userPropertiesText(in).contains("trace=abc"));
        } finally {
            client.close();
        }
    }

    @Test
    public void retainedLifecycle() {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        ShellMqttV5Client publisher = open(host, false, "", "");
        ShellMqttV5Client subscriber = open(host, false, "", "");
        String t = topic("retained");
        try {
            ShellMqttV5PublishRequest request = publishRequest(t, "retained-value", 1);
            request.setRetained(true);
            publisher.publish(request);
            assertTrue(publisher.isRetained(t));
            ShellMqttV5Subscription subscription = new ShellMqttV5Subscription();
            subscription.setTopicFilter(t);
            subscription.setQos(1);
            subscription.setRetainHandling(ShellMqttV5Util.RETAIN_HANDLING_SEND);
            subscriber.subscribe(subscription);
            assertTrue("新订阅应收到保留消息", await(8000, () -> !inbound(subscriber, t).isEmpty()));
            ShellMqttV5Message retained = inbound(subscriber, t).get(0);
            assertEquals("retained-value", retained.payloadText());
            assertTrue(retained.isRetained());
            assertEquals("RETAIN", retained.getRetainedText());

            publisher.clearRetained(t);
            assertFalse(publisher.isRetained(t));
            ShellMqttV5Client late = open(host, false, "", "");
            try {
                ShellMqttV5Subscription lateSub = new ShellMqttV5Subscription();
                lateSub.setTopicFilter(t);
                lateSub.setQos(0);
                lateSub.setRetainHandling(ShellMqttV5Util.RETAIN_HANDLING_SEND);
                late.subscribe(lateSub);
                assertFalse("清除保留后新订阅不应再收到保留消息", await(800, () -> !inbound(late, t).isEmpty()));
            } finally {
                late.close();
            }
            // retainHandling=2 不发送保留消息
            String t2 = topic("retained-nosend");
            ShellMqttV5PublishRequest request2 = publishRequest(t2, "keep2", 0);
            request2.setRetained(true);
            publisher.publish(request2);
            ShellMqttV5Subscription noSend = new ShellMqttV5Subscription();
            noSend.setTopicFilter(t2);
            noSend.setRetainHandling(ShellMqttV5Util.RETAIN_HANDLING_DO_NOT_SEND);
            subscriber.subscribe(noSend);
            assertFalse("retainHandling=2 不应收到保留消息", await(700, () -> !inbound(subscriber, t2).isEmpty()));
            publisher.clearRetained(t2);
        } finally {
            subscriber.close();
            publisher.close();
        }
    }

    @Test
    public void noLocalAndSharedSubscription() {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        ShellMqttV5Client clientA = open(host, false, "", "");
        ShellMqttV5Client clientB = open(host, false, "", "");
        String t = topic("nolocal");
        try {
            ShellMqttV5Subscription noLocal = new ShellMqttV5Subscription();
            noLocal.setTopicFilter(t);
            noLocal.setQos(1);
            noLocal.setNoLocal(true);
            clientA.subscribe(noLocal);
            assertEquals("ON", noLocal.getNoLocalText());
            clientA.publish(publishRequest(t, "from-a", 1));
            clientB.publish(publishRequest(t, "from-b", 1));
            assertTrue("NoLocal 客户端应收到其他客户端消息", await(8000, () -> inbound(clientA, t).size() == 1));
            assertFalse("NoLocal 客户端不应收到自身消息", await(600, () -> inbound(clientA, t).size() > 1));
            assertEquals("from-b", inbound(clientA, t).get(0).payloadText());
        } finally {
            clientA.close();
            clientB.close();
        }

        String shared = topic("shared");
        ShellMqttV5Client worker1 = open(host, false, "", "");
        ShellMqttV5Client worker2 = open(host, false, "", "");
        ShellMqttV5Client producer = open(host, false, "", "");
        try {
            String filter = "$share/qa-group/" + shared;
            for (ShellMqttV5Client worker : Arrays.asList(worker1, worker2)) {
                ShellMqttV5Subscription sub = new ShellMqttV5Subscription();
                sub.setTopicFilter(filter);
                sub.setQos(1);
                worker.subscribe(sub);
                assertTrue("共享订阅过滤器应被接受", worker.getSubscription(filter).isActive());
            }
            for (int i = 0; i < 6; i++) {
                producer.publish(publishRequest(shared, "shared-" + i, 1));
            }
            assertTrue("共享订阅应总共收到 6 条消息", await(10000,
                    () -> inbound(worker1, shared).size() + inbound(worker2, shared).size() >= 6));
            assertEquals(6, inbound(worker1, shared).size() + inbound(worker2, shared).size());
            assertTrue("共享订阅应分发到多个成员: " + inbound(worker1, shared).size() + "/" + inbound(worker2, shared).size(),
                    inbound(worker1, shared).size() > 0 || inbound(worker2, shared).size() > 0);
        } finally {
            producer.close();
            worker1.close();
            worker2.close();
        }
    }

    @Test
    public void sessionPersistence() {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        String clientId = "qa-session-" + UUID.randomUUID().toString().substring(0, 8);
        String t = topic("session");
        ShellConnect connect1 = connect(host, false, "", "", false);
        ShellMqttV5Options.setClientId(connect1, clientId);
        ShellMqttV5Options.setCleanStart(connect1, false);
        ShellMqttV5Options.setSessionExpiry(connect1, 120);
        ShellMqttV5Client client1 = new ShellMqttV5Client(connect1);
        ShellMqttV5Client producer = open(host, false, "", "");
        ShellMqttV5Client client2 = null;
        try {
            client1.start(5000);
            assertEquals(clientId, client1.getSessionInfo().getClientId());
            assertFalse(client1.getSessionInfo().isSessionPresent());
            assertEquals(120L, client1.getSessionInfo().getSessionExpiryInterval());
            ShellMqttV5Subscription sub = new ShellMqttV5Subscription();
            sub.setTopicFilter(t);
            sub.setQos(1);
            client1.subscribe(sub);
            client1.close();

            ShellConnect connect2 = connect(host, false, "", "", false);
            ShellMqttV5Options.setClientId(connect2, clientId);
            ShellMqttV5Options.setCleanStart(connect2, false);
            ShellMqttV5Options.setSessionExpiry(connect2, 120);
            client2 = new ShellMqttV5Client(connect2);
            client2.start(5000);
            assertTrue("同客户端ID重连应恢复会话", client2.getSessionInfo().isSessionPresent());
            producer.publish(publishRequest(t, "after-reconnect", 1));
            final ShellMqttV5Client finalClient = client2;
            assertTrue("恢复会话后无需重新订阅即可收到消息", await(8000, () -> !inbound(finalClient, t).isEmpty()));
            assertEquals("after-reconnect", inbound(client2, t).get(0).payloadText());
        } finally {
            producer.close();
            if (client2 != null) {
                client2.close();
            }
            client1.close();
        }
        // 使用 cleanStart=true 清理服务端会话
        ShellConnect cleanup = connect(host, false, "", "", false);
        ShellMqttV5Options.setClientId(cleanup, clientId);
        ShellMqttV5Options.setCleanStart(cleanup, true);
        ShellMqttV5Options.setSessionExpiry(cleanup, 0);
        ShellMqttV5Client cleaner = new ShellMqttV5Client(cleanup);
        cleaner.start(5000);
        cleaner.close();
    }

    @Test
    public void willMessagePublishedOnAbnormalDisconnect() throws Exception {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        ShellMqttV5Client watcher = open(host, false, "", "");
        String willTopic = topic("will");
        try {
            ShellMqttV5Subscription sub = new ShellMqttV5Subscription();
            sub.setTopicFilter(willTopic);
            sub.setQos(1);
            watcher.subscribe(sub);

            String uri = "tcp://" + host;
            MqttAsyncClient raw = new MqttAsyncClient(uri, "qa-will-" + UUID.randomUUID().toString().substring(0, 8), new MemoryPersistence());
            MqttConnectionOptions options = new MqttConnectionOptions();
            options.setCleanStart(true);
            options.setKeepAliveInterval(30);
            MqttMessage will = new MqttMessage("offline".getBytes(StandardCharsets.UTF_8));
            will.setQos(1);
            will.setRetained(false);
            options.setWill(willTopic, will);
            options.setWillMessageProperties(new MqttProperties());
            raw.connect(options).waitForCompletion(5000);
            assertTrue(raw.isConnected());
            // 强制断开且不发送 DISCONNECT 报文，Broker 应发布遗嘱消息
            raw.disconnectForcibly(0, 100, false);
            assertTrue("异常断开应触发遗嘱消息", await(8000, () -> !inbound(watcher, willTopic).isEmpty()));
            ShellMqttV5Message message = inbound(watcher, willTopic).get(0);
            assertEquals("offline", message.payloadText());
            assertEquals(1, message.getQos());
            raw.close();
        } finally {
            watcher.close();
        }
    }

    @Test
    public void authAndTls() {
        Assume.assumeTrue("MQTT 认证端点不可达: " + authHost, authAvailable);
        ShellMqttV5Client auth = open(authHost, false, "easyshell", "123456");
        try {
            assertTrue(auth.isConnected());
            assertEquals("tcp://" + authHost, auth.getEndpoint());
            String t = topic("auth");
            ShellMqttV5Subscription sub = new ShellMqttV5Subscription();
            sub.setTopicFilter(t);
            auth.subscribe(sub);
            auth.publish(publishRequest(t, "secret", 1));
            assertTrue("认证连接应可收发", await(8000, () -> !inbound(auth, t).isEmpty()));
        } finally {
            auth.close();
        }
        try {
            ShellMqttV5Client bad = open(authHost, false, "easyshell", "wrong-password");
            bad.close();
            fail("错误密码连接应失败");
        } catch (ShellException expected) {
            assertNotNull(expected.getMessage());
        }
        try {
            ShellMqttV5Client anonymous = open(authHost, false, "", "");
            anonymous.close();
            fail("认证端口匿名连接应失败");
        } catch (ShellException expected) {
            assertNotNull(expected.getMessage());
        }

        Assume.assumeTrue("MQTT TLS 端点不可达: " + tlsHost, tlsAvailable);
        ShellMqttV5Client tls = open(tlsHost, true, "", "");
        try {
            assertTrue(tls.isConnected());
            assertEquals("ssl://" + tlsHost, tls.getEndpoint());
            String t = topic("tls");
            ShellMqttV5Subscription sub = new ShellMqttV5Subscription();
            sub.setTopicFilter(t);
            sub.setQos(1);
            tls.subscribe(sub);
            tls.publish(publishRequest(t, "secure", 1));
            assertTrue("TLS 连接应可收发", await(8000, () -> !inbound(tls, t).isEmpty()));
            assertEquals("secure", inbound(tls, t).get(0).payloadText());
        } finally {
            tls.close();
        }
    }

    @Test
    public void readonlyGuardAndErrors() {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        ShellMqttV5Client reader = new ShellMqttV5Client(connect(host, false, "", "", true));
        ShellMqttV5Client writer = open(host, false, "", "");
        String t = topic("readonly");
        try {
            reader.start(5000);
            assertTrue(reader.isConnected());
            try {
                reader.publish(publishRequest(t, "x", 0));
                fail("只读模式发布应被拒绝");
            } catch (ShellReadonlyOperationException expected) {
                // 预期异常
            }
            try {
                reader.clearRetained(t);
                fail("只读模式清除保留消息应被拒绝");
            } catch (ShellReadonlyOperationException expected) {
                // 预期异常
            }
            ShellMqttV5Subscription sub = new ShellMqttV5Subscription();
            sub.setTopicFilter(t);
            reader.subscribe(sub);
            writer.publish(publishRequest(t, "from-writer", 0));
            assertTrue("只读模式仍允许订阅与接收", await(8000, () -> !inbound(reader, t).isEmpty()));

            ShellMqttV5Client broken = new ShellMqttV5Client(connect(host, false, "", "", false));
            try {
                broken.publish(publishRequest(t, "x", 0));
                fail("未连接客户端发布应失败");
            } catch (ShellException expected) {
                assertTrue(expected.getMessage().contains("not connected"));
            }
            broken.close();

            try {
                writer.publish(publishRequest("bad/+/topic", "x", 0));
                fail("非法主题应被拒绝");
            } catch (IllegalArgumentException expected) {
                // 预期异常
            }
            try {
                writer.publish(null);
                fail("空请求应被拒绝");
            } catch (ShellException expected) {
                // 预期异常
            }
            try {
                ShellMqttV5Subscription invalid = new ShellMqttV5Subscription();
                invalid.setTopicFilter("bad/#/filter");
                writer.subscribe(invalid);
                fail("非法过滤器应被拒绝");
            } catch (IllegalArgumentException expected) {
                // 预期异常
            }
            try {
                ShellMqttV5Subscription invalid = new ShellMqttV5Subscription();
                invalid.setTopicFilter(t + "/x");
                invalid.setSubscriptionIdentifier(0);
                writer.subscribe(invalid);
                fail("非法订阅标识符应被拒绝");
            } catch (ShellException expected) {
                assertTrue(expected.getMessage().contains("subscription identifier"));
            }
        } finally {
            reader.close();
            writer.close();
        }
    }

    private static boolean hasPacket(List<ShellMqttV5Message> messages, String packetType, boolean outbound) {
        for (ShellMqttV5Message message : messages) {
            if (packetType.equals(message.getPacketType()) && message.isOutbound() == outbound) {
                return true;
            }
        }
        return false;
    }

    @Test
    public void controlPacketsRecorded() {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        ShellMqttV5Client client = open(host, false, "", "");
        String base = topic("ctrl");
        try {
            List<ShellMqttV5Message> messages = client.getMessages();
            assertTrue("连接后应记录 CONNECT 报文", hasPacket(messages, ShellMqttV5Message.PACKET_TYPE_CONNECT, true));
            assertTrue("连接后应记录 CONNACK 报文", hasPacket(messages, ShellMqttV5Message.PACKET_TYPE_CONNACK, false));

            ShellMqttV5Subscription subscription = new ShellMqttV5Subscription();
            subscription.setTopicFilter(base + "/#");
            subscription.setQos(2);
            client.subscribe(subscription);
            messages = client.getMessages();
            assertTrue("订阅后应记录 SUBSCRIBE 报文", hasPacket(messages, ShellMqttV5Message.PACKET_TYPE_SUBSCRIBE, true));
            assertTrue("订阅后应记录 SUBACK 报文", hasPacket(messages, ShellMqttV5Message.PACKET_TYPE_SUBACK, false));
            assertTrue("订阅确认报文不应进入主题统计", client.getTopicMessages(base + "/#").isEmpty());
            assertFalse("订阅确认报文不应进入主题列表", client.getTopics().contains(base + "/#"));

            client.publish(publishRequest(base + "/1", "q1", 1));
            assertTrue("QoS 1 消息应收到", await(8000, () -> !inbound(client, base + "/1").isEmpty()));
            assertTrue("QoS 1 往返应记录 PUBACK 报文",
                    await(3000, () -> hasPacket(client.getMessages(), ShellMqttV5Message.PACKET_TYPE_PUBACK, false)
                            && hasPacket(client.getMessages(), ShellMqttV5Message.PACKET_TYPE_PUBACK, true)));

            client.publish(publishRequest(base + "/2", "q2", 2));
            assertTrue("QoS 2 消息应收到", await(8000, () -> !inbound(client, base + "/2").isEmpty()));
            assertTrue("QoS 2 往返应记录 PUBREC/PUBREL/PUBCOMP 报文", await(3000, () -> {
                List<ShellMqttV5Message> all = client.getMessages();
                return hasPacket(all, ShellMqttV5Message.PACKET_TYPE_PUBREC, false)
                        && hasPacket(all, ShellMqttV5Message.PACKET_TYPE_PUBREC, true)
                        && hasPacket(all, ShellMqttV5Message.PACKET_TYPE_PUBREL, true)
                        && hasPacket(all, ShellMqttV5Message.PACKET_TYPE_PUBREL, false)
                        && hasPacket(all, ShellMqttV5Message.PACKET_TYPE_PUBCOMP, false)
                        && hasPacket(all, ShellMqttV5Message.PACKET_TYPE_PUBCOMP, true);
            }));

            client.unsubscribe(base + "/#");
            messages = client.getMessages();
            assertTrue("取消订阅后应记录 UNSUBSCRIBE 报文", hasPacket(messages, ShellMqttV5Message.PACKET_TYPE_UNSUBSCRIBE, true));
            assertTrue("取消订阅后应记录 UNSUBACK 报文", hasPacket(messages, ShellMqttV5Message.PACKET_TYPE_UNSUBACK, false));

            client.close();
            assertTrue("断开连接后应记录 DISCONNECT 报文",
                    hasPacket(client.getMessages(), ShellMqttV5Message.PACKET_TYPE_DISCONNECT, true));
        } finally {
            client.close();
        }
    }

    @Test
    public void disconnectCallbacksAndState() {
        Assume.assumeTrue("MQTT 匿名端点不可达: " + host, available);
        ShellMqttV5Client client = new ShellMqttV5Client(connect(host, false, "", "", false));
        List<String> events = new ArrayList<>();
        client.addListener(new ShellMqttV5ClientListener() {
            @Override
            public void onConnected(boolean reconnect) {
                events.add("connected:" + reconnect);
            }

            @Override
            public void onSessionChanged(ShellMqttV5SessionInfo sessionInfo) {
                events.add("session");
            }
        });
        client.start(5000);
        assertTrue(events.contains("connected:false"));
        assertTrue(events.contains("session"));
        client.close();
        assertFalse(client.isConnected());
        ShellException ex = null;
        try {
            ShellMqttV5Client bad = open("127.0.0.1:1", false, "", "");
            bad.close();
        } catch (ShellException e) {
            ex = e;
        }
        assertNotNull("连接不可达端口应抛出 ShellException", ex);
    }
}