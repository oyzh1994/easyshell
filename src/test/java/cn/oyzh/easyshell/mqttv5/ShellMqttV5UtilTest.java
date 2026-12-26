package cn.oyzh.easyshell.mqttv5;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5UserProperty;
import org.eclipse.paho.mqttv5.common.packet.MqttReturnCode;
import org.eclipse.paho.mqttv5.common.packet.UserProperty;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * MQTT v5 工具类单元测试：主题校验、通配符匹配、负载编解码、$SYS 映射与用户属性转换。
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5UtilTest {

    @Test
    public void topicNameValidation() {
        assertTrue(ShellMqttV5Util.isValidTopicName("sensors/temp"));
        assertTrue(ShellMqttV5Util.isValidTopicName("/a/b/"));
        assertTrue(ShellMqttV5Util.isValidTopicName("$SYS/broker/version"));
        assertFalse(ShellMqttV5Util.isValidTopicName(null));
        assertFalse(ShellMqttV5Util.isValidTopicName(""));
        assertFalse(ShellMqttV5Util.isValidTopicName("a/+/b"));
        assertFalse(ShellMqttV5Util.isValidTopicName("a/#"));
        assertFalse(ShellMqttV5Util.isValidTopicName("a/\u0000b"));
        ShellMqttV5Util.validateTopicName("ok/topic");
        try {
            ShellMqttV5Util.validateTopicName("bad/#");
            throw new AssertionError("非法主题名应抛异常");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Invalid MQTT topic name"));
        }
    }

    @Test
    public void topicFilterValidation() {
        assertTrue(ShellMqttV5Util.isValidTopicFilter("#"));
        assertTrue(ShellMqttV5Util.isValidTopicFilter("+"));
        assertTrue(ShellMqttV5Util.isValidTopicFilter("a/+/b/#"));
        assertTrue(ShellMqttV5Util.isValidTopicFilter("$SYS/#"));
        assertTrue(ShellMqttV5Util.isValidTopicFilter("$share/group/a/+/b"));
        assertFalse(ShellMqttV5Util.isValidTopicFilter(null));
        assertFalse(ShellMqttV5Util.isValidTopicFilter(""));
        assertFalse(ShellMqttV5Util.isValidTopicFilter("a/#/b"));
        assertFalse(ShellMqttV5Util.isValidTopicFilter("a#"));
        assertFalse(ShellMqttV5Util.isValidTopicFilter("a+/b"));
        assertFalse(ShellMqttV5Util.isValidTopicFilter("a/+b"));
        assertFalse(ShellMqttV5Util.isValidTopicFilter("$share/"));
        assertFalse(ShellMqttV5Util.isValidTopicFilter("$share/g"));
        assertFalse(ShellMqttV5Util.isValidTopicFilter("$share/+/a"));
        assertFalse(ShellMqttV5Util.isValidTopicFilter("$share/g/"));
        assertFalse(ShellMqttV5Util.isValidTopicFilter("$share/g/$share/h/a"));
        assertTrue(ShellMqttV5Util.isConcreteTopicFilter("a/b/c"));
        assertTrue(ShellMqttV5Util.isConcreteTopicFilter("$SYS/broker/version"));
        assertFalse(ShellMqttV5Util.isConcreteTopicFilter("a/+/c"));
        assertFalse(ShellMqttV5Util.isConcreteTopicFilter("a/#"));
        assertFalse(ShellMqttV5Util.isConcreteTopicFilter("$share/group/a/b"));
        assertFalse(ShellMqttV5Util.isConcreteTopicFilter("#"));
        assertFalse(ShellMqttV5Util.isConcreteTopicFilter(""));
        assertFalse(ShellMqttV5Util.isConcreteTopicFilter(null));
        try {
            ShellMqttV5Util.validateTopicFilter("a/#/b");
            throw new AssertionError("非法过滤器应抛异常");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Invalid MQTT topic filter"));
        }
    }

    @Test
    public void sharedSubscriptionHelpers() {
        assertTrue(ShellMqttV5Util.isSharedFilter("$share/group/a/b"));
        assertFalse(ShellMqttV5Util.isSharedFilter("a/b"));
        assertFalse(ShellMqttV5Util.isSharedFilter(null));
        assertEquals("group", ShellMqttV5Util.sharedGroup("$share/group/a/b"));
        assertNull(ShellMqttV5Util.sharedGroup("a/b"));
        assertEquals("a/b", ShellMqttV5Util.sharedFilter("$share/group/a/b"));
        assertEquals("a/b", ShellMqttV5Util.sharedFilter("a/b"));
        assertEquals(Collections.emptyList(), ShellMqttV5Util.topicLevels(""));
        assertEquals(Arrays.asList("a", "b", "c"), ShellMqttV5Util.topicLevels("a/b/c"));
        assertEquals(Arrays.asList("a", "", "c"), ShellMqttV5Util.topicLevels("a//c"));
    }

    @Test
    public void topicMatching() {
        assertTrue(ShellMqttV5Util.topicMatches("a/b/c", "a/b/c"));
        assertTrue(ShellMqttV5Util.topicMatches("a/+/c", "a/b/c"));
        assertFalse(ShellMqttV5Util.topicMatches("a/+/c", "a/b/d"));
        assertFalse(ShellMqttV5Util.topicMatches("a/+/c", "a/b/c/d"));
        assertTrue(ShellMqttV5Util.topicMatches("a/#", "a"));
        assertTrue(ShellMqttV5Util.topicMatches("a/#", "a/b/c"));
        assertFalse(ShellMqttV5Util.topicMatches("a/#", "b/a"));
        assertTrue(ShellMqttV5Util.topicMatches("#", "x/y"));
        assertFalse(ShellMqttV5Util.topicMatches("#", "$SYS/broker/version"));
        assertFalse(ShellMqttV5Util.topicMatches("+/broker/version", "$SYS/broker/version"));
        assertTrue(ShellMqttV5Util.topicMatches("$SYS/#", "$SYS/broker/version"));
        assertTrue(ShellMqttV5Util.topicMatches("$share/g/a/+/c", "a/b/c"));
        assertFalse(ShellMqttV5Util.topicMatches(null, "a"));
        assertFalse(ShellMqttV5Util.topicMatches("a", ""));
        assertTrue(ShellMqttV5Util.isSystemTopic("$SYS/broker/version"));
        assertFalse(ShellMqttV5Util.isSystemTopic("$SYS"));
        assertFalse(ShellMqttV5Util.isSystemTopic("easy/$SYS/x"));
        assertFalse(ShellMqttV5Util.isSystemTopic(null));
        assertEquals("$SYS/#", ShellMqttV5Util.SYS_FILTER);
    }

    @Test
    public void payloadEncodingAndDetection() {
        String json = "{\"name\":\"easy\",\"value\":1}";
        assertEquals(ShellMqttV5Util.FORMAT_JSON, ShellMqttV5Util.detectFormat(json.getBytes(StandardCharsets.UTF_8)));
        assertEquals(ShellMqttV5Util.FORMAT_PLAIN, ShellMqttV5Util.detectFormat("hello".getBytes(StandardCharsets.UTF_8)));
        byte[] binary = {0x00, 0x01, (byte) 0xFF};
        assertEquals(ShellMqttV5Util.FORMAT_HEX, ShellMqttV5Util.detectFormat(binary));
        assertEquals(ShellMqttV5Util.FORMAT_PLAIN, ShellMqttV5Util.detectFormat(new byte[0]));
        assertFalse(ShellMqttV5Util.isTextPayload(binary));
        assertTrue(ShellMqttV5Util.isTextPayload("\u4e2d\u6587\r\n\t".getBytes(StandardCharsets.UTF_8)));

        assertEquals("00 01 FF", ShellMqttV5Util.toHex(binary));
        assertEquals("", ShellMqttV5Util.toHex(new byte[0]));
        assertEquals("", ShellMqttV5Util.toHex(null));
        assertArrayEquals(binary, ShellMqttV5Util.fromHex("00 01 ff"));
        assertArrayEquals(binary, ShellMqttV5Util.fromHex("0x0001FF"));
        assertArrayEquals(new byte[0], ShellMqttV5Util.fromHex(null));
        try {
            ShellMqttV5Util.fromHex("ABC");
            throw new AssertionError("奇数长度 hex 应抛异常");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("odd length"));
        }
        try {
            ShellMqttV5Util.fromHex("ZZ");
            throw new AssertionError("非法 hex 应抛异常");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Invalid hex"));
        }

        assertEquals("00 01 FF", ShellMqttV5Util.formatPayload(binary, ShellMqttV5Util.FORMAT_HEX));
        assertEquals("AAH/", ShellMqttV5Util.formatPayload(binary, ShellMqttV5Util.FORMAT_BASE64));
        assertEquals("hello", ShellMqttV5Util.formatPayload("hello".getBytes(StandardCharsets.UTF_8), ShellMqttV5Util.FORMAT_PLAIN));
        String pretty = ShellMqttV5Util.formatPayload(json.getBytes(StandardCharsets.UTF_8), ShellMqttV5Util.FORMAT_JSON);
        assertTrue("JSON 应美化换行: " + pretty, pretty.contains("\n"));
        assertArrayEquals(binary, ShellMqttV5Util.parsePayload("00 01 FF", ShellMqttV5Util.FORMAT_HEX));
        assertArrayEquals(binary, ShellMqttV5Util.parsePayload("AAH/", ShellMqttV5Util.FORMAT_BASE64));
        assertArrayEquals(json.getBytes(StandardCharsets.UTF_8), ShellMqttV5Util.parsePayload(json, ShellMqttV5Util.FORMAT_JSON));
        assertArrayEquals("plain".getBytes(StandardCharsets.UTF_8), ShellMqttV5Util.parsePayload("plain", ShellMqttV5Util.FORMAT_PLAIN));
        try {
            ShellMqttV5Util.parsePayload("{bad", ShellMqttV5Util.FORMAT_JSON);
            throw new AssertionError("非法 JSON 应抛异常");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Invalid JSON"));
        }
        try {
            ShellMqttV5Util.parsePayload("@@@", ShellMqttV5Util.FORMAT_BASE64);
            throw new AssertionError("非法 Base64 应抛异常");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("Invalid Base64"));
        }
        assertEquals("not-json", ShellMqttV5Util.prettyJson("not-json"));
        assertNull(ShellMqttV5Util.prettyJson(null));
        assertEquals("a b", ShellMqttV5Util.payloadPreview("a\nb".getBytes(StandardCharsets.UTF_8), 10));
        assertEquals("00 01 FF", ShellMqttV5Util.payloadPreview(binary, 20));
        assertEquals("abcde...", ShellMqttV5Util.payloadPreview("abcdefgh".getBytes(StandardCharsets.UTF_8), 5));
        assertEquals("", ShellMqttV5Util.payloadPreview(null, 5));
    }

    @Test
    public void labelsAndReasonCodes() {
        assertEquals("QoS 0", ShellMqttV5Util.qosLabel(0));
        assertEquals("QoS 1", ShellMqttV5Util.qosLabel(1));
        assertEquals("QoS 2", ShellMqttV5Util.qosLabel(2));
        assertEquals("QoS 2", ShellMqttV5Util.qosLabel(9));
        assertEquals("Send retained at subscribe", ShellMqttV5Util.retainHandlingLabel(ShellMqttV5Util.RETAIN_HANDLING_SEND));
        assertEquals("Send retained if new subscription", ShellMqttV5Util.retainHandlingLabel(ShellMqttV5Util.RETAIN_HANDLING_SEND_NEW));
        assertEquals("Do not send retained", ShellMqttV5Util.retainHandlingLabel(ShellMqttV5Util.RETAIN_HANDLING_DO_NOT_SEND));
        assertEquals("Unknown", ShellMqttV5Util.retainHandlingLabel(9));
        assertEquals("Success", ShellMqttV5Util.reasonCodeText(MqttReturnCode.RETURN_CODE_SUCCESS));
        assertEquals("No matching subscribers", ShellMqttV5Util.reasonCodeText(MqttReturnCode.RETURN_CODE_NO_MATCHING_SUBSCRIBERS));
        assertEquals("Bad username or password", ShellMqttV5Util.reasonCodeText(MqttReturnCode.RETURN_CODE_BAD_USERNAME_OR_PASSWORD));
        assertFalse(ShellMqttV5Util.reasonCodeText(999).isEmpty());
        assertEquals("512 B", ShellMqttV5Util.formatBytes(512));
        assertEquals("1.0 KB", ShellMqttV5Util.formatBytes(1024));
        assertEquals("1.5 MB", ShellMqttV5Util.formatBytes(1024L * 1024 + 512L * 1024));
        assertEquals("2.0 GB", ShellMqttV5Util.formatBytes(2L * 1024 * 1024 * 1024));
        assertTrue(ShellMqttV5Util.formatTime(0).isEmpty());
        assertFalse(ShellMqttV5Util.formatTime(System.currentTimeMillis()).isEmpty());
        assertFalse(ShellMqttV5Util.formatDateTime(System.currentTimeMillis()).isEmpty());
    }

    @Test
    public void userPropertiesConversion() {
        ShellMqttV5UserProperty valid = new ShellMqttV5UserProperty("k1", "v1");
        ShellMqttV5UserProperty emptyKey = new ShellMqttV5UserProperty("", "v2");
        ShellMqttV5UserProperty nullValue = new ShellMqttV5UserProperty("k3", null);
        assertTrue(valid.isValid());
        assertFalse(emptyKey.isValid());
        List<UserProperty> paho = ShellMqttV5Util.toPahoUserProperties(Arrays.asList(valid, emptyKey, null, nullValue));
        assertEquals("空键应被过滤，null值保留为空串", 2, paho.size());
        assertEquals("k1", paho.get(0).getKey());
        assertEquals("v1", paho.get(0).getValue());
        assertEquals("k3", paho.get(1).getKey());
        assertEquals("", paho.get(1).getValue());
        List<ShellMqttV5UserProperty> back = ShellMqttV5Util.fromPahoUserProperties(paho);
        assertEquals(2, back.size());
        assertEquals(valid, back.get(0));
        assertEquals("k3", back.get(1).getKey());
        assertTrue(ShellMqttV5Util.toPahoUserProperties(null).isEmpty());
        assertTrue(ShellMqttV5Util.fromPahoUserProperties(null).isEmpty());
    }

    @Test
    public void messagePropertiesSummary() {
        ShellMqttV5Message message = new ShellMqttV5Message();
        assertEquals("", ShellMqttV5Util.propertiesSummary(null));
        assertEquals("", ShellMqttV5Util.propertiesSummary(message));
        message.setPayloadFormat(ShellMqttV5Message.PAYLOAD_FORMAT_UTF8);
        message.setContentType("application/json");
        message.setResponseTopic("resp/topic");
        message.setCorrelationData("cid".getBytes(StandardCharsets.UTF_8));
        message.setMessageExpiryInterval(60L);
        message.setSubscriptionIdentifiers(Collections.singletonList(7));
        message.setTopicAlias(2);
        message.setUserProperties(Collections.singletonList(new ShellMqttV5UserProperty("a", "b")));
        assertTrue(message.hasProperties());
        String summary = ShellMqttV5Util.propertiesSummary(message);
        assertTrue(summary.contains("Payload Format: UTF-8"));
        assertTrue(summary.contains("Content Type: application/json"));
        assertTrue(summary.contains("Response Topic: resp/topic"));
        assertTrue(summary.contains("Correlation Data: cid"));
        assertTrue(summary.contains("Message Expiry Interval: 60s"));
        assertTrue(summary.contains("Subscription Identifiers: [7]"));
        assertTrue(summary.contains("Topic Alias: 2"));
        assertTrue(summary.contains("User Property: a=b"));
        assertEquals("RX", message.getDirectionText());
        message.setOutbound(true);
        message.setQos(2);
        message.setRetained(true);
        message.setTimestamp(System.currentTimeMillis());
        assertEquals("TX", message.getDirectionText());
        assertEquals("QoS 2", message.getQosText());
        assertEquals("RETAIN", message.getRetainedText());
        assertFalse(message.getTimeText().isEmpty());
        assertFalse(message.getDateTimeText().isEmpty());
        assertFalse(message.getPropertiesText().isEmpty());
        assertEquals("0 B", message.getSizeText());
        message.setPayload("hello".getBytes(StandardCharsets.UTF_8));
        assertEquals("hello", message.getPayloadPreview());
        message.setRetained(false);
        assertEquals("", message.getRetainedText());
    }

    @Test
    public void systemTopicMapping() {
        ShellMqttV5BrokerInfo info = new ShellMqttV5BrokerInfo();
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/version", "mosquitto version 2.0.21");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/uptime", "123 seconds");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/clients/connected", "4");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/clients/total", "6");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/subscriptions/count", "9");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/retained messages/count", "3");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/messages/sent", "100");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/messages/received", "99");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/bytes/sent", "2048");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/bytes/received", "1024");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/messages/inflight", "2");
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/publish/messages/dropped", "1");
        assertEquals("mosquitto", info.getName());
        assertEquals("2.0.21", info.getVersion());
        assertEquals("123 seconds", info.getUptime());
        assertEquals(Long.valueOf(4), info.getClientsConnected());
        assertEquals(Long.valueOf(6), info.getClientsTotal());
        assertEquals(Long.valueOf(9), info.getSubscriptionsCount());
        assertEquals(Long.valueOf(3), info.getRetainedMessages());
        assertEquals(Long.valueOf(100), info.getMessagesSent());
        assertEquals(Long.valueOf(99), info.getMessagesReceived());
        assertEquals(Long.valueOf(2048), info.getBytesSent());
        assertEquals(Long.valueOf(1024), info.getBytesReceived());
        assertEquals(Long.valueOf(2), info.getMessagesInflight());
        assertEquals(Long.valueOf(1), info.getMessagesDropped());
        assertTrue(info.getUpdatedAt() > 0);
        assertTrue(info.getRawValues().containsKey("$SYS/broker/version"));
        // EMQX 风格主题
        ShellMqttV5BrokerInfo emqx = new ShellMqttV5BrokerInfo();
        ShellMqttV5Util.applySystemTopic(emqx, "$SYS/brokers/emqx@127.0.0.1/stats/connections.count", "5");
        ShellMqttV5Util.applySystemTopic(emqx, "$SYS/brokers/emqx@127.0.0.1/sysdescr", "EMQX");
        ShellMqttV5Util.applySystemTopic(emqx, "$SYS/brokers/emqx@127.0.0.1/version", "5.8.0");
        assertEquals(Long.valueOf(5), emqx.getClientsConnected());
        assertEquals("EMQX", emqx.getName());
        assertEquals("5.8.0", emqx.getVersion());
        ShellMqttV5Util.applySystemTopic(info, "$SYS/broker/clients/connected", "not-number");
        assertEquals(Long.valueOf(4), info.getClientsConnected());
        ShellMqttV5Util.applySystemTopic(info, "other/topic", "x");
        ShellMqttV5Util.applySystemTopic(null, "$SYS/broker/version", "x");
        ShellMqttV5Util.applySystemTopic(info, null, "x");
    }
}